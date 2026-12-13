package com.mmbazaar.user.cart.ui

import androidx.lifecycle.ViewModelProvider

interface CartViewModelFactoryOwner {
    fun cartViewModelFactory(): ViewModelProvider.Factory
}
