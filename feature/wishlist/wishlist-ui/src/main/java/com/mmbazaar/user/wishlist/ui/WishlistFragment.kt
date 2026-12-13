package com.mmbazaar.user.wishlist.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.mmbazaar.user.feature.wishlist.ui.databinding.FragmentWishlistBinding
import kotlinx.coroutines.launch

class WishlistFragment : Fragment() {
    private var _binding: FragmentWishlistBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val viewModel: WishlistViewModel by viewModels {
        (requireActivity() as WishlistViewModelFactoryOwner).wishlistViewModelFactory()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: android.os.Bundle?): View {
        _binding = FragmentWishlistBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: android.os.Bundle?) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    binding.progressWishlist.visibility = if (state.isLoading) View.VISIBLE else View.GONE
                    binding.tvWishlistEmpty.visibility = if (!state.isLoading && state.productIds.isEmpty()) View.VISIBLE else View.GONE
                    binding.wishlistRows.removeAllViews()
                    state.errorMessage?.let { binding.wishlistRows.addView(android.widget.TextView(requireContext()).apply { text = it }) }
                    val actions = requireActivity() as WishlistActionsOwner
                    state.productIds.forEach { productId ->
                        val info = actions.wishlistProductInfo(productId)
                        val row = android.widget.LinearLayout(requireContext()).apply {
                            orientation = android.widget.LinearLayout.HORIZONTAL
                            gravity = android.view.Gravity.CENTER_VERTICAL
                            setPadding(4, 10, 4, 10)
                        }
                        row.addView(android.widget.TextView(requireContext()).apply {
                            text = (info?.title ?: productId) + (info?.let { "\\n৳ ${it.price}" } ?: "")
                            setPadding(6, 4, 6, 4)
                        }, android.widget.LinearLayout.LayoutParams(0, -2, 1f))
                        row.addView(android.widget.Button(requireContext()).apply {
                            text = "দেখুন"
                            setOnClickListener { actions.onWishlistProductSelected(productId) }
                        })
                        row.addView(android.widget.Button(requireContext()).apply {
                            text = "সরান"
                            setOnClickListener {
                                viewModel.toggle(productId)
                                actions.onWishlistItemRemoved(productId)
                            }
                        })
                        binding.wishlistRows.addView(row)
                    }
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
