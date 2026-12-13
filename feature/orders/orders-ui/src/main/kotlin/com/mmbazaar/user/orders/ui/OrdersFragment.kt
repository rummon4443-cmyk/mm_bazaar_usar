package com.mmbazaar.user.orders.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import java.util.Locale

class OrdersFragment : Fragment() {
    private val viewModel: OrdersViewModel by viewModels {
        (requireActivity() as OrdersViewModelFactoryOwner).ordersViewModelFactory()
    }
    private lateinit var content: LinearLayout

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        content = LinearLayout(requireContext())
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(16, 12, 16, 12)
        return ScrollView(requireContext()).also { it.addView(content) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    render(state)
                }
            }
        }
        viewModel.refresh()
    }

    private fun render(state: OrdersUiState) {
        content.removeAllViews()
        if (state.isLoading) {
            content.addView(TextView(requireContext()).also { it.text = "অর্ডার লোড হচ্ছে…" })
        }
        state.errorMessage?.let { message ->
            content.addView(TextView(requireContext()).also { it.text = message })
        }
        val details = state.selectedOrder
        if (details != null) {
            val summary = details.summary
            val text = "অর্ডার #${summary.orderNumber}\n" +
                "স্ট্যাটাস: ${summary.status}\n" +
                "মোট: ৳${String.format(Locale.US, "%,.0f", summary.total)}\n" +
                "ঠিকানা: ${details.deliveryAddress.orEmpty()}\n" +
                "পেমেন্ট: ${details.paymentMethod.orEmpty()}\n" +
                "নোট: ${details.customerNote.orEmpty()}"
            content.addView(TextView(requireContext()).also {
                it.text = text
                it.setPadding(8, 12, 8, 12)
                it.textSize = 15f
            })
            details.trackingEvents.forEach { event ->
                content.addView(TextView(requireContext()).also {
                    it.text = "${event.status}  ${event.description.orEmpty()}  ${event.occurredAt.orEmpty()}"
                    it.setPadding(8, 8, 8, 8)
                })
            }
            if (summary.status.equals("pending", true)) {
                content.addView(Button(requireContext()).also { button ->
                    button.text = "অর্ডার বাতিল করুন"
                    button.setOnClickListener {
                        AlertDialog.Builder(requireContext())
                            .setMessage("আপনি কি এই অর্ডারটি বাতিল করতে চান?")
                            .setPositiveButton("হ্যাঁ, বাতিল করুন") { _, _ ->
                                viewModel.cancel(summary.id)
                            }
                            .setNegativeButton("ফিরে যান", null)
                            .show()
                    }
                })
            }
            return
        }
        if (!state.isLoading && state.orders.isEmpty()) {
            content.addView(TextView(requireContext()).also {
                it.text = "এখনো কোনো অর্ডার নেই"
                it.setPadding(8, 24, 8, 24)
            })
        }
        state.orders.forEach { order ->
            content.addView(TextView(requireContext()).also { item ->
                item.text = "#${order.orderNumber}\n${order.status}  •  ৳" +
                    String.format(Locale.US, "%,.0f", order.total) + "\n" + order.createdAt
                item.setPadding(10, 14, 10, 14)
                item.setOnClickListener { viewModel.loadDetails(order.id) }
            })
        }
    }
}
