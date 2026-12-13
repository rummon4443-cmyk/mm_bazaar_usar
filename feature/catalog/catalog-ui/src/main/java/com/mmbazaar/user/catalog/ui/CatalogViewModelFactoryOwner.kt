package com.mmbazaar.user.catalog.ui

import androidx.lifecycle.ViewModelProvider

interface CatalogViewModelFactoryOwner {
    fun catalogViewModelFactory(): ViewModelProvider.Factory
}
