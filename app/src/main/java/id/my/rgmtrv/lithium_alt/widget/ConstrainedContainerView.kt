package id.my.rgmtrv.lithium_alt.widget

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.FrameLayout
import id.my.rgmtrv.lithium_alt.R
import kotlin.math.min

class ConstrainedContainerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private var mMaxHeight: Int = 0

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.ConstrainedContainerView, 0, 0)
        mMaxHeight = a.getDimensionPixelSize(0, 0)
        a.recycle()
    }

    fun setMaxHeight(maxHeight: Int) {
        this.mMaxHeight = maxHeight
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        var spec = heightMeasureSpec
        val mode = View.MeasureSpec.getMode(spec)
        val size = View.MeasureSpec.getSize(spec)
        val minHeight = if (mode != 0) min(size, mMaxHeight) else mMaxHeight
        if (mMaxHeight > 0) {
            spec = View.MeasureSpec.makeMeasureSpec(minHeight, View.MeasureSpec.AT_MOST)
        }
        super.onMeasure(widthMeasureSpec, spec)
    }
}
