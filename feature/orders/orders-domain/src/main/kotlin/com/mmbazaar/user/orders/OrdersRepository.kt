package com.mmbazaar.user.orders

interface OrdersRepository {
    suspend fun getOrders(): List<OrderSummary>
    suspend fun getGuestOrders(orderId: String, accessToken: String): List<OrderSummary>
    suspend fun getOrder(orderId: String): OrderDetails?
    suspend fun cancelOrder(orderId: String, guestAccessToken: String? = null)
    suspend fun trackByPhoneAndCode(phone: String, orderCode: String): PhoneTrackedOrder?
}
