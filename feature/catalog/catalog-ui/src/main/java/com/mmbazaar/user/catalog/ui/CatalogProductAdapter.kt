package com.mmbazaar.user.catalog.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.mmbazaar.user.catalog.CatalogProduct
import java.util.Locale

class CatalogProductAdapter(
    private val onClick: (String) -> Unit
) : RecyclerView.Adapter<CatalogProductAdapter.Holder>() {
    private val items = mutableListOf<CatalogProduct>()

    class Holder(val title: TextView) : RecyclerView.ViewHolder(title)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(TextView(parent.context).apply {
            textSize = 15f
            setPadding(20, 18, 20, 18)
            isClickable = true
            isFocusable = true
        })

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val product = items[position]
        holder.title.text = "${product.title}\n৳ ${String.format(Locale.US, "%,.0f", product.price)}"
        holder.title.setOnClickListener { onClick(product.id) }
    }

    fun submitList(products: List<CatalogProduct>) {
        items.clear()
        items.addAll(products)
        notifyDataSetChanged()
    }
}
