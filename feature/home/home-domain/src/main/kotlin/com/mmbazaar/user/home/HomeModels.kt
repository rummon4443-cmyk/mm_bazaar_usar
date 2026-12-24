package com.mmbazaar.user.home

data class HomeBanner(
    val id: String,
    val imageUrl: String,
    val title: String,
    val linkUrl: String,
    val sortOrder: Int,
    val isActive: Boolean
)

data class HomeCategory(
    val id: String,
    val name: String,
    val imageUrl: String,
    val description: String,
    val sortOrder: Int,
    val isActive: Boolean
)

data class HomeProduct(
    val id: String,
    val title: String,
    val price: Double,
    val oldPrice: Double,
    val brand: String,
    val description: String,
    val categoryId: String,
    val categoryReviewStatus: String,
    val stock: Int,
    val imageUrl: String,
    val imageGallery: List<String>,
    val sizes: List<String>,
    val colors: List<String>,
    val variantStock: Map<String, Int>,
    val isFlashSale: Boolean,
    val flashEndsAt: String,
    val averageRating: Double,
    val reviewCount: Int,
    val isActive: Boolean,
    val createdAt: String
) {
    fun availableStock(size: String = "", color: String = ""): Int {
        if (variantStock.isEmpty()) return stock.coerceAtLeast(0)
        if (size.isBlank() && color.isBlank()) return variantStock.values.sumOf { it.coerceAtLeast(0) }
        listOf("$size|$color", "$size|", "|$color", "|").forEach { key ->
            if (variantStock.containsKey(key)) return variantStock.getValue(key).coerceAtLeast(0)
        }
        return 0
    }
}

data class HomeContent(
    val banners: List<HomeBanner>,
    val featuredProducts: List<HomeProduct>,
    val categories: List<HomeCategory>
)

data class StoreSettings(val globalConfigJson: String, val featureTogglesJson: String)

interface HomeRepository {
    suspend fun load(): HomeContent
    suspend fun loadStoreSettings(): StoreSettings
    suspend fun loadProductPage(offset: Int, limit: Int): List<HomeProduct>
}

class GetHomeContentUseCase(private val repository: HomeRepository) {
    suspend operator fun invoke() = repository.load()
}

class GetStoreSettingsUseCase(private val repository: HomeRepository) {
    suspend operator fun invoke() = repository.loadStoreSettings()
}

class GetHomeProductPageUseCase(private val repository: HomeRepository) {
    suspend operator fun invoke(offset: Int, limit: Int) = repository.loadProductPage(offset, limit)
}
