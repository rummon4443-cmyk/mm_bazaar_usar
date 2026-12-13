package com.mmbazaar.user.auth

class RequestPasswordResetUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String) {
        require(email.contains('@')) { "সঠিক ইমেইল লিখুন" }
        repository.requestPasswordReset(email.trim())
    }
}
