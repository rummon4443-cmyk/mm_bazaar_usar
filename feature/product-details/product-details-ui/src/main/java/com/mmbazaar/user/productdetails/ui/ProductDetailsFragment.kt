package com.mmbazaar.user.productdetails.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.mmbazaar.user.feature.productdetails.ui.databinding.FragmentProductDetailsBinding
import kotlinx.coroutines.launch
import java.util.Locale

class ProductDetailsFragment : Fragment() {
    private var _binding: FragmentProductDetailsBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val viewModel: ProductDetailsViewModel by viewModels {
        (requireActivity() as ProductDetailsViewModelFactoryOwner).productDetailsViewModelFactory()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProductDetailsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    binding.progressProductDetails.visibility = if (state.isLoading) View.VISIBLE else View.GONE
                    binding.tvProductDetailsTitle.text = state.product?.title.orEmpty()
                    binding.tvProductDetailsPrice.text = state.product?.let {
                        "৳ ${String.format(Locale.US, "%,.0f", it.price)}"
                    }.orEmpty()
                    binding.tvProductDetailsDescription.text = state.product?.description.orEmpty()
                    binding.tvProductDetailsError.visibility = if (state.errorMessage != null) View.VISIBLE else View.GONE
                    binding.tvProductDetailsError.text = state.errorMessage.orEmpty()
                }
            }
        }
        requireArguments().getString(ARG_PRODUCT_ID)?.let(viewModel::load)
            ?: run { binding.tvProductDetailsError.visibility = View.VISIBLE; binding.tvProductDetailsError.text = "পণ্য ID পাওয়া যায়নি" }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    companion object {
        const val ARG_PRODUCT_ID = "product_id"
        fun newInstance(productId: String) = ProductDetailsFragment().apply {
            arguments = Bundle().apply { putString(ARG_PRODUCT_ID, productId) }
        }
    }
}
