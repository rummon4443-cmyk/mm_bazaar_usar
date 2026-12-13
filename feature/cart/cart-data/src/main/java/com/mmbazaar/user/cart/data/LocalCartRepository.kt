package com.mmbazaar.user.cart.data

import android.content.Context
import com.mmbazaar.user.cart.CartItem
import com.mmbazaar.user.cart.CartProductSnapshot
import com.mmbazaar.user.cart.CartRepository
import com.mmbazaar.user.core.datastore.UserPreferencesStore
import org.json.JSONArray
import org.json.JSONObject

class LocalCartRepository(context: Context) : CartRepository {
    private val preferences = UserPreferencesStore(context)

    override suspend fun getItems(): List<CartItem> {
        val rows = runCatching { JSONArray(preferences.getString(CART_KEY, "[]") ?: "[]") }.getOrDefault(JSONArray())
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val product = row.optJSONObject("product") ?: continue
                val variantObject = product.optJSONObject("variant_stock") ?: JSONObject()
                val variants = buildMap {
                    val keys = variantObject.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        put(key, variantObject.optInt(key, 0))
                    }
                }
                add(
                    CartItem(
                        product = CartProductSnapshot(
                            id = product.optString("id"),
                            title = product.optString("title"),
                            price = product.optDouble("price"),
                            imageUrl = product.optString("image_url").ifBlank { product.optString("imageUrl") },
                            stock = product.optInt("stock", 0),
                            variantStock = variants,
                            dataSnapshot = product.toString()
                        ),
                        quantity = row.optInt("qty", 1).coerceAtLeast(1),
                        size = row.optString("size"),
                        color = row.optString("color")
                    )
                )
            }
        }
    }

    override suspend fun saveItems(items: List<CartItem>) {
        val rows = JSONArray()
        items.forEach { item ->
            val variantStock = JSONObject().apply {
                item.product.variantStock.forEach { (key, value) -> put(key, value) }
            }
            // Preserve unknown Supabase fields from the original cart snapshot so
            // the legacy checkout flow does not lose product metadata during edits.
            val product = runCatching { JSONObject(item.product.dataSnapshot) }
                .getOrDefault(JSONObject())
                .put("id", item.product.id)
                .put("title", item.product.title)
                .put("price", item.product.price)
                .put("image_url", item.product.imageUrl)
                .put("stock", item.product.stock)
                .put("variant_stock", variantStock)
            rows.put(
                JSONObject()
                    .put("product", product)
                    .put("qty", item.quantity)
                    .put("size", item.size)
                    .put("color", item.color)
            )
        }
        preferences.putString(CART_KEY, rows.toString())
    }

    private companion object {
        const val CART_KEY = "cart"
    }
}
