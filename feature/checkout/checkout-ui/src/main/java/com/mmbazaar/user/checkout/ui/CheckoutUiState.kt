package com.mmbazaar.user.checkout.ui

import com.mmbazaar.user.checkout.CheckoutQuote
import com.mmbazaar.user.checkout.CheckoutSubmission

data class CheckoutUiState(
    val isLoading: Boolean = false,
    val quote: CheckoutQuote? = null,
    val submission: CheckoutSubmission? = null,
    val error: String? = null
)
