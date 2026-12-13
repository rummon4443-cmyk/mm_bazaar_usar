package com.mmbazaar.user.checkout

class GetCheckoutQuoteUseCase(private val repository: CheckoutRepository) {
    suspend operator fun invoke(lines: List<CheckoutLine>, address: DeliveryAddress): CheckoutQuote {
        require(lines.isNotEmpty()) { "কার্ট খালি" }
        require(lines.all { it.productId.isNotBlank() && it.quantity > 0 && it.unitPrice >= 0.0 }) {
            "কার্টের পণ্যের তথ্য সঠিক নয়"
        }
        require(address.recipientName.isNotBlank() && address.phone.isNotBlank() && address.addressLine.isNotBlank()) {
            "ডেলিভারি ঠিকানার তথ্য পূরণ করুন"
        }
        return repository.quote(lines, address)
    }
}
