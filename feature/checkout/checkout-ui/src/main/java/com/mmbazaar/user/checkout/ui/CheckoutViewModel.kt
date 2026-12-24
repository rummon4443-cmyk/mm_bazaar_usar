package com.mmbazaar.user.checkout.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.user.checkout.CheckoutRequest
import com.mmbazaar.user.checkout.CheckoutLine
import com.mmbazaar.user.checkout.DeliveryAddress
import com.mmbazaar.user.checkout.GetCheckoutQuoteUseCase
import com.mmbazaar.user.checkout.SubmitCheckoutUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CheckoutViewModel(
    private val getQuote: GetCheckoutQuoteUseCase,
    private val submitCheckout: SubmitCheckoutUseCase
) : ViewModel() {
    private val _state = MutableStateFlow(CheckoutUiState())
    val state: StateFlow<CheckoutUiState> = _state.asStateFlow()

    fun loadQuote(lines: List<CheckoutLine>, address: DeliveryAddress, couponCode: String = "") {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            runCatching { getQuote(lines, address, couponCode) }
                .onSuccess { _state.value = _state.value.copy(isLoading = false, quote = it, error = null) }
                .onFailure { _state.value = _state.value.copy(isLoading = false, error = it.message ?: "চেকআউট হিসাব করা যায়নি") }
        }
    }

    fun submit(request: CheckoutRequest) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null, submission = null)
            runCatching { submitCheckout(request) }
                .onSuccess { _state.value = _state.value.copy(isLoading = false, submission = it, error = null) }
                .onFailure { _state.value = _state.value.copy(isLoading = false, error = it.message ?: "অর্ডার করা যায়নি") }
        }
    }

    fun clearResult() {
        _state.value = _state.value.copy(submission = null, error = null)
    }
}
