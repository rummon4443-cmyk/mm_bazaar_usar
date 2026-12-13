package com.mmbazaar.user.ui

import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView

/**
 * Hosts one existing view as a single RecyclerView row.
 * Used as the full-width header in virtualized home and catalog grids.
 */
class SingleViewAdapter(
    private val contentView: View
) : RecyclerView.Adapter<SingleViewAdapter.ContentHolder>() {

    class ContentHolder(view: View) : RecyclerView.ViewHolder(view)

    override fun getItemCount(): Int = 1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContentHolder {
        (contentView.parent as? ViewGroup)?.removeView(contentView)
        return ContentHolder(contentView)
    }

    override fun onBindViewHolder(holder: ContentHolder, position: Int) = Unit
}
