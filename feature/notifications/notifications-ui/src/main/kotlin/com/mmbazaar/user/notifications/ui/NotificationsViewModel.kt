package com.mmbazaar.user.notifications.ui
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.user.notifications.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
data class NotificationsUiState(val loading:Boolean=false,val items:List<CustomerNotification> = emptyList(),val error:String?=null)
class NotificationsViewModel(private val getNotifications:GetNotificationsUseCase,private val markRead:MarkNotificationReadUseCase):ViewModel(){
 private val mutable=MutableStateFlow(NotificationsUiState(loading=true));val state=mutable.asStateFlow()
 fun refresh(){viewModelScope.launch{mutable.value=NotificationsUiState(loading=true);runCatching{getNotifications()}.onSuccess{mutable.value=NotificationsUiState(items=it)}.onFailure{mutable.value=NotificationsUiState(error=it.message?: "নোটিফিকেশন লোড হয়নি")}}}
 fun markAsRead(id:String){viewModelScope.launch{runCatching{markRead(id)}.onSuccess{mutable.value=mutable.value.copy(items=mutable.value.items.map{if(it.id==id)it.copy(isRead=true) else it})}.onFailure{mutable.value=mutable.value.copy(error=it.message)}}}
}
