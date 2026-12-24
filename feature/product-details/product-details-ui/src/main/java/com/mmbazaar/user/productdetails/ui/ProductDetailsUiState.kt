package com.mmbazaar.user.productdetails.ui

import com.mmbazaar.user.productdetails.ProductDetails

data class ProductDetailsUiState(
    val isLoading: Boolean = false,
    val product: ProductDetails? = null,
    val errorMessage: String? = null
)
