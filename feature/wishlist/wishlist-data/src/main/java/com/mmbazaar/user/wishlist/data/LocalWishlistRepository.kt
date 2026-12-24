package com.mmbazaar.user.wishlist.data

import android.content.Context
import com.mmbazaar.user.core.datastore.UserPreferencesStore
import com.mmbazaar.user.wishlist.WishlistRepository
import org.json.JSONArray

class LocalWishlistRepository(context: Context) : WishlistRepository {
    private val preferences = UserPreferencesStore(context)

    override suspend fun getProductIds(): Set<String> {
        val array = runCatching { JSONArray(preferences.getString(WISHLIST_KEY, "[]") ?: "[]") }
            .getOrDefault(JSONArray())
        return buildSet {
            for (index in 0 until array.length()) {
                array.optString(index).takeIf(String::isNotBlank)?.let(::add)
            }
        }
    }

    override suspend fun add(productId: String) {
        save(getProductIds() + productId)
    }

    override suspend fun remove(productId: String) {
        save(getProductIds() - productId)
    }

    override suspend fun replaceProductIds(productIds: Set<String>) {
        save(productIds)
    }

    private fun save(ids: Set<String>) {
        preferences.putString(WISHLIST_KEY, JSONArray(ids.toList()).toString())
    }

    private companion object {
        const val WISHLIST_KEY = "wishlist"
    }
}
