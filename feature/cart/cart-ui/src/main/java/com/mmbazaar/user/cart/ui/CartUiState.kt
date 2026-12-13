package com.mmbazaar.user.cart.ui

import com.mmbazaar.user.cart.CartItem

data class CartUiState(
    val isLoading: Boolean = false,
    val items: List<CartItem> = emptyList(),
    val errorMessage: String? = null
) {
    val subtotal: Double get() = items.sumOf { it.lineTotal }
    val totalQuantity: Int get() = items.sumOf { it.quantity }
}
