package com.mmbazaar.user.support.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.user.support.GetSupportMessagesUseCase
import com.mmbazaar.user.support.SendSupportMessageUseCase
import com.mmbazaar.user.support.SupportMessage
import com.mmbazaar.user.support.*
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
    private val getCurrentUserId: GetCurrentSupportUserIdUseCase,
    private val markRead: MarkSupportMessagesReadUseCase,
    private val getStatus: GetSupportStatusUseCase,
    private val sendAttachmentUseCase: SendSupportAttachmentUseCase,
    private val getAttachmentUrl: GetSupportAttachmentUrlUseCase,
    private val toggleReactionUseCase: ToggleSupportReactionUseCase,
    private val toggleStarUseCase: ToggleSupportStarUseCase,
    private val editMessageUseCase: EditSupportMessageUseCase,
    private val deleteMessageUseCase: DeleteSupportMessageUseCase,
    private val forwardMessageUseCase: ForwardSupportMessageUseCase,
    private val setPresenceUseCase: SetSupportPresenceUseCase
) : ViewModel() {
    private val mutable = MutableStateFlow(SupportUiState(loading = true))
    val state = mutable.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            mutable.value = mutable.value.copy(loading = true, error = null)
            runCatching {
                markRead()
                val messages = getMessages()
                val status = getStatus()
                messages to status
            }.onSuccess { (messages, status) ->
                mutable.value = mutable.value.copy(loading = false, messages = messages, status = status, currentUserId = getCurrentUserId().orEmpty())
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
                sendAttachmentUseCase(fileName, mimeType, bytes, messageType)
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

    fun toggleReaction(messageId: String) = perform { toggleReactionUseCase(messageId) }
    fun toggleStar(messageId: String) = perform { toggleStarUseCase(messageId) }
    fun deleteMessage(messageId: String) = perform { deleteMessageUseCase(messageId) }
    fun forwardMessage(messageId: String) = perform { forwardMessageUseCase(messageId) }

    fun editMessage(messageId: String, text: String) = perform {
        editMessageUseCase(messageId, text)
    }

    suspend fun attachmentUrl(path: String): String = getAttachmentUrl(path)

    fun updatePresence(isOnline: Boolean, typing: Boolean = false) {
        viewModelScope.launch {
            runCatching {
                val typingUntil = if (typing) {
                    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                        .apply { timeZone = TimeZone.getTimeZone("UTC") }
                        .format(Date(System.currentTimeMillis() + 5000L))
                } else null
                setPresenceUseCase(isOnline, typingUntil)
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
