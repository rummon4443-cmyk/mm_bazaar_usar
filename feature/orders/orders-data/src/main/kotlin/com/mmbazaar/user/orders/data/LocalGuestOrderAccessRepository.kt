package com.mmbazaar.user.orders.data

import android.content.Context
import com.mmbazaar.user.core.datastore.UserPreferencesStore
import com.mmbazaar.user.orders.GuestOrderAccess
import com.mmbazaar.user.orders.GuestOrderAccessRepository
import org.json.JSONArray
import org.json.JSONObject

/** Stores guest order IDs and their access tokens on-device without involving the UI layer. */
class LocalGuestOrderAccessRepository(context: Context) : GuestOrderAccessRepository {
    private val preferences = UserPreferencesStore(context)

    override suspend fun get(): GuestOrderAccess {
        val ids = runCatching { JSONArray(preferences.getString(ORDER_IDS_KEY, "[]") ?: "[]") }
            .getOrDefault(JSONArray())
        val tokens = runCatching { JSONObject(preferences.getString(TOKENS_KEY, "{}") ?: "{}") }
            .getOrDefault(JSONObject())
        val tokenMap = buildMap {
            val keys = tokens.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                tokens.optString(key).takeIf(String::isNotBlank)?.let { put(key, it) }
            }
        }
        return GuestOrderAccess(
            orderIds = (0 until ids.length()).map { ids.optString(it) }.filter(String::isNotBlank),
            accessTokens = tokenMap
        )
    }

    override suspend fun save(access: GuestOrderAccess) {
        preferences.putString(ORDER_IDS_KEY, JSONArray(access.orderIds.distinct()).toString())
        preferences.putString(TOKENS_KEY, JSONObject(access.accessTokens).toString())
    }

    private companion object {
        const val ORDER_IDS_KEY = "guest_orders"
        const val TOKENS_KEY = "guest_order_tokens"
    }
}
