package id.my.rgmtrv.lithium_alt.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.util.AttributeSet
import android.widget.FrameLayout
import id.my.rgmtrv.lithium_alt.R

class SystemBarsFrame @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private var mDoInsetBottom: Boolean = true
    private var mDoInsetTop: Boolean = true
    private var mInsets: Rect? = null
    private val mSystemBarsBackground: ColorDrawable = ColorDrawable()

    init {
        if (attrs != null) {
            val a = context.obtainStyledAttributes(attrs, R.styleable.SystemBarsFrame, 0, 0)
            mSystemBarsBackground.color = a.getColor(2, 0)
            mDoInsetTop = a.getBoolean(1, true)
            mDoInsetBottom = a.getBoolean(0, true)
            a.recycle()
        }
    }

    fun setSystemBarsBackgroundColor(color: Int) {
        this.mSystemBarsBackground.color = color
    }

    @Deprecated("Deprecated in Java")
    override fun fitSystemWindows(insets: Rect): Boolean {
        if (fitsSystemWindows) {
            setPadding(
                insets.left,
                if (mDoInsetTop) insets.top else 0,
                insets.right,
                if (mDoInsetBottom) insets.bottom else 0
            )
            mInsets = insets
        } else {
            setPadding(0, 0, 0, 0)
            mInsets = EMPTY_RECT
        }
        setWillNotDraw(mInsets == EMPTY_RECT)
        return false
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val insets = mInsets ?: return
        val w = width
        val h = height
        if (insets.top > 0 && mDoInsetTop) {
            mSystemBarsBackground.setBounds(0, 0, w, insets.top)
            mSystemBarsBackground.draw(canvas)
        }
        if (insets.left > 0) {
            mSystemBarsBackground.setBounds(0, insets.top, insets.left, h - insets.bottom)
            mSystemBarsBackground.draw(canvas)
        }
        if (insets.bottom > 0 && mDoInsetBottom) {
            mSystemBarsBackground.setBounds(0, h - insets.bottom, w, h)
            mSystemBarsBackground.draw(canvas)
        }
        if (insets.right > 0) {
            mSystemBarsBackground.setBounds(w - insets.right, insets.top, w, h - insets.bottom)
            mSystemBarsBackground.draw(canvas)
        }
    }

    companion object {
        private val EMPTY_RECT = Rect()
    }
}
