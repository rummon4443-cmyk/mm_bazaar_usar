package com.mmbazaar.user.cart

class RemoveCartItemUseCase(private val repository: CartRepository) {
    suspend operator fun invoke(key: String): List<CartItem> {
        val items = repository.getItems().filterNot { it.key == key }
        repository.saveItems(items)
        return items
    }
}
