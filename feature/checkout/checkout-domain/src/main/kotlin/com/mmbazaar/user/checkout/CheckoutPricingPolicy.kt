package com.mmbazaar.user.checkout

import kotlin.math.roundToInt

data class CheckoutPricingConfig(
    val deliveryInside: Double = 60.0,
    val deliveryOutside: Double = 120.0,
    val freeDeliveryThreshold: Double = 0.0,
    val taxPercent: Double = 0.0
)

/** Pure checkout pricing rules shared by all checkout entry points. */
object CheckoutPricingPolicy {
    fun quote(
        lines: List<CheckoutLine>,
        deliveryZone: String,
        discount: Double,
        config: CheckoutPricingConfig
    ): CheckoutQuote {
        val subtotal = lines.sumOf { it.lineTotal }
        require(subtotal.isFinite() && subtotal >= 0.0) { "পণ্যের মোট মূল্য সঠিক নয়" }
        require(discount.isFinite() && discount >= 0.0) { "কুপনের ছাড় সঠিক নয়" }
        require(config.deliveryInside.isFinite() && config.deliveryInside >= 0.0)
        require(config.deliveryOutside.isFinite() && config.deliveryOutside >= 0.0)
        require(config.freeDeliveryThreshold.isFinite() && config.freeDeliveryThreshold >= 0.0)
        require(config.taxPercent.isFinite() && config.taxPercent >= 0.0)

        val appliedDiscount = discount.coerceAtMost(subtotal)
        val afterDiscount = (subtotal - appliedDiscount).coerceAtLeast(0.0)
        val freeDelivery = config.freeDeliveryThreshold > 0.0 &&
            afterDiscount >= config.freeDeliveryThreshold
        val delivery = when {
            freeDelivery -> 0.0
            deliveryZone == "in" -> config.deliveryInside
            else -> config.deliveryOutside
        }
        val tax = (afterDiscount * config.taxPercent / 100.0).roundToInt().toDouble()
        return CheckoutQuote(subtotal, delivery, appliedDiscount, tax)
    }
}
