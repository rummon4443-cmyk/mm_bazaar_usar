package com.mmbazaar.user.orders.ui

import android.os.Bundle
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
        inflater: android.view.LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        content = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 12, 16, 12)
        }
        return ScrollView(requireContext()).apply { addView(content) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    content.removeAllViews()
                    if (state.isLoading) {
                        content.addView(TextView(requireContext()).apply { text = "অর্ডার লোড হচ্ছে…" })
                    }
                    state.errorMessage?.let { error ->
                        content.addView(TextView(requireContext()).apply { text = error })
                    }

                    val details = state.selectedOrder
                    if (details != null) {
                        content.addView(TextView(requireContext()).apply {
                            text = "অর্ডার #${details.summary.orderNumber}\n" +
                                "স্ট্যাটাস: ${details.summary.status}\n" +
                                "মোট: ৳${String.format(Locale.US, "%,.0f", details.summary.total)}\n" +
                                "ঠিকানা: ${details.deliveryAddress.orEmpty()}\n" +
                                "পেমেন্ট: ${details.paymentMethod.orEmpty()}\n" +
                                "নোট: ${details.customerNote.orEmpty()}"
                            setPadding(8, 12, 8, 12)
                            textSize = 15f
                        })
                        details.trackingEvents.forEach { event ->
                            content.addView(TextView(requireContext()).apply {
                                text = event.status + "  " + event.description.orEmpty() + "  " + event.occurredAt.orEmpty()
                                setPadding(8, 8, 8, 8)
                            })
                        }
                        if (details.summary.status.equals("pending", true)) {
                            content.addView(Button(requireContext()).apply {
                                text = "অর্ডার বাতিল করুন"
                                setOnClickListener {
                                    AlertDialog.Builder(requireContext())
                                        .setMessage("আপনি কি এই অর্ডারটি বাতিল করতে চান?")
                                        .setPositiveButton("হ্যাঁ, বাতিল করুন") { _, _ ->
                                            viewModel.cancel(details.summary.id)
                                        }
                                        .setNegativeButton("ফিরে যান", null)
                                        .show()
                                }
                            })
                        }
                    } else {
                        if (!state.isLoading && state.orders.isEmpty()) {
                            content.addView(TextView(requireContext()).apply {
                                text = "এখনো কোনো অর্ডার নেই"
                                setPadding(8, 24, 8, 24)
                            })
                        }
                        state.orders.forEach { order ->
                            content.addView(TextView(requireContext()).apply {
                                text = "#${order.orderNumber}\n${order.status}  •  ৳" +
                                    String.format(Locale.US, "%,.0f", order.total) + "\n" + order.createdAt
                                setPadding(10, 14, 10, 14)
                                setOnClickListener { viewModel.loadDetails(order.id) }
                            })
                        }
                    }
                }
            }
        }
        viewModel.refresh()
    }
}
