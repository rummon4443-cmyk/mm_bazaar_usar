package com.mmbazaar.user.cart

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CartUseCaseTest {
    private class FakeCartRepository : CartRepository {
        var items: List<CartItem> = emptyList()
        override suspend fun getItems() = items
        override suspend fun saveItems(items: List<CartItem>) { this.items = items }
    }

    @Test
    fun addMergesSameVariantAndRespectsAvailableStock() {
        val repository = FakeCartRepository()
        val useCase = AddCartItemUseCase(repository)
        val item = CartItem(
            product = CartProductSnapshot(
                id = "p-1",
                title = "Watch",
                price = 1200.0,
                imageUrl = "",
                stock = 0,
                variantStock = mapOf("Black|" to 3)
            ),
            quantity = 1,
            color = "Black"
        )

        kotlinx.coroutines.runBlocking {
            assertEquals(1, useCase(item).single().quantity)
            assertEquals(2, useCase(item).single().quantity)
            assertEquals(3, useCase(item).single().quantity)
            assertFailsWith<IllegalArgumentException> { useCase(item) }
        }
    }
}
