package com.mmbazaar.user.catalog.ui

import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import com.mmbazaar.user.catalog.CatalogQuery
import com.mmbazaar.user.feature.catalog.ui.databinding.FragmentCatalogBinding
import kotlinx.coroutines.launch

class CatalogFragment : Fragment() {
    private var _binding: FragmentCatalogBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val viewModel: CatalogViewModel by viewModels {
        (requireActivity() as CatalogViewModelFactoryOwner).catalogViewModelFactory()
    }
    private lateinit var productAdapter: CatalogProductAdapter
    private var query = CatalogQuery()
    private var categoryChoices: List<Pair<String, String>> = emptyList()
    private var settingCategorySpinner = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        query = CatalogQuery(categoryId = arguments?.getString(ARG_CATEGORY_ID).orEmpty().ifBlank { "all" })
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCatalogBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val actions = requireActivity() as CatalogActionsOwner
        productAdapter = CatalogProductAdapter(
            onClick = actions::onCatalogProductSelected,
            onQuickAdd = actions::onCatalogQuickAdd,
            onBuyNow = actions::onCatalogBuyNow,
            onWishlist = actions::onCatalogWishlistToggle,
            isWishlisted = actions::isCatalogProductWishlisted,
            showBrand = actions::isCatalogBrandVisible,
            showOldPrice = actions::isCatalogOldPriceVisible,
            showWishlist = actions::isCatalogWishlistVisible
        )
        binding.rvCatalogProducts.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvCatalogProducts.adapter = productAdapter

        binding.etCatalogSearch.setText(query.text)
        binding.etCatalogSearch.doAfterTextChanged { text ->
            query = query.copy(text = text?.toString().orEmpty())
            viewModel.search(query)
        }
        binding.spCatalogCategory.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (settingCategorySpinner) return
                val categoryId = categoryChoices.getOrNull(position)?.first ?: "all"
                if (query.categoryId != categoryId) {
                    query = query.copy(categoryId = categoryId)
                    viewModel.search(query)
                }
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
        }
        binding.btnCatalogFilters.setOnClickListener { showFilters() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    binding.progressCatalog.visibility = if (state.isLoading) View.VISIBLE else View.GONE
                    binding.tvCatalogEmpty.visibility =
                        if (!state.isLoading && state.products.isEmpty()) View.VISIBLE else View.GONE
                    binding.tvCatalogEmpty.text = state.errorMessage ?: "কোনো পণ্য পাওয়া যায়নি"
                    binding.tvCatalogCount.text = "${state.products.size} টি পণ্য পাওয়া গেছে"
                    productAdapter.submitList(state.products)
                    if (categoryChoices.isEmpty() && state.products.isNotEmpty()) {
                        categoryChoices = listOf("all" to "সব পণ্য") + state.products
                            .filter { it.categoryId.isNotBlank() }
                            .distinctBy { it.categoryId }
                            .map { it.categoryId to it.categoryName.ifBlank { "অন্যান্য" } }
                        settingCategorySpinner = true
                        binding.spCatalogCategory.adapter = ArrayAdapter(
                            requireContext(),
                            android.R.layout.simple_spinner_dropdown_item,
                            categoryChoices.map { it.second }
                        )
                        binding.spCatalogCategory.setSelection(
                            categoryChoices.indexOfFirst { it.first == query.categoryId }.coerceAtLeast(0)
                        )
                        settingCategorySpinner = false
                    }
                }
            }
        }
        viewModel.load(query)
    }

    private fun showFilters() {
        val context = requireContext()
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 8, 20, 0)
        }
        val min = EditText(context).apply {
            hint = "সর্বনিম্ন দাম (৳)"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(if (query.minPrice > 0.0) query.minPrice.toInt().toString() else "")
        }
        val max = EditText(context).apply {
            hint = "সর্বোচ্চ দাম (৳)"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(if (query.maxPrice < Double.MAX_VALUE) query.maxPrice.toInt().toString() else "")
        }
        val stock = CheckBox(context).apply {
            text = "শুধু স্টকে থাকা পণ্য"
            isChecked = query.inStockOnly
        }
        val sort = Spinner(context).apply {
            adapter = ArrayAdapter(
                context,
                android.R.layout.simple_spinner_dropdown_item,
                listOf("নতুন আগে", "দাম কম থেকে বেশি", "দাম বেশি থেকে কম")
            )
            setSelection(when (query.sortMode) {
                "price_asc" -> 1
                "price_desc" -> 2
                else -> 0
            })
        }
        panel.addView(min)
        panel.addView(max)
        panel.addView(stock)
        panel.addView(sort)
        AlertDialog.Builder(context)
            .setTitle("ফিল্টার ও সাজান")
            .setView(panel)
            .setPositiveButton("প্রয়োগ করুন") { _, _ ->
                query = query.copy(
                    minPrice = min.text.toString().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                    maxPrice = max.text.toString().toDoubleOrNull()?.takeIf { it > 0.0 } ?: Double.MAX_VALUE,
                    inStockOnly = stock.isChecked,
                    sortMode = when (sort.selectedItemPosition) {
                        1 -> "price_asc"
                        2 -> "price_desc"
                        else -> "newest"
                    }
                )
                viewModel.search(query)
            }
            .setNeutralButton("রিসেট") { _, _ ->
                query = query.copy(minPrice = 0.0, maxPrice = Double.MAX_VALUE, inStockOnly = false, sortMode = "newest")
                viewModel.search(query)
            }
            .setNegativeButton("বন্ধ", null)
            .show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    companion object {
        const val REQUEST_PRODUCT = "catalog.product.selected"
        const val KEY_PRODUCT_ID = "product_id"
        const val ARG_CATEGORY_ID = "catalog_category_id"

        fun newInstance(categoryId: String = "all") = CatalogFragment().apply {
            arguments = Bundle().apply { putString(ARG_CATEGORY_ID, categoryId) }
        }
    }
}
