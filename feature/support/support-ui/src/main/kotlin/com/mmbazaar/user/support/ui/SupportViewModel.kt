package com.mmbazaar.user.support.ui
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.user.support.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
data class SupportUiState(val loading:Boolean=false,val messages:List<SupportMessage> = emptyList(),val sending:Boolean=false,val error:String?=null)
class SupportViewModel(private val getMessages:GetSupportMessagesUseCase,private val sendMessage:SendSupportMessageUseCase):ViewModel(){
 private val mutable=MutableStateFlow(SupportUiState(loading=true));val state=mutable.asStateFlow()
 fun refresh(){viewModelScope.launch{mutable.value=mutable.value.copy(loading=true);runCatching{getMessages()}.onSuccess{mutable.value=SupportUiState(messages=it)}.onFailure{mutable.value=mutable.value.copy(loading=false,error=it.message?: "চ্যাট লোড হয়নি")}}}
 fun send(text:String){viewModelScope.launch{mutable.value=mutable.value.copy(sending=true,error=null);runCatching{sendMessage(text);getMessages()}.onSuccess{mutable.value=SupportUiState(messages=it)}.onFailure{mutable.value=mutable.value.copy(sending=false,error=it.message?: "মেসেজ পাঠানো যায়নি")}}}
}
