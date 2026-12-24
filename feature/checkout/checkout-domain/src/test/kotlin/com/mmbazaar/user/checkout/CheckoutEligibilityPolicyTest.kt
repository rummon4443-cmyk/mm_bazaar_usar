package com.mmbazaar.user.checkout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class CheckoutEligibilityPolicyTest {
    private fun input(
        maintenance: Boolean = false,
        subtotal: Double = 500.0,
        minimum: Double = 0.0,
        hasItems: Boolean = true,
        guestEnabled: Boolean = true,
        authenticated: Boolean = false
    ) = CheckoutEligibility(maintenance, subtotal, minimum, hasItems, guestEnabled, authenticated)

    @Test
    fun blocksMaintenanceBeforeOtherChecks() {
        assertEquals(
            CheckoutBlockReason.MAINTENANCE,
            CheckoutEligibilityPolicy.evaluate(input(maintenance = true, hasItems = false))
        )
    }

    @Test
    fun blocksEmptyCartAndMinimumOrder() {
        assertEquals(
            CheckoutBlockReason.EMPTY_CART,
            CheckoutEligibilityPolicy.evaluate(input(hasItems = false))
        )
        assertEquals(
            CheckoutBlockReason.MINIMUM_ORDER,
            CheckoutEligibilityPolicy.evaluate(input(subtotal = 299.0, minimum = 300.0))
        )
    }

    @Test
    fun requiresLoginOnlyWhenGuestCheckoutIsDisabled() {
        assertEquals(
            CheckoutBlockReason.LOGIN_REQUIRED,
            CheckoutEligibilityPolicy.evaluate(input(guestEnabled = false))
        )
        assertNull(
            CheckoutEligibilityPolicy.evaluate(input(guestEnabled = true, authenticated = false))
        )
        assertNull(
            CheckoutEligibilityPolicy.evaluate(input(guestEnabled = false, authenticated = true))
        )
    }

    @Test
    fun acceptsValidCheckoutAndRejectsInvalidAmounts() {
        assertNull(CheckoutEligibilityPolicy.evaluate(input(subtotal = 300.0, minimum = 300.0)))
        assertFailsWith<IllegalArgumentException> {
            CheckoutEligibilityPolicy.evaluate(input(subtotal = Double.NaN))
        }
    }
}
