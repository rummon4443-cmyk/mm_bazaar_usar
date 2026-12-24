package com.mmbazaar.user.checkout

data class CheckoutSubmissionRules(
    val maintenanceMode: Boolean,
    val isAuthenticated: Boolean,
    val guestCheckoutEnabled: Boolean,
    val isBlocked: Boolean,
    val paymentCode: String,
    val cashOnDeliveryEnabled: Boolean,
    val bkashEnabled: Boolean,
    val bkashNumberConfigured: Boolean,
    val nagadEnabled: Boolean,
    val nagadNumberConfigured: Boolean,
    val transactionIdRequired: Boolean,
    val transactionId: String,
    val payableTotal: Double,
    val minimumOrder: Double
)

/** Pure submission rules. The data adapter supplies remote settings and account status. */
object CheckoutSubmissionPolicy {
    fun validate(rules: CheckoutSubmissionRules) {
        validateEligibility(rules)
        validateMinimumOrder(rules.payableTotal, rules.minimumOrder)
    }

    fun validateEligibility(rules: CheckoutSubmissionRules) {
        check(!rules.maintenanceMode) { "দোকানটি সাময়িক রক্ষণাবেক্ষণে আছে" }
        if (!rules.isAuthenticated) {
            check(rules.guestCheckoutEnabled) { "অর্ডার করতে আগে লগইন করুন" }
        }
        check(!rules.isBlocked) { "আপনার অ্যাকাউন্ট ব্লক করা হয়েছে" }
        when (rules.paymentCode) {
            "cod" -> check(rules.cashOnDeliveryEnabled) { "ক্যাশ অন ডেলিভারি বন্ধ আছে" }
            "bkash" -> check(rules.bkashEnabled && rules.bkashNumberConfigured) {
                "বিকাশ পেমেন্ট বর্তমানে চালু নেই"
            }
            "nagad" -> check(rules.nagadEnabled && rules.nagadNumberConfigured) {
                "নগদ পেমেন্ট বর্তমানে চালু নেই"
            }
            else -> error("পেমেন্ট পদ্ধতি সঠিক নয়")
        }
        if (rules.paymentCode != "cod" && rules.transactionIdRequired) {
            check(rules.transactionId.isNotBlank()) { "TrxID দিন" }
        }
    }

    fun validateMinimumOrder(payableTotal: Double, minimumOrder: Double) {
        require(payableTotal.isFinite() && minimumOrder.isFinite()) {
            "অর্ডারের মোট মূল্য সঠিক নয়"
        }
        check(payableTotal >= minimumOrder) {
            "ন্যূনতম অর্ডার ৳${minimumOrder.toLong()}"
        }
    }
}
