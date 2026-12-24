package com.mmbazaar.user.home.data

import com.mmbazaar.user.core.network.Supabase
import com.mmbazaar.user.home.*
import org.json.JSONArray
import org.json.JSONObject

class SupabaseHomeRepository(private val api: Supabase) : HomeRepository {
    override suspend fun loadStoreSettings(): StoreSettings {
        val rows = api.select("settings", "select=*")
        var globalConfig = JSONObject()
        var featureToggles = JSONObject()
        for (index in 0 until rows.length()) {
            val row = rows.optJSONObject(index) ?: continue
            when (row.optString("id")) {
                "global_config" -> globalConfig = row.optJSONObject("data") ?: JSONObject()
                "feature_toggles" -> featureToggles = row.optJSONObject("data") ?: JSONObject()
            }
        }
        return StoreSettings(globalConfig.toString(), featureToggles.toString())
    }

    override suspend fun loadProductPage(offset: Int, limit: Int): List<HomeProduct> {
        require(offset >= 0) { "offset cannot be negative" }
        require(limit in 1..100) { "limit must be between 1 and 100" }
        val rows = api.selectPage("products", PRODUCT_SELECT_QUERY, offset, limit)
        return (0 until rows.length()).mapNotNull { index -> rows.optJSONObject(index)?.toHomeProduct() }
    }

    override suspend fun load(): HomeContent {
        val banners = api.select("banners", "select=*&order=sort_order.asc")
        val categories = api.select("categories", "select=*&order=sort_order.asc")
        val products = api.selectPage(
            "products",
            PRODUCT_SELECT_QUERY,
            0,
            INITIAL_PRODUCT_PAGE_SIZE
        )
        return HomeContent(
            banners = (0 until banners.length()).mapNotNull { index ->
                banners.optJSONObject(index)?.let { row ->
                    HomeBanner(
                        id = row.optString("id"),
                        imageUrl = row.optString("image_url"),
                        title = row.optString("title"),
                        linkUrl = row.optString("link_url"),
                        sortOrder = row.optInt("sort_order"),
                        isActive = row.optBoolean("is_active", true)
                    )
                }
            },
            featuredProducts = (0 until products.length()).mapNotNull { index ->
                products.optJSONObject(index)?.toHomeProduct()
            },
            categories = (0 until categories.length()).mapNotNull { index ->
                categories.optJSONObject(index)?.let { row ->
                    HomeCategory(
                        id = row.optString("id"),
                        name = row.optString("name"),
                        imageUrl = row.optString("image_url"),
                        description = row.optString("description"),
                        sortOrder = row.optInt("sort_order"),
                        isActive = row.optBoolean("is_active", true)
                    )
                }
            }
        )
    }

    private fun JSONObject.toHomeProduct(): HomeProduct {
        val variantObject = optJSONObject("variant_stock") ?: JSONObject()
        val variants = buildMap {
            val keys = variantObject.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                put(key, variantObject.optInt(key, 0))
            }
        }
        return HomeProduct(
            id = optString("id"),
            title = optString("title"),
            price = optDouble("price"),
            oldPrice = optDouble("old_price"),
            brand = optString("brand"),
            description = optString("description"),
            categoryId = optString("category_id"),
            categoryReviewStatus = optString("category_review_status"),
            stock = optInt("stock"),
            imageUrl = optString("image_url"),
            imageGallery = optJSONArray("image_gallery").toStringList(),
            sizes = optJSONArray("sizes").toStringList(),
            colors = optJSONArray("colors").toStringList(),
            variantStock = variants,
            isFlashSale = optBoolean("is_flash_sale"),
            flashEndsAt = optString("flash_ends_at"),
            averageRating = optDouble("avg_rating"),
            reviewCount = optInt("review_count"),
            isActive = optBoolean("is_active", true),
            createdAt = optString("created_at")
        )
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { index ->
            optString(index).takeIf(String::isNotBlank)
        }
    }

    private companion object {
        const val INITIAL_PRODUCT_PAGE_SIZE = 40
        const val PRODUCT_SELECT_QUERY = "select=id,title,price,old_price,brand,description,category_id,category_review_status,stock,image_url,image_gallery,sizes,colors,variant_stock,is_flash_sale,flash_ends_at,avg_rating,review_count,is_active,created_at&order=created_at.desc,id.asc"
    }
}
