package com.mmbazaar.user.orders

data class OrderItem(val title:String,val quantity:Int)

data class OrderSummary(
    val id: String,
    val orderNumber: String,
    val status: String,
    val total: Double,
    val createdAt: String,
    val itemCount: Int = 0,
    val items: List<OrderItem> = emptyList(),
    val courierService: String? = null,
    val trackingId: String? = null
)

data class OrderDetails(
    val summary: OrderSummary,
    val deliveryAddress: String?,
    val paymentMethod: String?,
    val customerNote: String?,
    val trackingEvents: List<OrderTrackingEvent> = emptyList()
)

data class OrderTrackingEvent(
    val status: String,
    val description: String?,
    val occurredAt: String?
)
