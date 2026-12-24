package com.mmbazaar.user.checkout

/** Pure eligibility rules shared by every checkout entry point. */
enum class CheckoutBlockReason {
    MAINTENANCE,
    EMPTY_CART,
    MINIMUM_ORDER,
    LOGIN_REQUIRED
}

data class CheckoutEligibility(
    val maintenanceMode: Boolean,
    val itemSubtotal: Double,
    val minimumOrder: Double,
    val hasItems: Boolean,
    val guestCheckoutEnabled: Boolean,
    val isAuthenticated: Boolean
)

object CheckoutEligibilityPolicy {
    fun evaluate(input: CheckoutEligibility): CheckoutBlockReason? {
        require(input.itemSubtotal.isFinite() && input.itemSubtotal >= 0.0) {
            "পণ্যের মোট মূল্য সঠিক নয়"
        }
        require(input.minimumOrder.isFinite() && input.minimumOrder >= 0.0) {
            "ন্যূনতম অর্ডারের পরিমাণ সঠিক নয়"
        }
        return when {
            input.maintenanceMode -> CheckoutBlockReason.MAINTENANCE
            !input.hasItems -> CheckoutBlockReason.EMPTY_CART
            input.itemSubtotal < input.minimumOrder -> CheckoutBlockReason.MINIMUM_ORDER
            !input.guestCheckoutEnabled && !input.isAuthenticated -> CheckoutBlockReason.LOGIN_REQUIRED
            else -> null
        }
    }
}
