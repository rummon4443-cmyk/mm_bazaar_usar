package com.mmbazaar.user.support

data class SupportMessage(val id:String,val senderId:String,val text:String,val timestamp:String)
interface SupportRepository { suspend fun getMessages():List<SupportMessage>; suspend fun sendMessage(text:String) }
class GetSupportMessagesUseCase(private val repository:SupportRepository){ suspend operator fun invoke()=repository.getMessages() }
class SendSupportMessageUseCase(private val repository:SupportRepository){ suspend operator fun invoke(text:String){ require(text.isNotBlank()); repository.sendMessage(text.trim()) } }
