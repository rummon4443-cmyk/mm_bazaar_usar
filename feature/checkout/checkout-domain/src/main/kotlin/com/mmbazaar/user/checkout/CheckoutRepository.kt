package com.mmbazaar.user.checkout

interface CheckoutRepository {
    suspend fun quote(lines: List<CheckoutLine>, address: DeliveryAddress, couponCode: String = ""): CheckoutQuote
    suspend fun submit(request: CheckoutRequest): CheckoutSubmission
}
