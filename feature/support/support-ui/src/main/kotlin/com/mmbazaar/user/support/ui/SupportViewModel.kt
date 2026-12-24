package com.mmbazaar.user.support.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.user.support.GetSupportMessagesUseCase
import com.mmbazaar.user.support.SendSupportMessageUseCase
import com.mmbazaar.user.support.SupportMessage
import com.mmbazaar.user.support.SupportRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class SupportUiState(
    val loading: Boolean = false,
    val messages: List<SupportMessage> = emptyList(),
    val sending: Boolean = false,
    val error: String? = null,
    val status: String = "সাপোর্ট টিমকে মেসেজ পাঠান",
    val replyToMessageId: String = "",
    val replyPreview: String = "",
    val currentUserId: String = ""
)

class SupportViewModel(
    private val getMessages: GetSupportMessagesUseCase,
    private val sendMessage: SendSupportMessageUseCase,
    private val repository: SupportRepository
) : ViewModel() {
    private val mutable = MutableStateFlow(SupportUiState(loading = true))
    val state = mutable.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            mutable.value = mutable.value.copy(loading = true, error = null)
            runCatching {
                repository.markRead()
                val messages = getMessages()
                val status = repository.getSupportStatus()
                messages to status
            }.onSuccess { (messages, status) ->
                mutable.value = mutable.value.copy(loading = false, messages = messages, status = status, currentUserId = repository.currentUserId().orEmpty())
            }.onFailure {
                mutable.value = mutable.value.copy(
                    loading = false,
                    error = it.message ?: "চ্যাট লোড হয়নি"
                )
            }
        }
    }

    fun send(text: String) {
        viewModelScope.launch {
            mutable.value = mutable.value.copy(sending = true, error = null)
            runCatching {
                sendMessage(text, mutable.value.replyToMessageId)
                mutable.value = mutable.value.copy(replyToMessageId = "", replyPreview = "")
                refreshMessages()
            }.onFailure {
                mutable.value = mutable.value.copy(error = it.message ?: "মেসেজ পাঠানো যায়নি")
            }
            mutable.value = mutable.value.copy(sending = false)
        }
    }

    fun sendAttachment(fileName: String, mimeType: String, bytes: ByteArray, messageType: String) {
        viewModelScope.launch {
            mutable.value = mutable.value.copy(sending = true, error = null)
            runCatching {
                repository.sendAttachment(fileName, mimeType, bytes, messageType)
                refreshMessages()
            }.onFailure {
                mutable.value = mutable.value.copy(error = it.message ?: "ফাইল পাঠানো যায়নি")
            }
            mutable.value = mutable.value.copy(sending = false)
        }
    }

    fun chooseReply(message: SupportMessage) {
        mutable.value = mutable.value.copy(
            replyToMessageId = message.id,
            replyPreview = message.text.ifBlank { message.attachmentName.ifBlank { "সংযুক্ত মেসেজ" } }
        )
    }

    fun clearReply() {
        mutable.value = mutable.value.copy(replyToMessageId = "", replyPreview = "")
    }

    fun toggleReaction(messageId: String) = perform { repository.toggleReaction(messageId) }
    fun toggleStar(messageId: String) = perform { repository.toggleStar(messageId) }
    fun deleteMessage(messageId: String) = perform { repository.deleteMessage(messageId) }
    fun forwardMessage(messageId: String) = perform { repository.forwardMessage(messageId) }

    fun editMessage(messageId: String, text: String) = perform {
        repository.editMessage(messageId, text)
    }

    suspend fun attachmentUrl(path: String): String = repository.getAttachmentUrl(path)

    fun updatePresence(isOnline: Boolean, typing: Boolean = false) {
        viewModelScope.launch {
            runCatching {
                val typingUntil = if (typing) {
                    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                        .apply { timeZone = TimeZone.getTimeZone("UTC") }
                        .format(Date(System.currentTimeMillis() + 5000L))
                } else null
                repository.setPresence(isOnline, typingUntil)
            }
        }
    }

    private fun perform(action: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { action(); refreshMessages() }
                .onFailure { mutable.value = mutable.value.copy(error = it.message ?: "কাজটি সম্পন্ন হয়নি") }
        }
    }

    private suspend fun refreshMessages() {
        val messages = getMessages()
        mutable.value = mutable.value.copy(messages = messages, error = null)
    }
}
