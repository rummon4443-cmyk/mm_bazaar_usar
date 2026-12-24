package com.mmbazaar.user.orders.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.user.orders.GetOrderDetailsUseCase
import com.mmbazaar.user.orders.GetOrdersUseCase
import com.mmbazaar.user.orders.GetGuestOrdersUseCase
import com.mmbazaar.user.orders.TrackOrderByPhoneAndCodeUseCase
import com.mmbazaar.user.orders.CancelOrderUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class OrdersViewModel(
    private val getOrders: GetOrdersUseCase,
    private val getOrderDetails: GetOrderDetailsUseCase,
    private val cancelOrder: CancelOrderUseCase,
    private val getGuestOrders: GetGuestOrdersUseCase? = null,
    private val trackOrder: TrackOrderByPhoneAndCodeUseCase? = null
) : ViewModel() {
    private val _state = MutableStateFlow(OrdersUiState())
    private var guestTokens: Map<String, String> = emptyMap()
    val state: StateFlow<OrdersUiState> = _state.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, errorMessage = null)
            runCatching { getOrders() }
                .onSuccess { _state.value = _state.value.copy(isLoading = false, orders = it, selectedOrder = null) }
                .onFailure { _state.value = _state.value.copy(isLoading = false, errorMessage = it.message ?: "অর্ডার লোড করা যায়নি") }
        }
    }


    fun refreshGuest(tokensByOrderId: Map<String, String>) {
        guestTokens = tokensByOrderId.filterValues { it.isNotBlank() }
        val guestUseCase = getGuestOrders
        if (guestUseCase == null) {
            _state.value = _state.value.copy(errorMessage = "Guest order service is unavailable")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, errorMessage = null, selectedOrder = null)
            runCatching {
                guestTokens.flatMap { (orderId, token) -> guestUseCase(orderId, token) }
                    .distinctBy { it.id }
            }
                .onSuccess { _state.value = _state.value.copy(isLoading = false, orders = it, selectedOrder = null) }
                .onFailure { _state.value = _state.value.copy(isLoading = false, errorMessage = it.message ?: "অর্ডার লোড করা যায়নি") }
        }
    }

    fun cancel(orderId: String, guestAccessToken: String? = null) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, errorMessage = null)
            runCatching { cancelOrder(orderId, guestAccessToken ?: guestTokens[orderId]) }
                .onSuccess { if (guestTokens.isNotEmpty()) refreshGuest(guestTokens) else refresh() }
                .onFailure { _state.value = _state.value.copy(isLoading = false, errorMessage = it.message ?: "অর্ডার বাতিল করা যায়নি") }
        }
    }


    fun trackByPhoneAndCode(phone: String, orderCode: String) {
        val useCase = trackOrder
        if (useCase == null) {
            _state.value = _state.value.copy(errorMessage = "Order tracking is unavailable")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, errorMessage = null, trackedOrder = null)
            runCatching { useCase(phone, orderCode) }
                .onSuccess { _state.value = _state.value.copy(isLoading = false, trackedOrder = it,
                    errorMessage = if (it == null) "কোনো অর্ডার পাওয়া যায়নি" else null) }
                .onFailure { _state.value = _state.value.copy(isLoading = false, errorMessage = it.message ?: "অর্ডার খুঁজতে সমস্যা হয়েছে") }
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
