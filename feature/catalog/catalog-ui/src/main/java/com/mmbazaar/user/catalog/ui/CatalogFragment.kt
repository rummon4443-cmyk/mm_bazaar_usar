package com.mmbazaar.user.catalog.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.mmbazaar.user.catalog.CatalogQuery
import com.mmbazaar.user.feature.catalog.ui.databinding.FragmentCatalogBinding
import kotlinx.coroutines.launch

class CatalogFragment : Fragment() {
    private var _binding: FragmentCatalogBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val viewModel: CatalogViewModel by viewModels {
        (requireActivity() as CatalogViewModelFactoryOwner).catalogViewModelFactory()
    }
    private val productAdapter = CatalogProductAdapter { productId ->
        parentFragmentManager.setFragmentResult(
            REQUEST_PRODUCT,
            Bundle().apply { putString(KEY_PRODUCT_ID, productId) }
        )
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCatalogBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.rvCatalogProducts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCatalogProducts.adapter = productAdapter
        binding.etCatalogSearch.doAfterTextChanged { text ->
            viewModel.search(CatalogQuery(text = text?.toString().orEmpty()))
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    binding.progressCatalog.visibility = if (state.isLoading) View.VISIBLE else View.GONE
                    binding.tvCatalogEmpty.visibility =
                        if (!state.isLoading && state.products.isEmpty()) View.VISIBLE else View.GONE
                    binding.tvCatalogEmpty.text = state.errorMessage ?: "কোনো পণ্য পাওয়া যায়নি"
                    productAdapter.submitList(state.products)
                }
            }
        }
        viewModel.load()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    companion object {
        const val REQUEST_PRODUCT = "catalog.product.selected"
        const val KEY_PRODUCT_ID = "product_id"
    }
}
