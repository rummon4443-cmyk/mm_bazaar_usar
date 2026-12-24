package com.mmbazaar.user.orders

class GetOrderDetailsUseCase(private val repository: OrdersRepository) {
    suspend operator fun invoke(orderId: String): OrderDetails? {
        require(orderId.isNotBlank()) { "অর্ডার ID প্রয়োজন" }
        return repository.getOrder(orderId)
    }
}
