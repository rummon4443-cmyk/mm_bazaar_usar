package com.mmbazaar.user.checkout

/**
 * Validates customer-controlled checkout input before any repository/network call.
 * Prices are validated separately because the server remains the source of truth.
 */
class ValidateCheckoutRequestUseCase {
    operator fun invoke(request: CheckoutRequest) {
        require(request.lines.isNotEmpty()) { "কার্ট খালি" }
        require(request.lines.all { line ->
            line.productId.isNotBlank() &&
                line.title.isNotBlank() &&
                line.quantity in 1..99 &&
                line.unitPrice.isFinite() &&
                line.unitPrice >= 0.0
        }) { "কার্টের পণ্যের তথ্য সঠিক নয়" }

        require(request.address.recipientName.isNotBlank()) { "প্রাপকের নাম লিখুন" }
        require(request.address.phone.filter(Char::isDigit).length >= 10) { "সঠিক ফোন নম্বর লিখুন" }
        require(request.address.addressLine.isNotBlank()) { "ডেলিভারি ঠিকানা লিখুন" }
        require(request.customerNote == null || request.customerNote.length <= 500) {
            "অতিরিক্ত নির্দেশনা ৫০০ অক্ষরের মধ্যে রাখুন"
        }
    }
}
