package com.mmbazaar.user.ui

import android.app.ActivityManager
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.dispose
import com.mmbazaar.user.R
import com.mmbazaar.user.databinding.ItemProductBinding
import org.json.JSONObject
import java.util.Locale

class ProductAdapter(
    private val products: MutableList<JSONObject>,
    private val isWishlisted: (String) -> Boolean,
    private val onOpen: (JSONObject) -> Unit,
    private val onAdd: (JSONObject) -> Unit,
    private val onWish: (JSONObject) -> Unit,
    private val showBrand: () -> Boolean = { true },
    private val showOldPrice: () -> Boolean = { true },
    private val onBuyNow: ((JSONObject) -> Unit)? = null,
    private val showWishlist: () -> Boolean = { true }
) : RecyclerView.Adapter<ProductAdapter.Holder>() {

    private var imageSizePx = 0

    init { setHasStableIds(true) }

    inner class Holder(val b: ItemProductBinding) : RecyclerView.ViewHolder(b.root)

    override fun getItemId(position: Int): Long = products[position].optString("id").hashCode().toLong()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemProductBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return Holder(binding)
    }

    override fun getItemCount(): Int = products.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val product = products[position]
        val productId = product.optString("id")
        val title = product.optString("title", "পণ্য").ifBlank { "পণ্য" }
        val price = product.optDouble("price", 0.0)
        val oldPrice = product.optDouble("old_price", 0.0)
            .takeIf { it > 0.0 }
            ?: product.optDouble("oldPrice", 0.0)
        val stock = product.optInt("stock", 0).coerceAtLeast(0)
        val variantStock = product.optJSONObject("variant_stock")
        val variantValues = variantStock?.let { variants ->
            variants.keys().asSequence().map { key -> variants.optInt(key, 0).coerceAtLeast(0) }.toList()
        }.orEmpty()
        val variantAvailable = variantValues.any { it > 0 }
        val displayStock = if (variantStock != null && variantValues.isNotEmpty()) {
            variantValues.sum()
        } else {
            stock
        }
        val hasConfiguredVariants = variantStock != null && variantStock.length() > 0
        val stockAvailable = if (hasConfiguredVariants) variantAvailable else stock > 0
        val rating = product.optDouble("avg_rating", product.optDouble("avgRating", 0.0))
        val reviewCount = product.optInt("review_count", product.optInt("reviewCount", 0))
        val flashSale = product.optBoolean(
            "is_flash_sale",
            product.optBoolean("isFlashSale", false)
        )
        val wishlisted = isWishlisted(productId)
        val brandVisible = showBrand()
        val oldPriceVisible = showOldPrice()
        val wishlistVisible = showWishlist()

        holder.b.tvTitle.text = title
        holder.b.tvBrand.text = if (brandVisible) product.optString("brand") else ""
        holder.b.tvBrand.visibility = if (brandVisible && product.optString("brand").isNotBlank()) {
            View.VISIBLE
        } else {
            View.GONE
        }

        holder.b.tvPrice.text = "৳ ${money(price)}"
        val hasDiscount = oldPriceVisible && oldPrice > price
        holder.b.tvOldPrice.visibility = if (hasDiscount) View.VISIBLE else View.GONE
        holder.b.tvOldPrice.text = if (hasDiscount) "৳ ${money(oldPrice)}" else ""
        holder.b.tvOldPrice.paintFlags =
            holder.b.tvOldPrice.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        holder.b.tvDiscount.visibility = if (hasDiscount) View.VISIBLE else View.GONE
        holder.b.tvDiscount.text = if (hasDiscount) {
            "-${(((oldPrice - price) / oldPrice) * 100).toInt()}%"
        } else {
            ""
        }

        val hasRating = rating > 0.0 && reviewCount > 0
        holder.b.tvRating.visibility = if (hasRating) View.VISIBLE else View.GONE
        holder.b.tvRating.text = if (hasRating) {
            "★ ${String.format(Locale.US, "%.1f", rating)} ($reviewCount)"
        } else {
            ""
        }

        holder.b.tvFlash.visibility = if (flashSale) View.VISIBLE else View.GONE
        holder.b.tvLowStock.visibility = if (stockAvailable && displayStock in 1..4) {
            View.VISIBLE
        } else {
            View.GONE
        }
        holder.b.tvLowStock.text = if (displayStock in 1..4) "মাত্র $displayStock টি বাকি" else ""
        holder.b.tvStock.text = if (stockAvailable) "স্টকে আছে" else "স্টক শেষ"
        holder.b.tvStock.setTextColor(
            holder.itemView.context.getColor(
                if (stockAvailable) R.color.success else R.color.danger
            )
        )

        val imageUrl = product.optString("image_url")
            .ifBlank { product.optString("imageUrl") }
            .takeIf { it.isNotBlank() }
        holder.b.ivProduct.contentDescription = "${title} এর ছবি"
        if (imageSizePx == 0) {
            val manager = holder.itemView.context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? ActivityManager
            imageSizePx = if (manager?.isLowRamDevice == true) 200 else 320
        }
        holder.b.ivProduct.load(imageUrl) {
            size(imageSizePx, imageSizePx)
            crossfade(false)
            placeholder(R.drawable.bg_card)
            error(R.drawable.bg_card)
        }

        holder.b.tvWish.text = if (wishlisted) "♥" else "♡"
        holder.b.tvWish.visibility = if (wishlistVisible) View.VISIBLE else View.GONE
        holder.b.tvWish.contentDescription = if (wishlisted) {
            "$title পছন্দের তালিকা থেকে সরান"
        } else {
            "$title পছন্দের তালিকায় যোগ করুন"
        }

        holder.b.btnAdd.isEnabled = stockAvailable
        holder.b.btnBuyNow.isEnabled = stockAvailable
        holder.b.btnAdd.text = if (stockAvailable) "কার্টে যোগ" else "স্টক নেই"
        holder.b.btnAdd.contentDescription = if (stockAvailable) {
            "$title কার্টে যোগ করুন"
        } else {
            "$title বর্তমানে স্টকে নেই"
        }
        holder.b.btnBuyNow.text = "এখনই কিনুন"
        holder.b.btnBuyNow.contentDescription = "$title এখনই কিনুন"

        // Resolve the current adapter position at click time. A holder can move
        // after scrolling or dataset updates, so the bind-time position is unsafe.
        holder.b.root.setOnClickListener {
            val currentPosition = holder.bindingAdapterPosition
            if (currentPosition != RecyclerView.NO_POSITION) {
                onOpen(products[currentPosition])
            }
        }
        holder.b.tvWish.setOnClickListener {
            val currentPosition = holder.bindingAdapterPosition
            if (currentPosition != RecyclerView.NO_POSITION) {
                onWish(products[currentPosition])
                notifyItemChanged(currentPosition)
            }
        }
        holder.b.btnAdd.setOnClickListener {
            val currentPosition = holder.bindingAdapterPosition
            if (currentPosition != RecyclerView.NO_POSITION && holder.b.btnAdd.isEnabled) {
                onAdd(products[currentPosition])
            }
        }
        holder.b.btnBuyNow.setOnClickListener {
            val currentPosition = holder.bindingAdapterPosition
            if (currentPosition != RecyclerView.NO_POSITION && holder.b.btnBuyNow.isEnabled) {
                val currentProduct = products[currentPosition]
                (onBuyNow ?: onAdd).invoke(currentProduct)
            }
        }
    }

    override fun onViewRecycled(holder: Holder) {
        holder.b.ivProduct.dispose()
        holder.b.ivProduct.setImageDrawable(null)
        super.onViewRecycled(holder)
    }

    private fun money(value: Double): String = String.format(Locale.US, "%,.0f", value)

    fun replace(list: List<JSONObject>) {
        products.clear()
        products.addAll(list)
        notifyDataSetChanged()
    }

    fun append(list: List<JSONObject>) {
        if (list.isEmpty()) return
        val start = products.size
        products.addAll(list)
        notifyItemRangeInserted(start, list.size)
    }
}
