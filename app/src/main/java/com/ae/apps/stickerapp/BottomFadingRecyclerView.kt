package com.ae.apps.stickerapp

import android.content.Context
import android.util.AttributeSet
import androidx.recyclerview.widget.RecyclerView

/** A RecyclerView that fades its bottom edge only */
class BottomFadingRecyclerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = 0,
) : RecyclerView(context, attrs, defStyle) {
    override fun getTopFadingEdgeStrength(): Float = 0f
}
