package com.mmbazaar.user.catalog.data

import com.mmbazaar.user.catalog.CatalogProduct
import com.mmbazaar.user.catalog.CatalogQuery
import com.mmbazaar.user.catalog.CatalogRepository
import com.mmbazaar.user.core.network.Supabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class SupabaseCatalogRepository(
    private val supabase: Supabase
) : CatalogRepository {
    @Volatile private var cachedProducts: List<CatalogProduct>? = null

    override suspend fun getProducts(): List<CatalogProduct> {
        cachedProducts?.let { return it }
        return withContext(Dispatchers.IO) {
        val categories = supabase.selectAll("categories", "select=id,name,is_active")
        val categoryNames = buildMap {
            for (index in 0 until categories.length()) {
                val row = categories.optJSONObject(index) ?: continue
                if (row.optBoolean("is_active", true)) {
                    put(row.optString("id"), row.optString("name"))
                }
            }
        }
        val rows = supabase.selectAll(
            "products",
            "select=id,title,brand,description,category_id,price,old_price,created_at,stock,variant_stock,image_url,image_gallery,sizes,colors,avg_rating,review_count,is_active&order=created_at.desc,id.asc"
        )
        buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                if (!row.optBoolean("is_active", true)) continue
                add(row.toCatalogProduct(categoryNames))
            }
        }.also { cachedProducts = it }
        }
    }

    override suspend fun getRankedProductIds(query: CatalogQuery): List<String>? =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject()
                    .put("p_query", query.text)
                    .put("p_limit", 500)
                    .put("p_offset", 0)
                    .put("p_category_id", if (query.categoryId == "all") JSONObject.NULL else query.categoryId)
                    .put("p_min_price", if (query.minPrice > 0.0) query.minPrice else JSONObject.NULL)
                    .put("p_max_price", if (query.maxPrice < Double.MAX_VALUE) query.maxPrice else JSONObject.NULL)
                    .put("p_in_stock_only", query.inStockOnly)
                val rows = JSONArray(supabase.rpc("mmb_search_products", payload))
                buildList {
                    for (index in 0 until rows.length()) {
                        rows.optJSONObject(index)?.optString("product_id")
                            ?.takeIf(String::isNotBlank)?.let(::add)
                    }
                }
            }.getOrNull()
        }

    private fun optStringList(array: JSONArray?): List<String> =
        if (array == null) emptyList() else buildList {
            for (index in 0 until array.length()) {
                array.optString(index).takeIf(String::isNotBlank)?.let(::add)
            }
        }

    private fun JSONObject.toCatalogProduct(categoryNames: Map<String, String>): CatalogProduct {
        val variantStock = optJSONObject("variant_stock")
        val variants = buildMap {
            if (variantStock != null) {
                val keys = variantStock.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, variantStock.optInt(key, 0).coerceAtLeast(0))
                }
            }
        }
        val baseStock = optInt("stock", 0).coerceAtLeast(0)
        val stock = if (variants.isNotEmpty()) variants.values.sum() else baseStock
        val categoryId = optString("category_id")
        return CatalogProduct(
            id = optString("id"),
            title = optString("title"),
            brand = optString("brand"),
            description = optString("description"),
            categoryId = categoryId,
            categoryName = categoryNames[categoryId].orEmpty(),
            price = optDouble("price"),
            createdAt = optString("created_at"),
            availableStock = stock,
            imageUrl = optString("image_url").ifBlank { optString("imageUrl") },
            stock = baseStock,
            variantStock = variants,
            oldPrice = optDouble("old_price", optDouble("oldPrice")),
            sizes = optStringList(optJSONArray("sizes")),
            colors = optStringList(optJSONArray("colors")),
            imageGallery = optStringList(optJSONArray("image_gallery") ?: optJSONArray("imageGallery")),
            averageRating = optDouble("avg_rating"),
            reviewCount = optInt("review_count")
        )
    }
}
