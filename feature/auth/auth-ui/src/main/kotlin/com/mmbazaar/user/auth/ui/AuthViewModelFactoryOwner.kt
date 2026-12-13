package com.mmbazaar.user.auth.ui

import androidx.lifecycle.ViewModelProvider

interface AuthViewModelFactoryOwner {
    fun authViewModelFactory(): ViewModelProvider.Factory
}
