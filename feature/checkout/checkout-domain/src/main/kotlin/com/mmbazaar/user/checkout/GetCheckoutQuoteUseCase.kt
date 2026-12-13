package com.mmbazaar.user.checkout

class GetCheckoutQuoteUseCase(private val repository: CheckoutRepository) {
    suspend operator fun invoke(
        lines: List<CheckoutLine>,
        address: DeliveryAddress,
        couponCode: String = ""
    ): CheckoutQuote {
        require(lines.isNotEmpty()) { "কার্ট খালি" }
        require(lines.all { it.productId.isNotBlank() && it.quantity in 1..99 && it.unitPrice.isFinite() && it.unitPrice >= 0.0 }) {
            "কার্টের পণ্যের তথ্য সঠিক নয়"
        }
        require(address.recipientName.isNotBlank() && address.phone.isNotBlank() && address.addressLine.isNotBlank()) {
            "ডেলিভারি ঠিকানার তথ্য পূরণ করুন"
        }
        return ValidateCheckoutQuoteUseCase()(repository.quote(lines, address, couponCode))
    }
}
