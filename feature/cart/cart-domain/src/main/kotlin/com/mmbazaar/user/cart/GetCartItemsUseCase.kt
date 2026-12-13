package com.mmbazaar.user.cart

class GetCartItemsUseCase(private val repository: CartRepository) {
    suspend operator fun invoke(): List<CartItem> = repository.getItems()
}
