package com.mmbazaar.user.checkout

class SubmitOrderUseCase(private val repository: CheckoutRepository) {
    suspend operator fun invoke(request: CheckoutRequest): String {
        require(request.lines.isNotEmpty()) { "কার্ট খালি" }
        require(request.lines.all { it.productId.isNotBlank() && it.quantity > 0 && it.unitPrice >= 0.0 }) {
            "কার্টের পণ্যের তথ্য সঠিক নয়"
        }
        require(request.address.recipientName.isNotBlank()) { "প্রাপকের নাম লিখুন" }
        require(request.address.phone.isNotBlank()) { "মোবাইল নম্বর লিখুন" }
        require(request.address.addressLine.isNotBlank()) { "সম্পূর্ণ ঠিকানা লিখুন" }
        return repository.submit(request).also { id -> require(id.isNotBlank()) { "অর্ডার নম্বর পাওয়া যায়নি" } }
    }
}
