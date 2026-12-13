package com.mmbazaar.user.orders
class CancelOrderUseCase(private val repository:OrdersRepository) {
 suspend operator fun invoke(orderId:String,guestAccessToken:String?=null) {
  require(orderId.isNotBlank()) { "অর্ডার আইডি পাওয়া যায়নি" }
  repository.cancelOrder(orderId,guestAccessToken)
 }
}
