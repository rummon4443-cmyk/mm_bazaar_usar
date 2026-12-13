package com.mmbazaar.user.checkout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ValidateCheckoutQuoteUseCaseTest {
    private val validate = ValidateCheckoutQuoteUseCase()

    @Test
    fun acceptsValidQuoteAndComputesPayableTotal() {
        val quote = validate(CheckoutQuote(itemSubtotal = 500.0, deliveryFee = 60.0, discount = 40.0))
        assertEquals(520.0, quote.payableTotal)
    }

    @Test
    fun includesTaxInPayableTotal() {
        val quote = validate(CheckoutQuote(itemSubtotal = 500.0, deliveryFee = 60.0, discount = 40.0, tax = 25.0))
        assertEquals(545.0, quote.payableTotal)
    }

    @Test
    fun rejectsNegativeAndNonFiniteAmounts() {
        assertFailsWith<IllegalArgumentException> {
            validate(CheckoutQuote(itemSubtotal = -1.0, deliveryFee = 0.0))
        }
        assertFailsWith<IllegalArgumentException> {
            validate(CheckoutQuote(itemSubtotal = Double.NaN, deliveryFee = 0.0))
        }
        assertFailsWith<IllegalArgumentException> {
            validate(CheckoutQuote(itemSubtotal = 100.0, deliveryFee = 10.0, discount = 111.0))
        }
        assertFailsWith<IllegalArgumentException> {
            validate(CheckoutQuote(itemSubtotal = 100.0, deliveryFee = 10.0, tax = Double.NaN))
        }
    }
}
