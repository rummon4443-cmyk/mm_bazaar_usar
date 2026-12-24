package com.mmbazaar.user.auth

class SignInUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(request: SignInRequest): AuthUser {
        require(request.email.isNotBlank()) { "ইমেইল লিখুন" }
        require(request.email.contains('@')) { "সঠিক ইমেইল লিখুন" }
        require(request.password.isNotBlank()) { "পাসওয়ার্ড লিখুন" }
        return repository.signIn(request)
    }
}
