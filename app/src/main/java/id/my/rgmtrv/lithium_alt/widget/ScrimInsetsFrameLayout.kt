package id.my.rgmtrv.lithium_alt.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.widget.FrameLayout
import androidx.core.view.ViewCompat
import id.my.rgmtrv.lithium_alt.R

class ScrimInsetsFrameLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private var mInsetForeground: Drawable? = null
    private var mInsets: Rect? = null
    private var mOnInsetsCallback: OnInsetsCallback? = null
    private val mTempRect: Rect = Rect()

    fun interface OnInsetsCallback {
        fun onInsetsChanged(insets: Rect)
    }

    init {
        init(context, attrs, defStyleAttr)
    }

    private fun init(context: Context, attrs: AttributeSet?, defStyleAttr: Int) {
        val a = context.obtainStyledAttributes(attrs, R.styleable.ScrimInsetsView, defStyleAttr, 0)
        mInsetForeground = a.getDrawable(0)
        a.recycle()
        setWillNotDraw(true)
    }

    @Deprecated("Deprecated in Java")
    override fun fitSystemWindows(insets: Rect): Boolean {
        mInsets = Rect(insets)
        setWillNotDraw(mInsetForeground == null)
        ViewCompat.postInvalidateOnAnimation(this)
        mOnInsetsCallback?.onInsetsChanged(mInsets!!)
        return true
    }

    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        val insets = mInsets ?: return
        val foreground = mInsetForeground ?: return
        val w = width
        val h = height
        val saveCount = canvas.save()
        canvas.translate(scrollX.toFloat(), scrollY.toFloat())

        mTempRect.set(0, 0, w, insets.top)
        foreground.bounds = mTempRect
        foreground.draw(canvas)

        mTempRect.set(0, h - insets.bottom, w, h)
        foreground.bounds = mTempRect
        foreground.draw(canvas)

        mTempRect.set(0, insets.top, insets.left, h - insets.bottom)
        foreground.bounds = mTempRect
        foreground.draw(canvas)

        mTempRect.set(w - insets.right, insets.top, w, h - insets.bottom)
        foreground.bounds = mTempRect
        foreground.draw(canvas)

        canvas.restoreToCount(saveCount)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        mInsetForeground?.callback = this
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        mInsetForeground?.callback = null
    }

    fun setOnInsetsCallback(onInsetsCallback: OnInsetsCallback?) {
        this.mOnInsetsCallback = onInsetsCallback
    }
}
