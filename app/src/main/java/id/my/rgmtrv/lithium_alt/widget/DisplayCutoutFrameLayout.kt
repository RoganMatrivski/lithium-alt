package id.my.rgmtrv.lithium_alt.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.util.AttributeSet
import android.view.DisplayCutout
import android.view.View
import android.view.WindowInsets
import android.widget.FrameLayout
import androidx.core.view.ViewCompat

class DisplayCutoutFrameLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defStyleRes: Int = 0
) : FrameLayout(context, attrs, defStyleAttr, defStyleRes) {

    private var mColor: ColorDrawable? = null
    private var mDisplayCutout: Any? = null
    private var mInsetCutout = false
    private var mPaintCutout = false

    init {
        init()
    }

    private fun init() {
        if (Build.VERSION.SDK_INT >= 28) {
            setOnApplyWindowInsetsListener { view, windowInsets ->
                this.onApplyWindowInsets(view, windowInsets)
            }
        }
    }

    fun setInsetCutout(mode: Int) {
        val inset = mode != MODE_OFF
        mInsetCutout = inset
        mPaintCutout = mode == MODE_INSET_PAINT
        if (!inset) {
            setPadding(0, 0, 0, 0)
        }
        mColor = if (!mPaintCutout) null else ColorDrawable(ViewCompat.MEASURED_STATE_MASK)
        setWillNotDraw(!mPaintCutout)
    }

    fun onApplyWindowInsets(view: View, windowInsets: WindowInsets): WindowInsets {
        if (!mInsetCutout) {
            return windowInsets
        }
        if (Build.VERSION.SDK_INT >= 28) {
            val displayCutout = windowInsets.displayCutout
            mDisplayCutout = displayCutout
            if (displayCutout == null) {
                return windowInsets
            }
            setPadding(
                displayCutout.safeInsetLeft,
                displayCutout.safeInsetTop,
                displayCutout.safeInsetRight,
                displayCutout.safeInsetBottom
            )
        }
        return windowInsets
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val color = mColor
        val cutout = mDisplayCutout
        if (!mPaintCutout || cutout == null || color == null) {
            return
        }
        if (Build.VERSION.SDK_INT >= 28 && cutout is DisplayCutout) {
            val width = width
            val height = height
            color.setBounds(0, 0, width, cutout.safeInsetTop)
            color.draw(canvas)
            color.setBounds(0, cutout.safeInsetTop, cutout.safeInsetLeft, height - cutout.safeInsetBottom)
            color.draw(canvas)
            color.setBounds(0, height - cutout.safeInsetBottom, width, height)
            color.draw(canvas)
            color.setBounds(width - cutout.safeInsetRight, cutout.safeInsetTop, width, height - cutout.safeInsetBottom)
            color.draw(canvas)
        }
    }

    companion object {
        const val MODE_INSET = 1
        const val MODE_INSET_PAINT = 2
        const val MODE_OFF = 0
    }
}
