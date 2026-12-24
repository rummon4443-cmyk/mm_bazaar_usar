package com.mmbazaar.user.orders
class GetGuestOrdersUseCase(private val repository:OrdersRepository) {
 suspend operator fun invoke(orderId:String,accessToken:String):List<OrderSummary> {
  require(orderId.isNotBlank()) { "অর্ডার আইডি পাওয়া যায়নি" }
  require(accessToken.isNotBlank()) { "অর্ডার অ্যাক্সেস টোকেন পাওয়া যায়নি" }
  return repository.getGuestOrders(orderId,accessToken)
 }
}
