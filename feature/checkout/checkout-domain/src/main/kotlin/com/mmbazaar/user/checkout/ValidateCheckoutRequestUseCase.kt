package com.mmbazaar.user.checkout

/** Validates customer input. Final stock and pricing validation stays on the server. */
class ValidateCheckoutRequestUseCase {
    operator fun invoke(request: CheckoutRequest) {
        require(request.lines.isNotEmpty()) { "কার্ট খালি" }
        require(request.lines.all { line ->
            line.productId.isNotBlank() && line.title.isNotBlank() &&
                line.quantity in 1..99 && line.unitPrice.isFinite() && line.unitPrice >= 0.0
        }) { "কার্টের পণ্যের তথ্য সঠিক নয়" }
        require(request.address.recipientName.isNotBlank()) { "প্রাপকের নাম লিখুন" }
        val phone = request.address.phone.filter(Char::isDigit)
        require(Regex("^01[3-9][0-9]{8}$").matches(phone)) { "সঠিক ১১ ডিজিটের নম্বর দিন" }
        require(request.address.addressLine.isNotBlank()) { "ডেলিভারি ঠিকানা লিখুন" }
        require(request.address.deliveryZone in setOf("in", "out")) { "ডেলিভারি এলাকা সঠিক নয়" }
        require(request.paymentCode in setOf("cod", "bkash", "nagad")) { "পেমেন্ট পদ্ধতি সঠিক নয়" }
        require(request.customerNote == null || request.customerNote.length <= 500) {
            "অতিরিক্ত নির্দেশনা ৫০০ অক্ষরের মধ্যে রাখুন"
        }
        require(request.transactionId.length <= 120) { "TrxID সঠিক নয়" }
        require(request.couponCode.length <= 64) { "কুপন কোড সঠিক নয়" }
    }
}
