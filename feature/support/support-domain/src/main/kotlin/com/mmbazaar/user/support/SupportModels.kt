package com.mmbazaar.user.support

data class SupportMessage(
    val id: String,
    val senderId: String,
    val text: String,
    val timestamp: String,
    val messageType: String = "text",
    val attachmentPath: String = "",
    val attachmentName: String = "",
    val attachmentMime: String = "",
    val attachmentSize: Long = 0L,
    val readAt: String = "",
    val replyToId: String = "",
    val editedAt: String = "",
    val deletedAt: String = "",
    val isStarred: Boolean = false
)

interface SupportRepository {
    fun currentUserId(): String?
    suspend fun getMessages(): List<SupportMessage>
    suspend fun getLatestIncomingMessage(): SupportMessage?
    suspend fun hasUnreadMessages(): Boolean
    suspend fun sendMessage(text: String, replyToId: String = "")
    suspend fun sendAttachment(fileName: String, mimeType: String, bytes: ByteArray, messageType: String)
    suspend fun markRead()
    suspend fun setPresence(isOnline: Boolean, typingUntil: String? = null)
    suspend fun getSupportStatus(): String
    suspend fun getAttachmentUrl(path: String): String
    suspend fun toggleReaction(messageId: String)
    suspend fun toggleStar(messageId: String)
    suspend fun editMessage(messageId: String, text: String)
    suspend fun deleteMessage(messageId: String)
    suspend fun forwardMessage(messageId: String)
}

class GetSupportMessagesUseCase(private val repository: SupportRepository) {
    suspend operator fun invoke(): List<SupportMessage> = repository.getMessages()
}

class SendSupportMessageUseCase(private val repository: SupportRepository) {
    suspend operator fun invoke(text: String, replyToId: String = "") {
        require(text.isNotBlank()) { "মেসেজ লিখুন" }
        repository.sendMessage(text.trim(), replyToId)
    }
}

class GetLatestIncomingSupportMessageUseCase(private val repository: SupportRepository) {
    suspend operator fun invoke(): SupportMessage? = repository.getLatestIncomingMessage()
}

class HasUnreadSupportMessagesUseCase(private val repository: SupportRepository) {
    suspend operator fun invoke(): Boolean = repository.hasUnreadMessages()
}
