package com.mmbazaar.user.productdetails.ui

import androidx.lifecycle.ViewModelProvider

interface ProductDetailsViewModelFactoryOwner {
    fun productDetailsViewModelFactory(): ViewModelProvider.Factory
}
