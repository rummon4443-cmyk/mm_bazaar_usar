package com.mmbazaar.user.auth

interface AuthRepository {
    suspend fun signIn(request: SignInRequest): AuthUser
    suspend fun signUp(request: SignUpRequest): AuthResult.Registered
    suspend fun requestPasswordReset(email: String)
    suspend fun signOut()
}
