package com.mmbazaar.user.core.network

import com.mmbazaar.user.core.datastore.SecureSessionStore

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Uses the same public Supabase project and publishable key as the existing MM BAZAAR web app. */
class Supabase(context: Context) {
    companion object {
        const val URL = "https://xayxwilczioscmldqxxj.supabase.co"
        const val KEY = "sb_publishable_piXc0n81QxyGhd-N2VPpvg_47MLQX41"
    }

    private val session = SecureSessionStore(context)
    private val http = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .build()
    private val media = "application/json; charset=utf-8".toMediaType()

    val userId: String? get() = session.getString("uid")
    val email: String? get() = session.getString("email")
    val token: String? get() = session.getString("access")

    /**
     * Refresh-token rotation is serialized. Without this lock, parallel requests can
     * submit the same one-time refresh token and one request can invalidate the other.
     */
    @Synchronized
    private fun currentToken(): String {
        val access = token ?: return KEY
        val expires = session.getLong("expires_at")
        if (System.currentTimeMillis() / 1000L < expires - 90L) return access
        val refresh = session.getString("refresh") ?: return access

        return runCatching {
            val body = JSONObject().put("refresh_token", refresh).toString()
            http.newCall(
                Request.Builder()
                    .url("$URL/auth/v1/token?grant_type=refresh_token")
                    .addHeader("apikey", KEY)
                    .addHeader("Content-Type", "application/json")
                    .post(body.toRequestBody(media))
                    .build()
            ).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) return@runCatching access
                val obj = JSONObject(raw)
                val newAccess = obj.optString("access_token").ifBlank { access }
                val newRefresh = obj.optString("refresh_token").ifBlank { refresh }
                session.putSession(
                    mapOf(
                        "access" to newAccess,
                        "refresh" to newRefresh,
                        "expires_at" to (System.currentTimeMillis() / 1000L + obj.optLong("expires_in", 3600L)).toString()
                    )
                )
                newAccess
            }
        }.getOrDefault(access)
    }

    private fun request(
        path: String,
        method: String = "GET",
        body: String? = null,
        prefer: String? = null,
        range: String? = null
    ): Request {
        val builder = Request.Builder()
            .url(path)
            .addHeader("apikey", KEY)
            .addHeader("Authorization", "Bearer ${token ?: KEY}")
        if (range != null) builder.addHeader("Range", range)
        if (prefer != null) builder.addHeader("Prefer", prefer)
        return when (method) {
            "POST" -> builder.post((body ?: "{}").toRequestBody(media)).build()
            "PATCH" -> builder.patch((body ?: "{}").toRequestBody(media)).build()
            "DELETE" -> builder.delete().build()
            else -> builder.get().build()
        }
    }

    private suspend fun execute(request: Request): String = withContext(Dispatchers.IO) {
        val authorized = request.newBuilder()
            .header("Authorization", "Bearer ${currentToken()}")
            .build()
        http.newCall(authorized).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val message = runCatching {
                    JSONObject(raw).optString("message")
                        .ifBlank { JSONObject(raw).optString("error_description") }
                }.getOrDefault("")
                throw IllegalStateException(message.ifBlank { "Supabase error ${response.code}: $raw" })
            }
            raw
        }
    }

    suspend fun select(table: String, query: String = "select=*", range: String? = null): JSONArray =
        JSONArray(execute(request("$URL/rest/v1/$table?$query", range = range)))

    /**
     * Fetch one logical page from PostgREST. The project currently caps each
     * response at 20 rows, so larger pages are assembled from 20-row ranges.
     */
    suspend fun selectPage(
        table: String,
        query: String,
        offset: Int,
        pageSize: Int
    ): JSONArray = withContext(Dispatchers.IO) {
        require(offset >= 0 && pageSize > 0) { "Invalid page range" }
        val chunks = (0 until pageSize step 20).map { relativeOffset ->
            async {
                val limit = minOf(20, pageSize - relativeOffset)
                val separator = if (query.isBlank()) "" else "&"
                select(
                    table,
                    "$query${separator}limit=$limit&offset=${offset + relativeOffset}"
                )
            }
        }.awaitAll()
        val result = JSONArray()
        chunks.forEach { chunk ->
            for (index in 0 until chunk.length()) result.put(chunk.getJSONObject(index))
        }
        result
    }

    suspend fun selectAll(
        table: String,
        query: String = "select=*",
        onFirstBatch: suspend (JSONArray) -> Unit = {}
    ): JSONArray = withContext(Dispatchers.IO) {
        // Supabase project response cap: 20 rows. Fetch four stable, ordered
        // pages concurrently, then stream the first batch to the UI immediately
        // instead of making the home screen wait for the entire catalogue.
        val pageSize = 20
        val pagesPerBatch = 4
        val all = JSONArray()
        val seenIds = HashSet<String>()
        var firstBatchDelivered = false
        var offset = 0
        while (true) {
            val batch = JSONArray()
            val pages = coroutineScope {
                (0 until pagesPerBatch).map { page ->
                    async {
                        val pageOffset = offset + page * pageSize
                        val separator = if (query.isBlank()) "" else "&"
                        select(table, "$query${separator}limit=$pageSize&offset=$pageOffset")
                    }
                }.awaitAll()
            }
            var anyFullPage = false
            for (page in pages) {
                if (page.length() == pageSize) anyFullPage = true
                for (index in 0 until page.length()) {
                    val row = page.getJSONObject(index)
                    val id = row.optString("id")
                    if (id.isNotBlank() && !seenIds.add(id)) continue
                    all.put(row)
                    batch.put(row)
                }
            }
            if (!firstBatchDelivered && batch.length() > 0) {
                onFirstBatch(batch)
                firstBatchDelivered = true
            }
            if (!anyFullPage) break
            offset += pagesPerBatch * pageSize
        }
        all
    }

    suspend fun insert(table: String, payload: JSONObject): JSONArray =
        JSONArray(execute(request("$URL/rest/v1/$table", "POST", payload.toString(), "return=representation")))

    suspend fun upsert(table: String, payload: JSONObject): JSONArray =
        JSONArray(execute(request("$URL/rest/v1/$table", "POST", payload.toString(), "resolution=merge-duplicates,return=representation")))

    suspend fun update(table: String, query: String, payload: JSONObject): String =
        execute(request("$URL/rest/v1/$table?$query", "PATCH", payload.toString(), "return=representation"))

    suspend fun delete(table: String, query: String): String =
        execute(request("$URL/rest/v1/$table?$query", "DELETE", null, "return=minimal"))

    suspend fun rpc(name: String, payload: JSONObject): String =
        execute(request("$URL/rest/v1/rpc/$name", "POST", payload.toString()))

    suspend fun uploadChatAttachment(chatId: String, fileName: String, mimeType: String, bytes: ByteArray): String =
        withContext(Dispatchers.IO) {
            require(bytes.isNotEmpty() && bytes.size <= 25 * 1024 * 1024) { "ফাইল সর্বোচ্চ ২৫ MB হতে পারবে" }
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(100).ifBlank { "attachment" }
            val path = "$chatId/${java.util.UUID.randomUUID()}-$safeName"
            val request = Request.Builder()
                .url("$URL/storage/v1/object/chat-attachments/${path.split("/").joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20") }}")
                .addHeader("apikey", KEY)
                .addHeader("Authorization", "Bearer ${currentToken()}")
                .addHeader("Content-Type", mimeType.ifBlank { "application/octet-stream" })
                .addHeader("x-upsert", "false")
                .post(bytes.toRequestBody((mimeType.ifBlank { "application/octet-stream" }).toMediaType()))
                .build()
            http.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw IllegalStateException("ফাইল আপলোড হয়নি: HTTP ${response.code}")
            }
            path
        }

    suspend fun createChatAttachmentSignedUrl(path: String): String = withContext(Dispatchers.IO) {
        val encoded = path.split("/").joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
        val body = JSONObject().put("expiresIn", 3600).toString()
        val request = Request.Builder()
            .url("$URL/storage/v1/object/sign/chat-attachments/$encoded")
            .addHeader("apikey", KEY)
            .addHeader("Authorization", "Bearer ${currentToken()}")
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody(media))
            .build()
        http.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException("ফাইল খোলা যায়নি")
            val signed = JSONObject(raw).optString("signedURL")
            if (signed.startsWith("http")) signed else "$URL/storage/v1$signed"
        }
    }

    suspend fun signIn(email: String, password: String): JSONObject = withContext(Dispatchers.IO) {
        val body = JSONObject().put("email", email).put("password", password).toString()
        http.newCall(
            Request.Builder()
                .url("$URL/auth/v1/token?grant_type=password")
                .addHeader("apikey", KEY)
                .addHeader("Content-Type", "application/json")
                .post(body.toRequestBody(media))
                .build()
        ).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            val obj = JSONObject(raw)
            if (!response.isSuccessful) {
                throw IllegalStateException(obj.optString("msg", obj.optString("message", "লগইন করা যায়নি")))
            }
            saveSession(obj)
            obj
        }
    }

    suspend fun signUp(email: String, password: String, name: String, phone: String = ""): JSONObject =
        withContext(Dispatchers.IO) {
            val payload = JSONObject()
                .put("email", email)
                .put("password", password)
                .put("data", JSONObject().put("name", name).put("phone", phone))
                .toString()
            http.newCall(
                Request.Builder()
                    .url("$URL/auth/v1/signup")
                    .addHeader("apikey", KEY)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toRequestBody(media))
                    .build()
            ).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                val obj = JSONObject(raw)
                if (!response.isSuccessful) {
                    throw IllegalStateException(obj.optString("msg", obj.optString("message", "রেজিস্ট্রেশন করা যায়নি")))
                }
                if (obj.has("access_token")) saveSession(obj)
                obj
            }
        }

    suspend fun resetPasswordForEmail(email: String) = withContext(Dispatchers.IO) {
        val body = JSONObject().put("email", email).toString()
        http.newCall(
            Request.Builder()
                .url("$URL/auth/v1/recover")
                .addHeader("apikey", KEY)
                .addHeader("Content-Type", "application/json")
                .post(body.toRequestBody(media))
                .build()
        ).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException(
                    runCatching { JSONObject(raw).optString("message") }
                        .getOrDefault("পাসওয়ার্ড রিসেট লিংক পাঠানো যায়নি")
                )
            }
        }
    }

    private fun saveSession(obj: JSONObject) {
        val user = obj.optJSONObject("user") ?: JSONObject()
        val expiresAt = System.currentTimeMillis() / 1000L + obj.optLong("expires_in", 3600L)
        session.putSession(
            mapOf(
                "access" to obj.optString("access_token"),
                "refresh" to obj.optString("refresh_token"),
                "expires_at" to expiresAt.toString(),
                "uid" to user.optString("id"),
                "email" to user.optString("email")
            )
        )
    }

    /** Revoke the server refresh session before clearing the local encrypted session. */
    suspend fun signOut() = withContext(Dispatchers.IO) {
        val access = session.getString("access")
        if (!access.isNullOrBlank()) {
            runCatching {
                http.newCall(
                    Request.Builder()
                        .url("$URL/auth/v1/logout")
                        .addHeader("apikey", KEY)
                        .addHeader("Authorization", "Bearer $access")
                        .post("{}".toRequestBody(media))
                        .build()
                ).execute().use { /* The local session is cleared regardless of server response. */ }
            }
        }
        session.clear()
    }

    fun authHeaderPresent() = !token.isNullOrBlank()
}
