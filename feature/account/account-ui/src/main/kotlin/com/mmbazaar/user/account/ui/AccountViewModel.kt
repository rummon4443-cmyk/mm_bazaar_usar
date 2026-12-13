package com.mmbazaar.user.account.ui
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.user.account.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
data class AccountUiState(val loading:Boolean=false,val profile:CustomerProfile?=null,val addresses:List<SavedAddress> = emptyList(),val error:String?=null)
class AccountViewModel(private val getProfile:GetCustomerProfileUseCase,private val saveProfile:SaveCustomerProfileUseCase,private val getAddresses:GetSavedAddressesUseCase):ViewModel(){
 private val mutable=MutableStateFlow(AccountUiState(loading=true));val state=mutable.asStateFlow()
 fun refresh(){viewModelScope.launch{mutable.value=AccountUiState(loading=true);runCatching{getProfile() to getAddresses()}.onSuccess{mutable.value=AccountUiState(profile=it.first,addresses=it.second)}.onFailure{mutable.value=AccountUiState(error=it.message?: "অ্যাকাউন্ট লোড হয়নি")}}}
 fun save(name:String,phone:String,address:String){viewModelScope.launch{runCatching{saveProfile(name,phone,address)}.onSuccess{mutable.value=mutable.value.copy(profile=it,error=null)}.onFailure{mutable.value=mutable.value.copy(error=it.message?: "প্রোফাইল সংরক্ষণ হয়নি")}}}
}
