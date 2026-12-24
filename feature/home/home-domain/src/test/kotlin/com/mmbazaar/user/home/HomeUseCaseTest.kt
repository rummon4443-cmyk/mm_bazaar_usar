package com.mmbazaar.user.home

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class HomeUseCaseTest {
    @Test
    fun productPageUseCaseDelegatesOffsetAndLimit() = runBlocking {
        val expected = listOf(product("p-1"), product("p-2"))
        val repository = FakeHomeRepository(productPage = expected)
        val result = GetHomeProductPageUseCase(repository)(offset = 40, limit = 20)
        assertEquals(expected, result)
        assertEquals(40 to 20, repository.requestedPage)
    }

    @Test
    fun availableStockUsesVariantQuantitiesAndClampsNegativeValues() {
        val item = product("p-stock").copy(
            stock = 99,
            variantStock = mapOf("M|Black" to 4, "L|Black" to -2)
        )
        assertEquals(2, item.availableStock())
        assertEquals(4, item.availableStock("M", "Black"))
        assertEquals(0, item.availableStock("L", "Black"))
        assertEquals(99, product("p-base").availableStock())
    }

    private fun product(id: String) = HomeProduct(
        id = id, title = "Test", price = 10.0, oldPrice = 12.0, brand = "Brand",
        description = "", categoryId = "", categoryReviewStatus = "", stock = 99,
        imageUrl = "", imageGallery = emptyList(), sizes = emptyList(), colors = emptyList(),
        variantStock = emptyMap(), isFlashSale = false, flashEndsAt = "",
        averageRating = 0.0, reviewCount = 0, isActive = true, createdAt = ""
    )

    private class FakeHomeRepository(
        private val productPage: List<HomeProduct>
    ) : HomeRepository {
        var requestedPage: Pair<Int, Int>? = null
        override suspend fun load() = HomeContent(emptyList(), emptyList(), emptyList())
        override suspend fun loadStoreSettings() = StoreSettings("{}", "{}")
        override suspend fun loadProductPage(offset: Int, limit: Int): List<HomeProduct> {
            requestedPage = offset to limit
            return productPage
        }
    }
}
