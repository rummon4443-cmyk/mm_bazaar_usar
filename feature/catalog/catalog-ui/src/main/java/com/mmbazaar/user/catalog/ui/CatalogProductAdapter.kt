package com.mmbazaar.user.catalog.ui

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.mmbazaar.user.catalog.CatalogProduct
import java.util.Locale

class CatalogProductAdapter(
    private val onClick: (CatalogProduct) -> Unit,
    private val onQuickAdd: (CatalogProduct) -> Unit,
    private val onBuyNow: (CatalogProduct) -> Unit,
    private val onWishlist: (CatalogProduct) -> Unit,
    private val isWishlisted: (String) -> Boolean,
    private val showBrand: () -> Boolean,
    private val showOldPrice: () -> Boolean,
    private val showWishlist: () -> Boolean
) : RecyclerView.Adapter<CatalogProductAdapter.Holder>() {
    private val items = mutableListOf<CatalogProduct>()

    class Holder(
        val root: LinearLayout,
        val image: ImageView,
        val title: TextView,
        val brand: TextView,
        val price: TextView,
        val stock: TextView,
        val actions: LinearLayout
    ) : RecyclerView.ViewHolder(root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val context = parent.context
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8, 8, 8, 8)
            background = context.getDrawable(com.mmbazaar.user.feature.catalog.ui.R.drawable.bg_catalog_product)
            layoutParams = ViewGroup.LayoutParams(-1, -2)
        }
        val image = ImageView(context).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 142)
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = "পণ্যের ছবি"
        }
        val title = TextView(context).apply {
            textSize = 14f
            maxLines = 2
            setPadding(2, 8, 2, 2)
        }
        val brand = TextView(context).apply { textSize = 11f }
        val price = TextView(context).apply {
            textSize = 14f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(2, 4, 2, 2)
        }
        val stock = TextView(context).apply { textSize = 11f; setPadding(2, 2, 2, 4) }
        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        root.addView(image)
        root.addView(title)
        root.addView(brand)
        root.addView(price)
        root.addView(stock)
        root.addView(actions)
        return Holder(root, image, title, brand, price, stock, actions)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val product = items[position]
        holder.image.load(product.imageUrl) { crossfade(false) }
        holder.title.text = product.title
        holder.brand.visibility = if (showBrand() && product.brand.isNotBlank()) View.VISIBLE else View.GONE
        holder.brand.text = product.brand
        holder.price.text = if (showOldPrice() && product.oldPrice > product.price) {
            "৳ ${String.format(Locale.US, "%,.0f", product.price)}  •  আগে ৳${String.format(Locale.US, "%,.0f", product.oldPrice)}"
        } else "৳ ${String.format(Locale.US, "%,.0f", product.price)}"
        holder.stock.text = if (product.availableStock > 0) "স্টকে আছে" else "স্টক শেষ"
        holder.actions.removeAllViews()
        fun actionButton(label: String, click: () -> Unit): Button = Button(holder.root.context).apply {
            text = label
            textSize = 10f
            minWidth = 0
            setPadding(4, 2, 4, 2)
            setOnClickListener { click() }
        }
        holder.actions.addView(actionButton("কার্টে", { onQuickAdd(product) }))
        holder.actions.addView(actionButton("কিনুন", { onBuyNow(product) }))
        if (showWishlist()) {
            holder.actions.addView(actionButton(if (isWishlisted(product.id)) "♥" else "♡") { onWishlist(product); notifyItemChanged(position) })
        }
        holder.root.setOnClickListener { onClick(product) }
        holder.image.setOnClickListener { onClick(product) }
    }

    fun submitList(products: List<CatalogProduct>) {
        items.clear()
        items.addAll(products)
        notifyDataSetChanged()
    }
}
