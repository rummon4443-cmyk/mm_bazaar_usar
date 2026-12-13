package com.mmbazaar.user.orders

interface OrdersRepository {
    suspend fun getOrders(): List<OrderSummary>
    suspend fun getOrder(orderId: String): OrderDetails?
}
