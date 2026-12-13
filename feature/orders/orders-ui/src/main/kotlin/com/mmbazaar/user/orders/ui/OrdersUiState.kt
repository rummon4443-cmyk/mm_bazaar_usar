package com.mmbazaar.user.orders.ui

import com.mmbazaar.user.orders.OrderDetails
import com.mmbazaar.user.orders.OrderSummary

data class OrdersUiState(
    val isLoading: Boolean = false,
    val orders: List<OrderSummary> = emptyList(),
    val selectedOrder: OrderDetails? = null,
    val errorMessage: String? = null
)
