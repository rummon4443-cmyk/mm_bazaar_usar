package com.mmbazaar.user.notifications

data class CustomerNotification(val id:String,val title:String,val message:String,val createdAt:String,val isRead:Boolean)
interface NotificationsRepository { suspend fun getAll():List<CustomerNotification>; suspend fun markRead(id:String) }
class GetNotificationsUseCase(private val repository:NotificationsRepository){ suspend operator fun invoke()=repository.getAll() }
class MarkNotificationReadUseCase(private val repository:NotificationsRepository){ suspend operator fun invoke(id:String)=repository.markRead(id) }
