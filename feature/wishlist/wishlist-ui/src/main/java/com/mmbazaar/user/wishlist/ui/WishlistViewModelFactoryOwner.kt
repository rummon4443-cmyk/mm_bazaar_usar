package com.mmbazaar.user.wishlist.ui

import androidx.lifecycle.ViewModelProvider

interface WishlistViewModelFactoryOwner {
    fun wishlistViewModelFactory(): ViewModelProvider.Factory
}
