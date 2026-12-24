package com.mmbazaar.user.productdetails.ui

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import coil.load
import com.mmbazaar.user.productdetails.ProductDetails
import kotlinx.coroutines.launch
import java.util.Locale

class ProductDetailsFragment : Fragment() {
    private val viewModel: ProductDetailsViewModel by viewModels {
        (requireActivity() as ProductDetailsViewModelFactoryOwner).productDetailsViewModelFactory()
    }
    private lateinit var progress: ProgressBar
    private lateinit var content: LinearLayout

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val context = requireContext()
        val root = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        progress = ProgressBar(context).apply { visibility = View.GONE }
        root.addView(progress)
        content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 14, 18, 18)
        }
        root.addView(ScrollView(context).apply { isFillViewport = true; addView(content) },
            LinearLayout.LayoutParams(-1, 0, 1f))
        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    progress.visibility = if (state.isLoading) View.VISIBLE else View.GONE
                    if (state.product != null) renderProduct(state.product)
                    else if (state.errorMessage != null) {
                        content.removeAllViews()
                        content.addView(TextView(requireContext()).apply {
                            text = state.errorMessage
                            setPadding(8, 18, 8, 18)
                        })
                    }
                }
            }
        }
        arguments?.getString(ARG_PRODUCT_ID)?.let(viewModel::load)
            ?: run { content.addView(TextView(requireContext()).apply { text = "পণ্য ID পাওয়া যায়নি" }) }
    }


    private fun shareProduct(product: ProductDetails) {
        val text = "${product.title}\nমূল্য: ৳${String.format(Locale.US, "%,.0f", product.price)}\n" +
            "${product.description}\nhttps://mm-bazaar.web.app/?p=${Uri.encode(product.id)}"
        startActivity(Intent.createChooser(
            Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text),
            "পণ্য শেয়ার করুন"
        ))
    }

    private fun renderProduct(product: ProductDetails) {
        val context = requireContext()
        val actions = requireActivity() as? ProductDetailsActionsOwner
        content.removeAllViews()

        val gallery = (listOf(product.imageUrl) + product.gallery).filter(String::isNotBlank).distinct()
        var selectedImage = gallery.firstOrNull().orEmpty()
        val image = ImageView(context).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 230)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "পণ্যের ছবি"
            setBackgroundColor(0xFFF2F2F2.toInt())
            load(selectedImage)
            setOnClickListener { if (selectedImage.isNotBlank()) ProductImageZoomDialog.show(requireContext(), selectedImage, gallery) }
        }
        content.addView(image)
        if (gallery.size > 1) {
            val strip = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            gallery.forEach { url ->
                strip.addView(ImageView(context).apply {
                    layoutParams = LinearLayout.LayoutParams(68, 68).apply { setMargins(4, 8, 4, 8) }
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    contentDescription = "পণ্যের ছবির থাম্বনেইল"
                    load(url)
                    setOnClickListener { selectedImage = url; image.load(url) }
                })
            }
            content.addView(HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                addView(strip)
            })
        }

        content.addView(TextView(context).apply {
            text = product.title
            textSize = 21f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 14, 0, 5)
        })
        if (product.brand.isNotBlank()) content.addView(TextView(context).apply {
            text = product.brand
            textSize = 13f
        })
        content.addView(TextView(context).apply {
            text = "৳ ${String.format(Locale.US, "%,.0f", product.price)}" +
                if (product.oldPrice > product.price) "   (আগের মূল্য ৳${String.format(Locale.US, "%,.0f", product.oldPrice)})" else ""
            textSize = 21f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 8, 0, 4)
        })
        if (product.reviewCount > 0) content.addView(TextView(context).apply {
            text = "★ ${String.format(Locale.US, "%.1f", product.averageRating)}  •  ${product.reviewCount}টি রিভিউ"
            setPadding(0, 4, 0, 8)
        })

        val sizes = product.sizes
        val colors = product.colors
        val sizeSpinner = Spinner(context)
        val colorSpinner = Spinner(context)
        val sizeEnabled = actions?.isProductOptionEnabled("size") != false
        val colorEnabled = actions?.isProductOptionEnabled("color") != false
        if (sizes.isNotEmpty() && sizeEnabled) {
            content.addView(TextView(context).apply { text = "সাইজ নির্বাচন করুন"; setPadding(0, 12, 0, 4) })
            sizeSpinner.adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, sizes)
            content.addView(sizeSpinner)
        }
        if (colors.isNotEmpty() && colorEnabled) {
            content.addView(TextView(context).apply { text = "কালার নির্বাচন করুন"; setPadding(0, 12, 0, 4) })
            colorSpinner.adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, colors)
            content.addView(colorSpinner)
        }
        val stock = TextView(context).apply { setPadding(0, 12, 0, 10); textSize = 13f }
        fun selectedVariant(): Pair<String, String> {
            val size = if (sizes.isNotEmpty() && sizeEnabled) sizeSpinner.selectedItem?.toString().orEmpty() else ""
            val color = if (colors.isNotEmpty() && colorEnabled) colorSpinner.selectedItem?.toString().orEmpty() else ""
            return size to color
        }
        fun refreshStock() {
            val (size, color) = selectedVariant()
            val available = product.availableStock(size, color)
            stock.text = if (available > 0) "এই ভ্যারিয়েন্টে স্টক: $available" else "এই ভ্যারিয়েন্টের স্টক শেষ"
        }
        val listener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) = refreshStock()
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
        }
        sizeSpinner.onItemSelectedListener = listener
        colorSpinner.onItemSelectedListener = listener
        refreshStock()
        content.addView(stock)

        content.addView(TextView(context).apply {
            text = product.description.ifBlank { "বিবরণ নেই" }
            textSize = 14f
            setPadding(0, 10, 0, 14)
        })
        content.addView(Button(context).apply {
            text = "পণ্য শেয়ার করুন"
            setOnClickListener { shareProduct(product) }
        })
        content.addView(Button(context).apply {
            text = "রিভিউ দেখুন (${product.reviewCount})"
            setOnClickListener { actions?.showProductReviews(product) }
        })
        content.addView(Button(context).apply {
            text = "রিভিউ লিখুন"
            setOnClickListener { actions?.writeProductReview(product) }
        })
        content.addView(Button(context).apply {
            text = "কার্টে যোগ করুন"
            isEnabled = product.availableStock() > 0
            setOnClickListener { val (size, color) = selectedVariant(); actions?.addProductToCart(product, size, color) }
        })
        content.addView(Button(context).apply {
            text = "এখনই কিনুন"
            isEnabled = product.availableStock() > 0
            setOnClickListener { val (size, color) = selectedVariant(); actions?.buyProductNow(product, size, color) }
        })
    }

    companion object {
        const val ARG_PRODUCT_ID = "product_id"
        fun newInstance(productId: String) = ProductDetailsFragment().apply {
            arguments = Bundle().apply { putString(ARG_PRODUCT_ID, productId) }
        }
    }
}
