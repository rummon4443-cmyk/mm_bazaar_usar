package com.mmbazaar.user.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.mmbazaar.user.R
import com.mmbazaar.user.databinding.ItemCategoryBinding
import org.json.JSONObject

class CategoryAdapter(
    private val rows: MutableList<JSONObject>,
    private val onSelect: (String, String) -> Unit
) : RecyclerView.Adapter<CategoryAdapter.Holder>() {
    inner class Holder(val b: ItemCategoryBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = rows.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val category = rows[position]
        val id = category.optString("id")
        val name = category.optString("name", "সব")
        val iconUrl = category.optString("icon_url")
        holder.b.tvCategory.text = name
        if (iconUrl.isNotBlank()) {
            holder.b.ivCategory.visibility = View.VISIBLE
            holder.b.ivCategory.load(iconUrl) {
                crossfade(true)
                placeholder(R.drawable.bg_card)
                error(R.drawable.bg_card)
            }
        } else {
            holder.b.ivCategory.visibility = View.GONE
            holder.b.ivCategory.setImageDrawable(null)
        }
        holder.b.root.setOnClickListener { onSelect(id, name) }
    }


    fun replace(list: List<JSONObject>) {
        rows.clear()
        rows.add(JSONObject().put("id", "all").put("name", "সব পণ্য"))
        rows.addAll(list)
        notifyDataSetChanged()
    }
}
