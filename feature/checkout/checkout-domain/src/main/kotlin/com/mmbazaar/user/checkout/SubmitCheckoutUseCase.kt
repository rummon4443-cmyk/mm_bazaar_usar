package com.mmbazaar.user.checkout

/**
 * Validates customer-controlled input before delegating to the existing
 * server-side order RPC. Server-side pricing and stock checks remain authoritative.
 */
class SubmitCheckoutUseCase(
    private val repository: CheckoutRepository,
    private val validate: ValidateCheckoutRequestUseCase = ValidateCheckoutRequestUseCase()
) {
    suspend operator fun invoke(request: CheckoutRequest): CheckoutSubmission {
        validate(request)
        return repository.submit(request).also { submission ->
            check(submission.orderId.isNotBlank()) { "অর্ডার নম্বর পাওয়া যায়নি" }
        }
    }
}
