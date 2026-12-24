package com.mmbazaar.user.account

data class CustomerProfile(val id:String,val name:String,val phone:String,val email:String,val address:String,val loyaltyPoints:Int,val isBlocked:Boolean = false)
data class SavedAddress(val id:String,val label:String,val recipient:String,val phone:String,val address:String,val isDefault:Boolean)
interface AccountRepository {
 suspend fun getProfile():CustomerProfile?
 suspend fun saveProfile(name:String,phone:String,address:String):CustomerProfile
 suspend fun getAddresses():List<SavedAddress>
}
class GetCustomerProfileUseCase(private val repository:AccountRepository){ suspend operator fun invoke()=repository.getProfile() }
class SaveCustomerProfileUseCase(private val repository:AccountRepository){ suspend operator fun invoke(name:String,phone:String,address:String)=repository.saveProfile(name,phone,address) }
class GetSavedAddressesUseCase(private val repository:AccountRepository){ suspend operator fun invoke()=repository.getAddresses() }
