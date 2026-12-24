package com.mmbazaar.user.checkout.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AdapterView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.mmbazaar.user.checkout.CheckoutLine
import com.mmbazaar.user.checkout.CheckoutRequest
import com.mmbazaar.user.checkout.DeliveryAddress
import com.mmbazaar.user.checkout.PaymentMethod
import com.mmbazaar.user.feature.checkout.ui.databinding.FragmentCheckoutBinding
import kotlinx.coroutines.launch
import org.json.JSONArray

class CheckoutFragment : Fragment() {
    private var _binding: FragmentCheckoutBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val viewModel: CheckoutViewModel by viewModels {
        (requireActivity() as CheckoutViewModelFactoryOwner).checkoutViewModelFactory()
    }
    private var lines: List<CheckoutLine> = emptyList()
    private var paymentCodes: List<String> = emptyList()
    private var resultDelivered = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lines = decodeLines(requireArguments().getString(ARG_LINES).orEmpty())
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCheckoutBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.etRecipientName.setText(requireArguments().getString(ARG_NAME).orEmpty())
        binding.etPhone.setText(requireArguments().getString(ARG_PHONE).orEmpty())
        binding.etAddress.setText(requireArguments().getString(ARG_ADDRESS).orEmpty())
        binding.spDeliveryZone.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, listOf("ঢাকার ভিতরে", "ঢাকার বাইরে"))
        paymentCodes = (requireActivity() as? CheckoutActionsOwner)?.availablePaymentCodes().orEmpty()
        val paymentLabels = paymentCodes.map { code -> when (code) {
            "bkash" -> "বিকাশ"
            "nagad" -> "নগদ"
            else -> "ক্যাশ অন ডেলিভারি"
        } }
        binding.spPaymentMethod.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, paymentLabels)
        if (paymentCodes.isEmpty()) {
            binding.tvCheckoutError.text = "কোনো পেমেন্ট পদ্ধতি বর্তমানে চালু নেই"
            binding.tvCheckoutError.visibility = View.VISIBLE
            binding.btnSubmitCheckout.isEnabled = false
        }
        binding.spPaymentMethod.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = updatePaymentInfo()
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        binding.btnCopyPaymentNumber.setOnClickListener {
            val number = binding.tvPaymentNumber.text.toString().substringAfter(": ").trim()
            if (number.isNotBlank()) {
                val clipboard = requireContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Payment number", number))
                binding.tvCheckoutError.text = "পেমেন্ট নম্বর কপি হয়েছে"
                binding.tvCheckoutError.visibility = View.VISIBLE
            }
        }
        binding.btnRefreshQuote.setOnClickListener { refreshQuote() }
        binding.btnSubmitCheckout.setOnClickListener { submit() }
        val actions = requireActivity() as? CheckoutActionsOwner
        binding.btnWhatsAppCheckout.visibility = if (actions?.isCheckoutWhatsAppEnabled() == true) View.VISIBLE else View.GONE
        binding.btnWhatsAppCheckout.setOnClickListener {
            val quote = viewModel.state.value.quote
            if (quote == null) {
                refreshQuote()
                binding.tvCheckoutError.text = "WhatsApp অর্ডারের আগে হিসাব আপডেট করুন"
                binding.tvCheckoutError.visibility = View.VISIBLE
                return@setOnClickListener
            }
            actions?.sendCheckoutWhatsApp(
                binding.etRecipientName.text.toString().trim(),
                binding.etPhone.text.toString().filter(Char::isDigit),
                binding.etAddress.text.toString().trim(),
                binding.etCustomerNote.text.toString().trim(),
                paymentCodes.getOrElse(binding.spPaymentMethod.selectedItemPosition) { "cod" },
                binding.etCoupon.text.toString().trim().uppercase(),
                quote.discount,
                if (binding.spDeliveryZone.selectedItemPosition == 0) "in" else "out"
            )
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    binding.btnSubmitCheckout.isEnabled = !state.isLoading && lines.isNotEmpty() && paymentCodes.isNotEmpty()
                    binding.btnRefreshQuote.isEnabled = !state.isLoading
                    binding.btnWhatsAppCheckout.isEnabled = !state.isLoading
                    state.quote?.let { quote ->
                        binding.tvCheckoutQuote.text = "সাবটোটাল: ৳${quote.itemSubtotal.toLong()}\nডেলিভারি: ৳${quote.deliveryFee.toLong()}\nডিসকাউন্ট: -৳${quote.discount.toLong()}\nট্যাক্স: ৳${quote.tax.toLong()}\nসর্বমোট: ৳${quote.payableTotal.toLong()}"
                    }
                    binding.tvCheckoutError.text = state.error.orEmpty()
                    binding.tvCheckoutError.visibility = if (state.error == null) View.GONE else View.VISIBLE
                    state.submission?.takeIf { !resultDelivered }?.let {
                        resultDelivered = true
                        parentFragmentManager.setFragmentResult(RESULT_ORDER, Bundle().apply {
                            putString(KEY_ORDER_ID, it.orderId)
                            putString(KEY_GUEST_TOKEN, it.guestAccessToken)
                        })
                    }
                }
            }
        }
        if (lines.isEmpty()) {
            binding.tvCheckoutError.text = "কার্ট খালি"
            binding.tvCheckoutError.visibility = View.VISIBLE
            binding.btnSubmitCheckout.isEnabled = false
        }
    }

    private fun updatePaymentInfo() {
        val code = paymentCodes.getOrElse(binding.spPaymentMethod.selectedItemPosition) { "cod" }
        val number = (requireActivity() as? CheckoutActionsOwner)?.paymentNumberFor(code).orEmpty()
        val visible = code != "cod" && number.isNotBlank()
        binding.tvPaymentNumber.visibility = if (visible) View.VISIBLE else View.GONE
        binding.btnCopyPaymentNumber.visibility = if (visible) View.VISIBLE else View.GONE
        binding.tvPaymentNumber.text = if (visible) "${if (code == "bkash") "বিকাশ" else "নগদ"} নম্বর: $number" else ""
        binding.etTransactionId.visibility = if (code == "cod") View.GONE else View.VISIBLE
    }

    private fun address() = DeliveryAddress(
        recipientName = binding.etRecipientName.text.toString().trim(),
        phone = binding.etPhone.text.toString().filter(Char::isDigit),
        addressLine = binding.etAddress.text.toString().trim(),
        deliveryZone = if (binding.spDeliveryZone.selectedItemPosition == 0) "in" else "out"
    )

    private fun refreshQuote() {
        viewModel.loadQuote(lines, address(), binding.etCoupon.text.toString().trim())
    }

    private fun submit() {
        val code = paymentCodes.getOrElse(binding.spPaymentMethod.selectedItemPosition) { "cod" }
        val payment = if (code == "cod") PaymentMethod.CASH_ON_DELIVERY else PaymentMethod.ONLINE
        viewModel.submit(
            CheckoutRequest(
                lines = lines,
                address = address(),
                paymentMethod = payment,
                customerNote = binding.etCustomerNote.text.toString().trim().takeIf(String::isNotBlank),
                paymentCode = code,
                transactionId = binding.etTransactionId.text.toString().trim(),
                couponCode = binding.etCoupon.text.toString().trim().uppercase()
            )
        )
    }

    private fun decodeLines(raw: String): List<CheckoutLine> = runCatching {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val row = array.optJSONObject(i) ?: continue
                add(CheckoutLine(
                    productId = row.optString("id"),
                    title = row.optString("title"),
                    quantity = row.optInt("qty", 1),
                    unitPrice = row.optDouble("price"),
                    size = row.optString("size"),
                    color = row.optString("color")
                ))
            }
        }
    }.getOrDefault(emptyList())

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    companion object {
        const val ARG_LINES = "checkout_lines_json"
        const val ARG_NAME = "checkout_recipient_name"
        const val ARG_PHONE = "checkout_recipient_phone"
        const val ARG_ADDRESS = "checkout_recipient_address"
        const val RESULT_ORDER = "checkout_order_result"
        const val KEY_ORDER_ID = "order_id"
        const val KEY_GUEST_TOKEN = "guest_access_token"
    }
}
