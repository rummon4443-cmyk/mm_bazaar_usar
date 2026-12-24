package com.mmbazaar.user.support.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.mmbazaar.user.support.SupportMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

class SupportFragment : Fragment() {
    private val vm: SupportViewModel by viewModels {
        (requireActivity() as SupportViewModelFactoryOwner).supportViewModelFactory()
    }

    private lateinit var status: TextView
    private lateinit var messages: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText
    private lateinit var send: ImageButton
    private lateinit var replyPreview: TextView
    private var presenceJob: Job? = null
    private var lastTypingUpdate = 0L
    private var recorder: MediaRecorder? = null
    private var recordingFile: File? = null

    private val attachmentPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) sendPickedFile(uri)
    }
    private val recordPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoiceRecording() else toast("ভয়েস রেকর্ড করতে মাইক্রোফোন অনুমতি প্রয়োজন")
    }

    override fun onCreateView(
        inflater: android.view.LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val root = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        status = TextView(requireContext()).apply {
            text = "সাপোর্ট টিমের অবস্থা লোড হচ্ছে..."
            textSize = 12f
            setPadding(dp(8), dp(4), dp(8), dp(8))
        }
        messages = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(12), dp(10), dp(12))
        }
        scroll = ScrollView(requireContext()).apply {
            isFillViewport = true
            addView(messages)
        }
        replyPreview = TextView(requireContext()).apply {
            visibility = View.GONE
            setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_blue_dark))
            setPadding(dp(8), dp(6), dp(8), dp(6))
            setOnClickListener { vm.clearReply() }
        }
        val composer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(4))
        }
        input = EditText(requireContext()).apply {
            hint = "মেসেজ লিখুন"
            minLines = 1
            maxLines = 4
            textSize = 14f
            gravity = Gravity.TOP
        }
        val attach = ImageButton(requireContext()).apply {
            setImageResource(android.R.drawable.ic_menu_add)
            contentDescription = "ছবি, ভিডিও বা ফাইল যুক্ত করুন"
            setOnClickListener { attachmentPicker.launch("*/*") }
        }
        val mic = ImageButton(requireContext()).apply {
            setImageResource(android.R.drawable.ic_btn_speak_now)
            contentDescription = "ভয়েস মেসেজ রেকর্ড করুন"
            setOnClickListener {
                if (recorder != null) stopVoiceRecording()
                else recordPermission.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
        send = ImageButton(requireContext()).apply {
            setImageResource(android.R.drawable.ic_menu_send)
            contentDescription = "মেসেজ পাঠান"
        }
        composer.addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        composer.addView(mic, LinearLayout.LayoutParams(dp(44), dp(48)))
        composer.addView(attach, LinearLayout.LayoutParams(dp(44), dp(48)))
        composer.addView(send, LinearLayout.LayoutParams(dp(48), dp(48)))
        root.addView(status)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(replyPreview)
        root.addView(composer)
        send.setOnClickListener {
            val text = input.text.toString().trim()
            if (text.isNotBlank()) {
                vm.send(text)
                input.text.clear()
            }
        }
        input.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val now = System.currentTimeMillis()
                if (now - lastTypingUpdate > 1500L) {
                    lastTypingUpdate = now
                    vm.updatePresence(true, typing = !s.isNullOrBlank())
                }
            }
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        (requireActivity() as? SupportActionsOwner)?.onSupportOpened(messages)
        vm.updatePresence(true)
        vm.refresh()
        presenceJob = viewLifecycleOwner.lifecycleScope.launch {
            while (isActive) {
                delay(20_000L)
                vm.updatePresence(true)
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect { state ->
                    status.text = state.status
                    replyPreview.text = if (state.replyPreview.isBlank()) "" else
                        "↪ ${state.replyPreview}  •  বন্ধ করতে ট্যাপ করুন"
                    replyPreview.visibility = if (state.replyPreview.isBlank()) View.GONE else View.VISIBLE
                    send.isEnabled = !state.sending
                    state.error?.let { toast(it) }
                    renderMessages(state.messages)
                }
            }
        }
    }

    private fun renderMessages(items: List<SupportMessage>) {
        messages.removeAllViews()
        if (items.isEmpty()) {
            messages.addView(TextView(requireContext()).apply {
                text = "এখনো কোনো মেসেজ নেই"
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(28), dp(12), dp(28))
            })
            return
        }
        val uid = items.lastOrNull()?.let { message ->
            // Sender ownership is determined by the current session through the activity's auth state.
            (requireActivity() as? SupportActionsOwner)?.let { owner ->
                (owner as? SupportSessionOwner)?.supportUserId()
            }
        }.orEmpty()
        val byId = items.associateBy { it.id }
        items.forEach { message ->
            val mine = message.senderId == uid
            val label = when (message.messageType) {
                "image" -> "📷 ছবি খুলুন"
                "video" -> "🎬 ভিডিও খুলুন"
                "audio", "voice" -> "🎵 অডিও শুনুন"
                "document" -> "📎 ${message.attachmentName.ifBlank { "ডকুমেন্ট" }}"
                else -> message.text
            }
            val reply = byId[message.replyToId]
            val prefix = buildString {
                if (message.isStarred) append("⭐ ")
                if (reply != null) append("↪ ${reply.text.ifBlank { reply.attachmentName }.take(70)}\n")
            }
            val suffix = if (mine) if (message.readAt.isNotBlank()) "  ✓✓" else "  ✓" else ""
            val bubble = TextView(requireContext()).apply {
                text = prefix + label + suffix
                textSize = 14f
                setTextColor(ContextCompat.getColor(requireContext(), android.R.color.primary_text_light))
                setPadding(dp(13), dp(10), dp(13), dp(10))
                maxWidth = (resources.displayMetrics.widthPixels * .72f).toInt()
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = dp(16).toFloat()
                    setColor(ContextCompat.getColor(requireContext(), if (mine) android.R.color.darker_gray else android.R.color.background_light))
                }
                if (message.attachmentPath.isNotBlank()) setOnClickListener { openAttachment(message.attachmentPath) }
                setOnLongClickListener { showMessageActions(message, mine); true }
            }
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = if (mine) Gravity.END else Gravity.START
                setPadding(0, dp(3), 0, dp(3))
                addView(bubble)
            }
            messages.addView(row, LinearLayout.LayoutParams(-1, -2))
        }
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun showMessageActions(message: SupportMessage, mine: Boolean) {
        val options = if (mine && message.deletedAt.isBlank()) {
            arrayOf("উত্তর দিন", "❤️ রিঅ্যাক্ট", "⭐ Star / Unstar", "সম্পাদনা", "মুছে ফেলুন", "ফরওয়ার্ড", "মেসেজ কপি করুন")
        } else {
            arrayOf("উত্তর দিন", "❤️ রিঅ্যাক্ট", "⭐ Star / Unstar", "ফরওয়ার্ড", "মেসেজ কপি করুন")
        }
        AlertDialog.Builder(requireContext()).setItems(options) { _, which ->
            when (options[which]) {
                "উত্তর দিন" -> vm.chooseReply(message)
                "❤️ রিঅ্যাক্ট" -> vm.toggleReaction(message.id)
                "⭐ Star / Unstar" -> vm.toggleStar(message.id)
                "সম্পাদনা" -> {
                    val editor = EditText(requireContext()).apply {
                        setText(message.text)
                        setSelection(text.length)
                    }
                    AlertDialog.Builder(requireContext()).setTitle("মেসেজ সম্পাদনা").setView(editor)
                        .setNegativeButton("বাতিল", null)
                        .setPositiveButton("সংরক্ষণ") { _, _ -> vm.editMessage(message.id, editor.text.toString()) }
                        .show()
                }
                "মুছে ফেলুন" -> AlertDialog.Builder(requireContext())
                    .setMessage("এই মেসেজটি মুছে ফেলবেন?")
                    .setNegativeButton("না", null)
                    .setPositiveButton("মুছুন") { _, _ -> vm.deleteMessage(message.id) }
                    .show()
                "ফরওয়ার্ড" -> vm.forwardMessage(message.id)
                "মেসেজ কপি করুন" -> {
                    val clipboard = requireContext().getSystemService(ClipboardManager::class.java)
                    clipboard.setPrimaryClip(ClipData.newPlainText("chat message", message.text))
                    toast("মেসেজ কপি হয়েছে")
                }
            }
        }.show()
    }

    private fun openAttachment(path: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching {
                val url = vm.attachmentUrl(path)
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }.onFailure { toast("ফাইল খোলা যায়নি") }
        }
    }

    private fun sendPickedFile(uri: Uri) {
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching {
                val resolver = requireContext().contentResolver
                val mime = resolver.getType(uri) ?: "application/octet-stream"
                val name = resolver.query(uri, null, null, null, null)?.use { cursor ->
                    val column = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (column >= 0 && cursor.moveToFirst()) cursor.getString(column) else null
                } ?: "attachment"
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("ফাইল পড়া যায়নি")
                val type = when {
                    mime.startsWith("image/") -> "image"
                    mime.startsWith("video/") -> "video"
                    mime.startsWith("audio/") -> "audio"
                    else -> "document"
                }
                vm.sendAttachment(name, mime, bytes, type)
            }.onFailure { toast(it.message ?: "ফাইল পাঠানো যায়নি") }
        }
    }

    private fun startVoiceRecording() {
        runCatching {
            val file = File(requireContext().cacheDir, "support-voice-${System.currentTimeMillis()}.m4a")
            val instance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(requireContext()) else MediaRecorder()
            instance.setAudioSource(MediaRecorder.AudioSource.MIC)
            instance.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            instance.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            instance.setAudioEncodingBitRate(64_000)
            instance.setAudioSamplingRate(44_100)
            instance.setOutputFile(file.absolutePath)
            instance.prepare()
            instance.start()
            recorder = instance
            recordingFile = file
            toast("ভয়েস রেকর্ড হচ্ছে। মাইক্রোফোন চাপলে পাঠানো হবে")
        }.onFailure { toast("রেকর্ডিং শুরু করা যায়নি: ${it.message}") }
    }

    private fun stopVoiceRecording() {
        val current = recorder ?: return
        val file = recordingFile
        recorder = null
        recordingFile = null
        runCatching { current.stop() }.onFailure { toast("রেকর্ডিং সংরক্ষণ করা যায়নি") }
        current.release()
        if (file == null || !file.exists() || file.length() == 0L) return
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching {
                vm.sendAttachment(file.name, "audio/mp4", file.readBytes(), "voice")
                toast("ভয়েস মেসেজ পাঠানো হয়েছে")
            }.onFailure { toast(it.message ?: "ভয়েস মেসেজ পাঠানো যায়নি") }
            file.delete()
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun toast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
    }

    override fun onDestroyView() {
        presenceJob?.cancel()
        presenceJob = null
        runCatching { recorder?.stop() }
        recorder?.release()
        recorder = null
        recordingFile?.delete()
        recordingFile = null
        vm.updatePresence(false)
        (requireActivity() as? SupportActionsOwner)?.onSupportClosed()
        super.onDestroyView()
    }
}
