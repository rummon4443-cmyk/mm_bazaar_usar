package com.mmbazaar.user.checkout

import kotlin.test.Test
import kotlin.test.assertFailsWith

class CheckoutSubmissionPolicyTest {
    private fun rules(
        maintenance: Boolean = false,
        authenticated: Boolean = true,
        guestEnabled: Boolean = true,
        blocked: Boolean = false,
        payment: String = "cod",
        codEnabled: Boolean = true,
        bkashEnabled: Boolean = true,
        bkashConfigured: Boolean = true,
        nagadEnabled: Boolean = true,
        nagadConfigured: Boolean = true,
        trxRequired: Boolean = true,
        trx: String = "TX123",
        payable: Double = 500.0,
        minimum: Double = 300.0
    ) = CheckoutSubmissionRules(
        maintenance, authenticated, guestEnabled, blocked, payment, codEnabled,
        bkashEnabled, bkashConfigured, nagadEnabled, nagadConfigured,
        trxRequired, trx, payable, minimum
    )

    @Test
    fun acceptsValidCashAndOnlineSubmissions() {
        CheckoutSubmissionPolicy.validate(rules(payment = "cod"))
        CheckoutSubmissionPolicy.validate(rules(payment = "bkash"))
        CheckoutSubmissionPolicy.validate(rules(payment = "nagad"))
    }

    @Test
    fun rejectsMaintenanceGuestBlockedAndPaymentRules() {
        assertFailsWith<IllegalStateException> { CheckoutSubmissionPolicy.validate(rules(maintenance = true)) }
        assertFailsWith<IllegalStateException> { CheckoutSubmissionPolicy.validate(rules(authenticated = false, guestEnabled = false)) }
        assertFailsWith<IllegalStateException> { CheckoutSubmissionPolicy.validate(rules(blocked = true)) }
        assertFailsWith<IllegalStateException> { CheckoutSubmissionPolicy.validate(rules(payment = "cod", codEnabled = false)) }
        assertFailsWith<IllegalStateException> { CheckoutSubmissionPolicy.validate(rules(payment = "bkash", bkashConfigured = false)) }
        assertFailsWith<IllegalStateException> { CheckoutSubmissionPolicy.validate(rules(payment = "nagad", nagadEnabled = false)) }
    }

    @Test
    fun requiresTransactionIdAndMinimumOrder() {
        assertFailsWith<IllegalStateException> {
            CheckoutSubmissionPolicy.validate(rules(payment = "bkash", trx = ""))
        }
        assertFailsWith<IllegalStateException> {
            CheckoutSubmissionPolicy.validate(rules(payable = 299.0, minimum = 300.0))
        }
        CheckoutSubmissionPolicy.validate(rules(payment = "cod", trx = ""))
    }
}
