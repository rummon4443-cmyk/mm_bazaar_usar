package com.mmbazaar.user.checkout

import kotlin.math.roundToInt

/** Provider-independent coupon rules. Data layer is responsible only for loading the offer. */
data class CouponOffer(
    val type: String,
    val value: Double,
    val minimumOrder: Double = 0.0,
    val maximumDiscount: Double? = null,
    val usageLimit: Int = 0,
    val usedCount: Int = 0,
    val expiresAtMillis: Long? = null
)

object CouponDiscountPolicy {
    fun calculate(offer: CouponOffer, subtotal: Double, nowMillis: Long): Double {
        require(subtotal.isFinite() && subtotal >= 0.0) { "পণ্যের মোট মূল্য সঠিক নয়" }
        require(offer.value.isFinite() && offer.value >= 0.0) { "কুপনের ছাড় সঠিক নয়" }
        require(offer.minimumOrder.isFinite() && offer.minimumOrder >= 0.0) { "কুপনের ন্যূনতম অর্ডার সঠিক নয়" }
        require(offer.maximumDiscount == null || (offer.maximumDiscount.isFinite() && offer.maximumDiscount >= 0.0)) {
            "কুপনের সর্বোচ্চ ছাড় সঠিক নয়"
        }
        require(offer.expiresAtMillis == null || offer.expiresAtMillis >= nowMillis) { "কুপনের মেয়াদ শেষ" }
        require(offer.usageLimit <= 0 || offer.usageLimit > offer.usedCount) { "কুপনের ব্যবহার সীমা শেষ" }
        require(subtotal >= offer.minimumOrder) {
            "ন্যূনতম অর্ডার ৳${offer.minimumOrder.roundToInt()}"
        }

        var discount = if (offer.type == "percent") {
            (subtotal * offer.value / 100.0).roundToInt().toDouble()
        } else offer.value
        offer.maximumDiscount?.let { discount = minOf(discount, it) }
        return discount.coerceIn(0.0, subtotal)
    }
}
