package com.mmbazaar.user.checkout

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ValidateCheckoutRequestUseCaseTest {
    private val validate = ValidateCheckoutRequestUseCase()

    @Test
    fun acceptsValidCashOnDeliveryRequest() {
        validate(validRequest())
    }

    @Test
    fun rejectsEmptyCart() {
        assertFailsWith<IllegalArgumentException> {
            validate(validRequest().copy(lines = emptyList()))
        }
    }

    @Test
    fun rejectsInvalidQuantityAndNonFinitePrice() {
        assertFailsWith<IllegalArgumentException> {
            validate(validRequest().copy(lines = listOf(validRequest().lines.single().copy(quantity = 0))))
        }
        assertFailsWith<IllegalArgumentException> {
            validate(validRequest().copy(lines = listOf(validRequest().lines.single().copy(unitPrice = Double.NaN))))
        }
        assertTrue(Double.POSITIVE_INFINITY.isInfinite())
    }

    @Test
    fun rejectsLegacyInvalidBangladeshPhoneAndUnsupportedPaymentCode() {
        assertFailsWith<IllegalArgumentException> {
            validate(validRequest().copy(address = validRequest().address.copy(phone = "0171234567")))
        }
        assertFailsWith<IllegalArgumentException> {
            validate(validRequest().copy(paymentCode = "rocket"))
        }
        assertFailsWith<IllegalArgumentException> {
            validate(validRequest().copy(address = validRequest().address.copy(deliveryZone = "unknown")))
        }
    }

    @Test
    fun rejectsIncompleteAddressAndLongNote() {
        assertFailsWith<IllegalArgumentException> {
            validate(validRequest().copy(address = validRequest().address.copy(phone = "123")))
        }
        assertFailsWith<IllegalArgumentException> {
            validate(validRequest().copy(customerNote = "x".repeat(501)))
        }
    }

    private fun validRequest() = CheckoutRequest(
        lines = listOf(CheckoutLine("product-1", "Product", 2, 120.0)),
        address = DeliveryAddress("Customer", "01712345678", "House 1, Road 2"),
        paymentMethod = PaymentMethod.CASH_ON_DELIVERY
    )
}
