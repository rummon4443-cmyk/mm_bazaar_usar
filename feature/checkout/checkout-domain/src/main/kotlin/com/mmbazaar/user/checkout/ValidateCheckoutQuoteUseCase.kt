package com.mmbazaar.user.checkout

/** Rejects malformed totals returned by the pricing source before they reach the UI. */
class ValidateCheckoutQuoteUseCase {
    operator fun invoke(quote: CheckoutQuote): CheckoutQuote {
        require(quote.itemSubtotal.isFinite() && quote.itemSubtotal >= 0.0) { "পণ্যের মোট মূল্য সঠিক নয়" }
        require(quote.deliveryFee.isFinite() && quote.deliveryFee >= 0.0) { "ডেলিভারি চার্জ সঠিক নয়" }
        require(quote.discount.isFinite() && quote.discount >= 0.0) { "ডিসকাউন্ট সঠিক নয়" }
        require(quote.tax.isFinite() && quote.tax >= 0.0) { "ট্যাক্স সঠিক নয়" }
        require(quote.discount <= quote.itemSubtotal + quote.deliveryFee + quote.tax) {
            "ডিসকাউন্ট মোট মূল্যের বেশি হতে পারবে না"
        }
        return quote
    }
}
