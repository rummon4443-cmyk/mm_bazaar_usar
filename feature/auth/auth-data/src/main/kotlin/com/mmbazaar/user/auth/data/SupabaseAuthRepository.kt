package com.mmbazaar.user.auth.data

import com.mmbazaar.user.auth.AuthRepository
import com.mmbazaar.user.auth.AuthResult
import com.mmbazaar.user.auth.AuthUser
import com.mmbazaar.user.auth.SignInRequest
import com.mmbazaar.user.auth.SignUpRequest
import com.mmbazaar.user.core.network.Supabase

class SupabaseAuthRepository(private val supabase: Supabase) : AuthRepository {
    override suspend fun signIn(request: SignInRequest): AuthUser {
        val response = supabase.signIn(request.email.trim(), request.password)
        val user = response.optJSONObject("user")
        return AuthUser(
            id = user?.optString("id").orEmpty(),
            email = user?.optString("email")?.ifBlank { request.email.trim() } ?: request.email.trim(),
            accessToken = response.optString("access_token").takeIf(String::isNotBlank)
        )
    }

    override suspend fun signUp(request: SignUpRequest): AuthResult.Registered {
        val response = supabase.signUp(request.email.trim(), request.password, request.name.trim(), request.phone.trim())
        val user = response.optJSONObject("user")?.let {
            AuthUser(it.optString("id"), it.optString("email").ifBlank { request.email.trim() },
                response.optString("access_token").takeIf(String::isNotBlank))
        }
        return AuthResult.Registered(user, confirmationRequired = response.optString("access_token").isBlank())
    }

    override suspend fun requestPasswordReset(email: String) {
        supabase.resetPasswordForEmail(email)
    }

    override suspend fun signOut() {
        supabase.signOut()
    }
}
