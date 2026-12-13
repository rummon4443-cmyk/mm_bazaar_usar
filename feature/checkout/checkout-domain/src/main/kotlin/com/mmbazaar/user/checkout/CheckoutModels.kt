package com.mmbazaar.user.checkout

data class CheckoutLine(
    val productId: String,
    val title: String,
    val quantity: Int,
    val unitPrice: Double,
    val size: String = "",
    val color: String = ""
) {
    val lineTotal: Double get() = quantity * unitPrice
}

data class DeliveryAddress(
    val recipientName: String,
    val phone: String,
    val addressLine: String,
    /** Legacy checkout zone: "in" (inside Dhaka) or "out" (outside Dhaka). */
    val deliveryZone: String = "in"
)

enum class PaymentMethod { CASH_ON_DELIVERY, ONLINE }

data class CheckoutRequest(
    val lines: List<CheckoutLine>,
    val address: DeliveryAddress,
    val paymentMethod: PaymentMethod,
    val customerNote: String? = null,
    /** Keep exact legacy provider codes: cod, bkash, nagad. */
    val paymentCode: String = if (paymentMethod == PaymentMethod.CASH_ON_DELIVERY) "cod" else "bkash",
    val transactionId: String = "",
    val couponCode: String = ""
)

data class CheckoutQuote(
    val itemSubtotal: Double,
    val deliveryFee: Double,
    val discount: Double = 0.0,
    val tax: Double = 0.0
) {
    val payableTotal: Double get() = (itemSubtotal + deliveryFee + tax - discount).coerceAtLeast(0.0)
}

data class CheckoutSubmission(
    val orderId: String,
    /** Guest access token is returned by place_order_with_guest_token and must be stored locally. */
    val guestAccessToken: String? = null
)
