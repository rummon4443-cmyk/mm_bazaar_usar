package com.mmbazaar.user.support.data

import com.mmbazaar.user.core.network.Supabase
import com.mmbazaar.user.support.SupportMessage
import com.mmbazaar.user.support.SupportRepository
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class SupabaseSupportRepository(private val api: Supabase) : SupportRepository {
    override fun currentUserId(): String? = api.userId

    private fun nowIso(): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date())

    private suspend fun ensureChat(lastMessage: String = "") {
        val uid = api.userId ?: error("লগইন প্রয়োজন")
        val profile = api.select("users", "select=name,phone&id=eq.$uid&limit=1").optJSONObject(0)
            ?: JSONObject()
        val payload = JSONObject()
            .put("id", uid)
            .put("user_id", uid)
            .put("user_name", profile.optString("name").ifBlank { api.email.orEmpty() })
            .put("phone", profile.optString("phone"))
            .put("email", api.email)
            .put("last_message", lastMessage)
            .put("unread_for_admin", lastMessage.isNotBlank())
            .put("unread_for_user", false)
            .put("updated_at", nowIso())
        api.upsert("chats", payload)
    }

    override suspend fun getMessages(): List<SupportMessage> {
        val uid = api.userId ?: return emptyList()
        val rows = api.select(
            "chat_messages",
            "select=*&chat_id=eq.$uid&order=timestamp.asc&limit=100"
        )
        val starredRows = api.select(
            "chat_message_stars",
            "select=message_id&chat_id=eq.$uid&user_id=eq.$uid"
        )
        val starred = HashSet<String>().apply {
            for (i in 0 until starredRows.length()) add(starredRows.getJSONObject(i).optString("message_id"))
        }
        return (0 until rows.length()).mapNotNull { i ->
            rows.optJSONObject(i)?.let { row ->
                val id = row.optString("id")
                SupportMessage(
                    id = id,
                    senderId = row.optString("sender_id"),
                    text = row.optString("text"),
                    timestamp = row.optString("timestamp"),
                    messageType = row.optString("message_type", "text"),
                    attachmentPath = row.optString("attachment_path"),
                    attachmentName = row.optString("attachment_name"),
                    attachmentMime = row.optString("attachment_mime"),
                    attachmentSize = row.optLong("attachment_size"),
                    readAt = row.optString("read_at"),
                    replyToId = row.optString("reply_to_id"),
                    editedAt = row.optString("edited_at"),
                    deletedAt = row.optString("deleted_at"),
                    isStarred = starred.contains(id)
                )
            }
        }
    }

    override suspend fun getLatestIncomingMessage(): SupportMessage? {
        val uid = api.userId ?: return null
        val row = api.select(
            "chat_messages",
            "select=id,sender_id,text,timestamp&chat_id=eq.$uid&order=timestamp.desc&limit=1"
        ).optJSONObject(0) ?: return null
        return SupportMessage(
            id = row.optString("id"),
            senderId = row.optString("sender_id"),
            text = row.optString("text"),
            timestamp = row.optString("timestamp")
        )
    }

    override suspend fun hasUnreadMessages(): Boolean {
        val uid = api.userId ?: return false
        val row = api.select(
            "chats",
            "select=unread_for_user&id=eq.$uid&limit=1"
        ).optJSONObject(0)
        return row?.optBoolean("unread_for_user", false) == true
    }

    override suspend fun sendMessage(text: String, replyToId: String) {
        val uid = api.userId ?: error("লগইন প্রয়োজন")
        val message = text.trim()
        require(message.isNotBlank()) { "মেসেজ লিখুন" }
        ensureChat(message)
        val payload = JSONObject()
            .put("chat_id", uid)
            .put("sender_id", uid)
            .put("text", message)
            .put("timestamp", nowIso())
        if (replyToId.isNotBlank()) payload.put("reply_to_id", replyToId)
        api.insert("chat_messages", payload)
    }

    override suspend fun sendAttachment(
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        messageType: String
    ) {
        val uid = api.userId ?: error("লগইন প্রয়োজন")
        require(bytes.isNotEmpty() && bytes.size <= 25 * 1024 * 1024) {
            "ফাইল সর্বোচ্চ ২৫ MB হতে পারবে"
        }
        val safeName = fileName.ifBlank { "attachment" }
        val path = api.uploadChatAttachment(uid, safeName, mimeType, bytes)
        val label = when (messageType) {
            "image" -> "📷 ছবি"
            "video" -> "🎬 ভিডিও"
            "audio", "voice" -> "🎤 ভয়েস মেসেজ"
            else -> "📎 $safeName"
        }
        ensureChat(label)
        val now = nowIso()
        api.insert(
            "chat_messages",
            JSONObject()
                .put("chat_id", uid)
                .put("sender_id", uid)
                .put("text", "")
                .put("message_type", messageType)
                .put("attachment_path", path)
                .put("attachment_name", safeName)
                .put("attachment_mime", mimeType)
                .put("attachment_size", bytes.size)
                .put("timestamp", now)
        )
        api.update(
            "chats",
            "id=eq.$uid",
            JSONObject().put("last_message", label).put("unread_for_admin", true)
                .put("unread_for_user", false).put("updated_at", now)
        )
    }

    override suspend fun markRead() {
        val uid = api.userId ?: return
        val now = nowIso()
        api.update("chats", "id=eq.$uid", JSONObject().put("unread_for_user", false))
        api.update(
            "chat_messages",
            "chat_id=eq.$uid&sender_id=eq.admin&read_at=is.null",
            JSONObject().put("read_at", now)
        )
    }

    override suspend fun setPresence(isOnline: Boolean, typingUntil: String?) {
        val uid = api.userId ?: return
        val payload = JSONObject()
            .put("chat_id", uid)
            .put("user_id", uid)
            .put("role", "customer")
            .put("is_online", isOnline)
            .put("typing_until", typingUntil ?: JSONObject.NULL)
            .put("updated_at", nowIso())
        if (!isOnline) payload.put("last_seen_at", nowIso())
        api.upsert("chat_presence", payload)
    }

    override suspend fun getSupportStatus(): String {
        val uid = api.userId ?: return "সাপোর্ট টিমকে মেসেজ পাঠান"
        val staff = api.select(
            "chat_presence",
            "select=is_online,typing_until&chat_id=eq.$uid&role=eq.staff&limit=1"
        ).optJSONObject(0) ?: return "সাপোর্ট টিমকে মেসেজ পাঠান"
        val typingUntil = staff.optString("typing_until")
        val typingActive = runCatching {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                .apply { timeZone = TimeZone.getTimeZone("UTC") }
                .parse(typingUntil)?.time?.let { it > System.currentTimeMillis() } == true
        }.getOrDefault(false)
        return when {
            typingActive -> "এডমিন টিম লিখছে..."
            staff.optBoolean("is_online", false) -> "এডমিন টিম অনলাইনে"
            else -> "সাপোর্ট টিমকে মেসেজ পাঠান"
        }
    }

    override suspend fun getAttachmentUrl(path: String): String =
        api.createChatAttachmentSignedUrl(path)

    override suspend fun toggleReaction(messageId: String) {
        val uid = api.userId ?: error("লগইন প্রয়োজন")
        val existing = api.select(
            "chat_message_reactions",
            "select=id&chat_id=eq.$uid&message_id=eq.$messageId&user_id=eq.$uid&reaction=eq.%E2%9D%A4%EF%B8%8F&limit=1"
        )
        if (existing.length() > 0) {
            api.delete("chat_message_reactions", "id=eq.${existing.getJSONObject(0).optString("id")}")
        } else {
            api.insert(
                "chat_message_reactions",
                JSONObject().put("chat_id", uid).put("message_id", messageId)
                    .put("user_id", uid).put("reaction", "❤️")
            )
        }
    }

    override suspend fun toggleStar(messageId: String) {
        val uid = api.userId ?: error("লগইন প্রয়োজন")
        val existing = api.select(
            "chat_message_stars",
            "select=id&chat_id=eq.$uid&message_id=eq.$messageId&user_id=eq.$uid&limit=1"
        )
        if (existing.length() > 0) {
            api.delete("chat_message_stars", "id=eq.${existing.getJSONObject(0).optString("id")}")
        } else {
            api.insert(
                "chat_message_stars",
                JSONObject().put("chat_id", uid).put("message_id", messageId).put("user_id", uid)
            )
        }
    }

    override suspend fun editMessage(messageId: String, text: String) {
        val uid = api.userId ?: error("লগইন প্রয়োজন")
        require(text.isNotBlank()) { "মেসেজ লিখুন" }
        api.update(
            "chat_messages",
            "id=eq.$messageId&chat_id=eq.$uid&sender_id=eq.$uid&deleted_at=is.null",
            JSONObject().put("text", text.trim()).put("edited_at", nowIso())
        )
    }

    override suspend fun deleteMessage(messageId: String) {
        val uid = api.userId ?: error("লগইন প্রয়োজন")
        api.update(
            "chat_messages",
            "id=eq.$messageId&chat_id=eq.$uid&sender_id=eq.$uid&deleted_at=is.null",
            JSONObject().put("text", "এই মেসেজটি মুছে ফেলা হয়েছে").put("deleted_at", nowIso())
        )
    }

    override suspend fun forwardMessage(messageId: String) {
        val uid = api.userId ?: error("লগইন প্রয়োজন")
        val row = api.select(
            "chat_messages",
            "select=text,attachment_name&chat_id=eq.$uid&id=eq.$messageId&limit=1"
        ).optJSONObject(0) ?: error("মেসেজ পাওয়া যায়নি")
        val forwarded = "↪ ফরওয়ার্ডেড: " +
            row.optString("text").ifBlank { row.optString("attachment_name", "সংযুক্ত মেসেজ") }
        api.insert(
            "chat_messages",
            JSONObject().put("chat_id", uid).put("sender_id", uid)
                .put("text", forwarded).put("timestamp", nowIso())
        )
        api.update(
            "chats",
            "id=eq.$uid",
            JSONObject().put("last_message", forwarded)
                .put("unread_for_admin", true).put("unread_for_user", false).put("updated_at", nowIso())
        )
    }
}
