package com.mmbazaar.user.checkout

class SubmitOrderUseCase(private val repository: CheckoutRepository) {
    suspend operator fun invoke(request: CheckoutRequest): CheckoutSubmission {
        ValidateCheckoutRequestUseCase()(request)
        return repository.submit(request).also { result ->
            require(result.orderId.isNotBlank()) { "অর্ডার নম্বর পাওয়া যায়নি" }
        }
    }
}
