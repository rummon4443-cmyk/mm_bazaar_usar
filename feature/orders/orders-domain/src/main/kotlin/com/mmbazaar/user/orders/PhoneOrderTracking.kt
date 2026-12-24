package com.mmbazaar.user.orders

data class TrackedOrderItem(val title:String,val quantity:Int)
data class PhoneTrackedOrder(
    val id:String,
    val status:String,
    val createdAt:String,
    val totalAmount:Double,
    val items:List<TrackedOrderItem>,
    val courierService:String?,
    val trackingId:String?
)

class TrackOrderByPhoneAndCodeUseCase(private val repository:OrdersRepository) {
    suspend operator fun invoke(phone:String,orderCode:String):PhoneTrackedOrder? {
        val normalizedPhone=phone.filter(Char::isDigit)
        val normalizedCode=orderCode.filter(Char::isLetterOrDigit).lowercase()
        require(Regex("^01[3-9][0-9]{8}$").matches(normalizedPhone)) { "সঠিক ১১ ডিজিটের নম্বর দিন" }
        require(normalizedCode.length>=12) { "অর্ডার আইডির কমপক্ষে ১২ অক্ষর দিন" }
        return repository.trackByPhoneAndCode(normalizedPhone,normalizedCode)
    }
}
