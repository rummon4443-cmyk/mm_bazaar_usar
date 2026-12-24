package com.mmbazaar.user.checkout.ui

interface CheckoutActionsOwner {
    fun isCheckoutWhatsAppEnabled(): Boolean
    fun paymentNumberFor(paymentCode: String): String?
    fun availablePaymentCodes(): List<String>
    fun sendCheckoutWhatsApp(
        name: String,
        phone: String,
        address: String,
        notes: String,
        paymentCode: String,
        couponCode: String,
        discount: Double,
        deliveryZone: String
    )
}
