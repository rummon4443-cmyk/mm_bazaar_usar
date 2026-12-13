package com.mmbazaar.user.catalog

data class CatalogQuery(
    val text: String = "",
    val categoryId: String = "all",
    val minPrice: Double = 0.0,
    val maxPrice: Double = Double.MAX_VALUE,
    val inStockOnly: Boolean = false,
    val sortMode: String = "newest"
)

interface CatalogRepository {
    suspend fun getProducts(): List<CatalogProduct>
    suspend fun getRankedProductIds(query: CatalogQuery): List<String>?
}
