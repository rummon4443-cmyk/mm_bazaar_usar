package com.mmbazaar.user.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import androidx.recyclerview.widget.RecyclerView

/**
 * RecyclerView used inside the home screen's ScrollView.
 *
 * The parent ScrollView owns vertical scrolling, so this view measures its
 * content with an unbounded height instead of stopping after the first row.
 */
class WrapContentRecyclerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : RecyclerView(context, attrs, defStyleAttr) {

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val unboundedHeight = View.MeasureSpec.makeMeasureSpec(
            0,
            View.MeasureSpec.UNSPECIFIED
        )
        super.onMeasure(widthMeasureSpec, unboundedHeight)
    }
}
