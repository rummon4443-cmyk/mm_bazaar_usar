package com.mmbazaar.user.orders

class GetOrdersUseCase(private val repository: OrdersRepository) {
    suspend operator fun invoke(): List<OrderSummary> = repository.getOrders()
}
