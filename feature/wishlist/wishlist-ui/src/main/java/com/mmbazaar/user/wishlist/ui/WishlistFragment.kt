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
                    binding.tvWishlistProducts.text = state.productIds.joinToString(separator = "\n")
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
