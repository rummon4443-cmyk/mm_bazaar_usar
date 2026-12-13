package com.mmbazaar.user.checkout.ui

import androidx.lifecycle.ViewModelProvider

interface CheckoutViewModelFactoryOwner {
    fun checkoutViewModelFactory(): ViewModelProvider.Factory
}
