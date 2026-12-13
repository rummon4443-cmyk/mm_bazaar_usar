package com.mmbazaar.user.auth

class SignUpUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(request: SignUpRequest): AuthResult.Registered {
        require(request.name.isNotBlank()) { "নাম লিখুন" }
        require(request.email.contains('@')) { "সঠিক ইমেইল লিখুন" }
        require(request.password.length >= 6) { "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে" }
        require(Regex("^01[3-9][0-9]{8}$").matches(request.phone.filter(Char::isDigit))) { "সঠিক ১১ ডিজিটের বাংলাদেশি মোবাইল নম্বর দিন" }
        return repository.signUp(request)
    }
}
