package com.mmbazaar.user.checkout

interface CheckoutRepository {
    suspend fun quote(lines: List<CheckoutLine>, address: DeliveryAddress): CheckoutQuote
    suspend fun submit(request: CheckoutRequest): String
}
