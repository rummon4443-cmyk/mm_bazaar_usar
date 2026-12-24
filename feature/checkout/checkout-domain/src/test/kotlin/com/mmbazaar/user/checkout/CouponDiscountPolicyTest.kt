package com.mmbazaar.user.checkout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CouponDiscountPolicyTest {
    @Test
    fun calculatesPercentageDiscountAndAppliesMaximum() {
        val discount = CouponDiscountPolicy.calculate(
            CouponOffer(type = "percent", value = 20.0, maximumDiscount = 75.0),
            subtotal = 500.0,
            nowMillis = 1_000L
        )
        assertEquals(75.0, discount)
    }

    @Test
    fun calculatesFlatDiscountAndCapsAtSubtotal() {
        val discount = CouponDiscountPolicy.calculate(
            CouponOffer(type = "flat", value = 900.0),
            subtotal = 500.0,
            nowMillis = 1_000L
        )
        assertEquals(500.0, discount)
    }

    @Test
    fun rejectsExpiredExhaustedAndBelowMinimumCoupons() {
        assertFailsWith<IllegalArgumentException> {
            CouponDiscountPolicy.calculate(CouponOffer("flat", 20.0, expiresAtMillis = 999L), 500.0, 1_000L)
        }
        assertFailsWith<IllegalArgumentException> {
            CouponDiscountPolicy.calculate(CouponOffer("flat", 20.0, usageLimit = 2, usedCount = 2), 500.0, 1_000L)
        }
        assertFailsWith<IllegalArgumentException> {
            CouponDiscountPolicy.calculate(CouponOffer("flat", 20.0, minimumOrder = 600.0), 500.0, 1_000L)
        }
    }
}
