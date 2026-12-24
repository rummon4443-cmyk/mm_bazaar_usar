package com.mmbazaar.user.cart

/** Replaces the persisted cart with the latest user-visible cart snapshot. */
class ReplaceCartItemsUseCase(private val repository: CartRepository) {
    suspend operator fun invoke(items: List<CartItem>) {
        require(items.all { it.quantity > 0 }) { "Cart quantity must be positive" }
        repository.saveItems(items)
    }
}
