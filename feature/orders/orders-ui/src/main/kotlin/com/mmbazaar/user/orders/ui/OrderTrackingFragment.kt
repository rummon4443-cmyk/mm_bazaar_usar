package com.mmbazaar.user.orders.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import java.util.Locale

/** Guest order tracking screen owned by the Orders feature. */
class OrderTrackingFragment : Fragment() {
    private val viewModel: OrdersViewModel by viewModels {
        (requireActivity() as OrdersViewModelFactoryOwner).ordersViewModelFactory()
    }
    private lateinit var phoneInput: EditText
    private lateinit var codeInput: EditText
    private lateinit var result: TextView

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val context = requireContext()
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 16, 20, 16)
        }
        content.addView(TextView(context).apply { text = "মোবাইল নম্বর" })
        phoneInput = EditText(context).apply {
            hint = "01XXXXXXXXX"
            inputType = android.text.InputType.TYPE_CLASS_PHONE
        }
        content.addView(phoneInput)
        content.addView(TextView(context).apply {
            text = "অর্ডার আইডি / কোড (কমপক্ষে ১২ অক্ষর)"
            setPadding(0, 12, 0, 0)
        })
        codeInput = EditText(context).apply {
            hint = "অর্ডার আইডি / কোড লিখুন"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
            setSingleLine(true)
        }
        content.addView(codeInput)
        content.addView(Button(context).apply {
            text = "অর্ডার খুঁজুন"
            setOnClickListener {
                viewModel.trackByPhoneAndCode(
                    phoneInput.text.toString(),
                    codeInput.text.toString()
                )
            }
        })
        result = TextView(context).apply { setPadding(0, 18, 0, 0); textSize = 14f }
        content.addView(result)
        return ScrollView(context).also { it.addView(content) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    val order = state.trackedOrder
                    result.text = when {
                        state.isLoading -> "অর্ডার খোঁজা হচ্ছে…"
                        state.errorMessage != null -> state.errorMessage
                        order != null -> buildString {
                            append("#${order.id.take(8)}  •  ${order.status}")
                            append("\\nতারিখ: ${order.createdAt}")
                            append("\\nমোট: ৳${String.format(Locale.US, "%,.0f", order.totalAmount)}")
                            val items = order.items.joinToString(", ") { "${it.title} × ${it.quantity}" }
                            if (items.isNotBlank()) append("\\nআইটেম: $items")
                            order.trackingId?.takeIf { it.isNotBlank() }?.let {
                                append("\\nট্র্যাকিং: ${order.courierService.orEmpty()} - $it")
                            }
                        }
                        else -> ""
                    }
                }
            }
        }
    }
}
