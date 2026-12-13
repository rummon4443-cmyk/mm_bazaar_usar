package com.mmbazaar.user.checkout

data class CheckoutLine(
    val productId: String,
    val title: String,
    val quantity: Int,
    val unitPrice: Double,
    val variant: String? = null
) {
    val lineTotal: Double get() = quantity * unitPrice
}

data class DeliveryAddress(
    val recipientName: String,
    val phone: String,
    val addressLine: String,
    val area: String? = null
)

enum class PaymentMethod { CASH_ON_DELIVERY, ONLINE }

data class CheckoutRequest(
    val lines: List<CheckoutLine>,
    val address: DeliveryAddress,
    val paymentMethod: PaymentMethod,
    val customerNote: String? = null
)

data class CheckoutQuote(
    val itemSubtotal: Double,
    val deliveryFee: Double,
    val discount: Double = 0.0
) {
    val payableTotal: Double get() = (itemSubtotal + deliveryFee - discount).coerceAtLeast(0.0)
}
