package com.mmbazaar.user.catalog.ui

import com.mmbazaar.user.catalog.CatalogProduct

data class CatalogUiState(
    val isLoading: Boolean = false,
    val products: List<CatalogProduct> = emptyList(),
    val errorMessage: String? = null
)
