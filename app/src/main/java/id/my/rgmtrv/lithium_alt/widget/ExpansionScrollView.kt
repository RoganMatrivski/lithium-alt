package id.my.rgmtrv.lithium_alt.widget

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.ScrollView
import kotlin.math.min

class ExpansionScrollView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defStyleRes: Int = 0
) : ScrollView(context, attrs, defStyleAttr, defStyleRes) {

    private var mButton: View? = null
    private var mContainer: View? = null

    fun setExpandButtonAndContainer(button: View?, container: View?) {
        this.mButton = button
        this.mContainer = container
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val button = mButton ?: return
        val container = mContainer ?: return
        var measuredHeight = measuredHeight
        if (container.visibility == View.VISIBLE) {
            val childAt = getChildAt(0)
            if (button.measuredHeight == 0) {
                button.measure(childAt.measuredWidth, 0)
            }
            measuredHeight = min(
                measuredHeight,
                (childAt.measuredHeight - container.measuredHeight) + button.measuredHeight
            )
        }
        setMeasuredDimension(measuredWidth, measuredHeight)
    }
}
