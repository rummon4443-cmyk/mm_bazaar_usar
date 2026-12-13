package com.mmbazaar.user.cart.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.mmbazaar.user.feature.cart.ui.databinding.FragmentCartBinding
import kotlinx.coroutines.launch
import java.util.Locale

class CartFragment : Fragment() {
    private var _binding: FragmentCartBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val viewModel: CartViewModel by viewModels {
        (requireActivity() as CartViewModelFactoryOwner).cartViewModelFactory()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: android.os.Bundle?): View {
        _binding = FragmentCartBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: android.os.Bundle?) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    binding.progressCart.visibility = if (state.isLoading) View.VISIBLE else View.GONE
                    binding.tvCartEmpty.visibility = if (!state.isLoading && state.items.isEmpty()) View.VISIBLE else View.GONE
                    binding.cartRows.removeAllViews()
                    state.items.forEach { item ->
                        binding.cartRows.addView(TextView(requireContext()).apply {
                            text = "${item.product.title}  × ${item.quantity}\n৳ ${String.format(Locale.US, "%,.0f", item.lineTotal)}"
                            setPadding(10, 14, 10, 14)
                        })
                    }
                    binding.tvCartSubtotal.text = "মোট: ৳ ${String.format(Locale.US, "%,.0f", state.subtotal)}"
                }
            }
        }
        viewModel.refresh()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
