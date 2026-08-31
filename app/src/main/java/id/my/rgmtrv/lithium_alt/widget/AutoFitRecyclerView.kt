package id.my.rgmtrv.lithium_alt.widget

import android.content.Context
import android.util.AttributeSet
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class AutoFitRecyclerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : RecyclerView(context, attrs) {

    private val mPaddingLeft: Int = paddingLeft
    private val mPaddingRight: Int = paddingRight
    private var mSpanWidth: Int = 0

    fun setSpanWidth(spanWidth: Int) {
        this.mSpanWidth = spanWidth
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        super.onMeasure(widthSpec, heightSpec)
        val lm = layoutManager
        if (lm !is GridLayoutManager) {
            setPadding(mPaddingLeft, paddingTop, mPaddingRight, paddingBottom)
            return
        }
        val measuredWidth = (measuredWidth - mPaddingLeft) - mPaddingRight
        if (mSpanWidth <= 0) return
        val count = measuredWidth / mSpanWidth
        if (count > 0) {
            lm.spanCount = count
        }
        val remaining = measuredWidth - (count * mSpanWidth)
        if (remaining > 0) {
            val half = remaining / 2
            setPadding(mPaddingLeft + half, paddingTop, mPaddingRight + half, paddingBottom)
        } else {
            setPadding(mPaddingLeft, paddingTop, mPaddingRight, paddingRight)
        }
    }
}
