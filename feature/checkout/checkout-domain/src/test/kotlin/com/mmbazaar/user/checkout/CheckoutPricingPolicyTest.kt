package com.mmbazaar.user.checkout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CheckoutPricingPolicyTest {
    private val line = CheckoutLine("p1", "পণ্য", 2, 250.0)

    @Test
    fun calculatesInsideDeliveryAndRoundedTaxAfterDiscount() {
        val quote = CheckoutPricingPolicy.quote(
            listOf(line), "in", 40.0,
            CheckoutPricingConfig(deliveryInside = 60.0, deliveryOutside = 120.0, taxPercent = 5.0)
        )
        assertEquals(500.0, quote.itemSubtotal)
        assertEquals(60.0, quote.deliveryFee)
        assertEquals(40.0, quote.discount)
        assertEquals(23.0, quote.tax)
        assertEquals(543.0, quote.payableTotal)
    }

    @Test
    fun appliesFreeDeliveryThresholdAfterDiscount() {
        val quote = CheckoutPricingPolicy.quote(
            listOf(line), "out", 0.0,
            CheckoutPricingConfig(freeDeliveryThreshold = 500.0, deliveryOutside = 120.0)
        )
        assertEquals(0.0, quote.deliveryFee)
    }

    @Test
    fun capsDiscountAtSubtotalAndUsesOutsideDelivery() {
        val quote = CheckoutPricingPolicy.quote(
            listOf(line), "out", 900.0,
            CheckoutPricingConfig(deliveryOutside = 120.0)
        )
        assertEquals(500.0, quote.discount)
        assertEquals(120.0, quote.deliveryFee)
        assertEquals(120.0, quote.payableTotal)
    }

    @Test
    fun rejectsInvalidPricingInputs() {
        assertFailsWith<IllegalArgumentException> {
            CheckoutPricingPolicy.quote(listOf(line), "in", -1.0, CheckoutPricingConfig())
        }
        assertFailsWith<IllegalArgumentException> {
            CheckoutPricingPolicy.quote(listOf(line), "in", 0.0, CheckoutPricingConfig(taxPercent = Double.NaN))
        }
    }
}
