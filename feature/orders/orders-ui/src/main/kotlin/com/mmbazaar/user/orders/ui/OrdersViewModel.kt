package com.mmbazaar.user.orders.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.user.orders.GetOrderDetailsUseCase
import com.mmbazaar.user.orders.GetOrdersUseCase
import com.mmbazaar.user.orders.CancelOrderUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class OrdersViewModel(
    private val getOrders: GetOrdersUseCase,
    private val getOrderDetails: GetOrderDetailsUseCase,
    private val cancelOrder: CancelOrderUseCase
) : ViewModel() {
    private val _state = MutableStateFlow(OrdersUiState())
    val state: StateFlow<OrdersUiState> = _state.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, errorMessage = null)
            runCatching { getOrders() }
                .onSuccess { _state.value = _state.value.copy(isLoading = false, orders = it, selectedOrder = null) }
                .onFailure { _state.value = _state.value.copy(isLoading = false, errorMessage = it.message ?: "অর্ডার লোড করা যায়নি") }
        }
    }

    fun cancel(orderId: String, guestAccessToken: String? = null) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, errorMessage = null)
            runCatching { cancelOrder(orderId, guestAccessToken) }
                .onSuccess { refresh() }
                .onFailure { _state.value = _state.value.copy(isLoading = false, errorMessage = it.message ?: "অর্ডার বাতিল করা যায়নি") }
        }
    }

    fun loadDetails(orderId: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, errorMessage = null)
            runCatching { getOrderDetails(orderId) }
                .onSuccess { details -> _state.value = _state.value.copy(isLoading = false, selectedOrder = details,
                    errorMessage = if (details == null) "অর্ডার পাওয়া যায়নি" else null) }
                .onFailure { _state.value = _state.value.copy(isLoading = false, errorMessage = it.message ?: "অর্ডারের তথ্য লোড করা যায়নি") }
        }
    }
}
