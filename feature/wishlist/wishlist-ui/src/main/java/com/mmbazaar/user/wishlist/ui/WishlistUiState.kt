package com.mmbazaar.user.wishlist.ui

data class WishlistUiState(
    val isLoading: Boolean = false,
    val productIds: Set<String> = emptySet(),
    val errorMessage: String? = null
)
