package com.mmbazaar.user.support

class GetCurrentSupportUserIdUseCase(private val repository: SupportRepository) {
    operator fun invoke(): String? = repository.currentUserId()
}

class MarkSupportMessagesReadUseCase(private val repository: SupportRepository) {
    suspend operator fun invoke() = repository.markRead()
}

class GetSupportStatusUseCase(private val repository: SupportRepository) {
    suspend operator fun invoke(): String = repository.getSupportStatus()
}

class GetSupportAttachmentUrlUseCase(private val repository: SupportRepository) {
    suspend operator fun invoke(path: String): String {
        require(path.isNotBlank()) { "সংযুক্তির পথ পাওয়া যায়নি" }
        return repository.getAttachmentUrl(path)
    }
}

class SendSupportAttachmentUseCase(private val repository: SupportRepository) {
    suspend operator fun invoke(fileName: String, mimeType: String, bytes: ByteArray, messageType: String) {
        require(fileName.isNotBlank()) { "ফাইলের নাম পাওয়া যায়নি" }
        require(bytes.isNotEmpty()) { "খালি ফাইল পাঠানো যাবে না" }
        repository.sendAttachment(fileName, mimeType, bytes, messageType)
    }
}

class ToggleSupportReactionUseCase(private val repository: SupportRepository) {
    suspend operator fun invoke(messageId: String) = repository.toggleReaction(messageId)
}

class ToggleSupportStarUseCase(private val repository: SupportRepository) {
    suspend operator fun invoke(messageId: String) = repository.toggleStar(messageId)
}

class EditSupportMessageUseCase(private val repository: SupportRepository) {
    suspend operator fun invoke(messageId: String, text: String) {
        require(messageId.isNotBlank()) { "মেসেজ পাওয়া যায়নি" }
        require(text.isNotBlank()) { "মেসেজ লিখুন" }
        repository.editMessage(messageId, text.trim())
    }
}

class DeleteSupportMessageUseCase(private val repository: SupportRepository) {
    suspend operator fun invoke(messageId: String) = repository.deleteMessage(messageId)
}

class ForwardSupportMessageUseCase(private val repository: SupportRepository) {
    suspend operator fun invoke(messageId: String) = repository.forwardMessage(messageId)
}

class SetSupportPresenceUseCase(private val repository: SupportRepository) {
    suspend operator fun invoke(isOnline: Boolean, typingUntil: String? = null) =
        repository.setPresence(isOnline, typingUntil)
}
