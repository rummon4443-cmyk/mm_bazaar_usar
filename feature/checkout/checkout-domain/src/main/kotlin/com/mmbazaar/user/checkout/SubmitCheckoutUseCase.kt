package com.mmbazaar.user.checkout

/**
 * Keeps validation at the domain boundary and delegates order creation to the
 * repository, which must use the existing server-side checkout contract.
 */
class SubmitCheckoutUseCase(
    private val repository: CheckoutRepository,
    private val validate: ValidateCheckoutRequestUseCase = ValidateCheckoutRequestUseCase()
) {
    suspend operator fun invoke(request: CheckoutRequest): String {
        validate(request)
        return repository.submit(request).also { orderId ->
            check(orderId.isNotBlank()) { "অর্ডার নম্বর পাওয়া যায়নি" }
        }
    }
}
