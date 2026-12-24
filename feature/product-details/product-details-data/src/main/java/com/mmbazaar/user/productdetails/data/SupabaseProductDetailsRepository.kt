package com.mmbazaar.user.productdetails.data

import android.net.Uri
import com.mmbazaar.user.core.network.Supabase
import com.mmbazaar.user.productdetails.ProductDetails
import com.mmbazaar.user.productdetails.ProductDetailsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class SupabaseProductDetailsRepository(
    private val supabase: Supabase
) : ProductDetailsRepository {
    override suspend fun getProduct(productId: String): ProductDetails? = withContext(Dispatchers.IO) {
        val rows = supabase.select(
            "products",
            "select=*&id=eq.${Uri.encode(productId)}&limit=1"
        )
        rows.optJSONObject(0)?.toProductDetails()
    }

    private fun JSONObject.toProductDetails(): ProductDetails {
        val variantObject = optJSONObject("variant_stock") ?: JSONObject()
        val variants = buildMap {
            val keys = variantObject.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                put(key, variantObject.optInt(key, 0).coerceAtLeast(0))
            }
        }
        return ProductDetails(
            id = optString("id"),
            title = optString("title"),
            brand = optString("brand"),
            description = optString("description"),
            price = optDouble("price"),
            oldPrice = optDouble("old_price", optDouble("oldPrice")),
            imageUrl = optString("image_url").ifBlank { optString("imageUrl") },
            gallery = optStringList(optJSONArray("image_gallery") ?: optJSONArray("imageGallery")),
            sizes = optStringList(optJSONArray("sizes")),
            colors = optStringList(optJSONArray("colors")),
            stock = optInt("stock", 0).coerceAtLeast(0),
            variantStock = variants,
            categoryId = optString("category_id"),
            categoryReviewStatus = optString("category_review_status"),
            isFlashSale = optBoolean("is_flash_sale"),
            flashEndsAt = optString("flash_ends_at"),
            averageRating = optDouble("avg_rating"),
            reviewCount = optInt("review_count"),
            isActive = optBoolean("is_active", true),
            createdAt = optString("created_at")
        )
    }

    private fun optStringList(array: JSONArray?): List<String> =
        if (array == null) emptyList() else buildList {
            for (index in 0 until array.length()) {
                array.optString(index).takeIf(String::isNotBlank)?.let(::add)
            }
        }
}
