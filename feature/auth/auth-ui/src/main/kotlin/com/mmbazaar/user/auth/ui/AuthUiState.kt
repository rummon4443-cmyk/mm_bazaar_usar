package com.mmbazaar.user.auth.ui

import com.mmbazaar.user.auth.AuthUser

data class AuthUiState(
    val isLoading: Boolean = false,
    val user: AuthUser? = null,
    val message: String? = null,
    val error: String? = null
)
