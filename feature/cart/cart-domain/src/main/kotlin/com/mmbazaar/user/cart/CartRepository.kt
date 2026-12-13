package com.mmbazaar.user.cart

interface CartRepository {
    suspend fun getItems(): List<CartItem>
    suspend fun saveItems(items: List<CartItem>)
}
