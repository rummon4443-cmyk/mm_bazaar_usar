package com.mmbazaar.user.auth

data class AuthUser(
    val id: String,
    val email: String,
    val accessToken: String? = null
)

data class SignInRequest(val email: String, val password: String)
data class SignUpRequest(val email: String, val password: String, val name: String, val phone: String = "")

sealed interface AuthResult {
    data class SignedIn(val user: AuthUser) : AuthResult
    data class Registered(val user: AuthUser?, val confirmationRequired: Boolean) : AuthResult
}
