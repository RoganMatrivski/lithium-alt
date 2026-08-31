package id.my.rgmtrv.lithium_alt.widget

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import id.my.rgmtrv.lithium_alt.util.Utils
import kotlin.math.abs

class OverScrollView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private var mActionThreshold: Int = Utils.dpToPx(context, 50)
    private var mDelegate: Delegate? = null
    private var mDownX: Int = 0
    private var mDownY: Int = 0
    private var mMovingVertically: Boolean = false
    private val mOverScrollPullAnimation: ValueAnimator = ValueAnimator()
    private var mOverScrolling: Boolean = false
    private var mPullX: Int = 0
    private var mReversed: Boolean = false
    private var mTouchCancelled: Boolean = false
    private var mTouchOffset: Int = 0
    private var mTouchSlop: Int = ViewConfiguration.get(context).scaledTouchSlop
    private var mTouchSlopped: Boolean = false
    private var mTransition: Boolean = false
    private var mVerticalRestricted: Boolean = false

    interface Delegate {
        fun canOverScroll(direction: Int): Boolean
        fun onOverScroll(direction: Int)
    }

    init {
        mOverScrollPullAnimation.duration = 300L
        mOverScrollPullAnimation.addUpdateListener { animator ->
            mPullX = (animator.animatedValue as Integer).toInt()
            invalidate()
        }
    }

    fun setDelegate(delegate: Delegate?) {
        this.mDelegate = delegate
    }

    fun setReversed(reversed: Boolean) {
        this.mReversed = reversed
    }

    fun setVerticalRestricted(verticalRestricted: Boolean) {
        this.mVerticalRestricted = verticalRestricted
    }

    private val child: View?
        get() = getChildAt(0)

    private fun isChildReadyForOverScroll(direction: Int): Boolean {
        var current: View? = child
        if (current !is ViewGroup) {
            return true
        }
        do {
            val viewGroup = current as? ViewGroup ?: return true
            if (viewGroup.canScrollHorizontally(direction)) {
                return false
            }
            current = viewGroup.getChildAt(0)
        } while (current is ViewGroup)
        return true
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (mTransition) {
            return false
        }
        val action = ev.action
        if (action == MotionEvent.ACTION_DOWN) {
            mDownX = ev.x.toInt()
            mDownY = ev.y.toInt()
            mOverScrolling = false
            mTouchSlopped = false
            mTouchCancelled = false
            mMovingVertically = false
        } else if (action == MotionEvent.ACTION_MOVE && handleMoveEvent(ev)) {
            return true
        }
        return false
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (mTransition) {
            return false
        }
        val action = ev.action
        if (action == MotionEvent.ACTION_MOVE) {
            if (handleMoveEvent(ev)) {
                return true
            }
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            if (mOverScrolling) {
                val pull = mPullX
                val threshold = mActionThreshold
                val i4 = when {
                    pull < -threshold -> -1
                    pull > threshold -> 1
                    else -> 0
                }
                if (i4 != 0) {
                    val direction = if (mReversed) (if (i4 > 0) -1 else 1) else i4
                    mOverScrollPullAnimation.addListener(object : AnimatorListenerAdapter() {
                        override fun onAnimationEnd(animation: Animator) {
                            mOverScrollPullAnimation.removeAllListeners()
                            mPullX = 0
                            mTransition = false
                            invalidate()
                            mDelegate?.onOverScroll(direction)
                        }
                    })
                    mTransition = true
                }
                mOverScrollPullAnimation.setIntValues(mPullX, width * i4)
                mOverScrollPullAnimation.start()
                return true
            }
        }
        return false
    }

    fun cancel() {
        if (mTransition) {
            mOverScrollPullAnimation.removeAllListeners()
            mOverScrollPullAnimation.cancel()
            mTransition = false
        }
        mOverScrolling = false
        mPullX = 0
        mTouchCancelled = true
        invalidate()
    }

    fun doOverScroll(direction: Int) {
        if ((direction == 1 || direction == -1) && !mTransition) {
            val dir = if (mReversed) (if (direction > 0) -1 else 1) else direction
            mOverScrollPullAnimation.addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    mOverScrollPullAnimation.removeAllListeners()
                    mPullX = 0
                    mTransition = false
                    invalidate()
                    mDelegate?.onOverScroll(dir)
                }
            })
            mOverScrollPullAnimation.setIntValues(0, width * direction)
            mOverScrollPullAnimation.start()
            mTransition = true
        }
    }

    private fun handleMoveEvent(ev: MotionEvent): Boolean {
        var canLeft: Boolean
        var canRight: Boolean
        var newPull = 0
        if (mTouchCancelled) {
            return false
        }
        val x = ev.x.toInt() - mDownX
        val y = ev.y.toInt() - mDownY
        if (!mTouchSlopped) {
            if (!mMovingVertically && abs(y) > abs(x)) {
                mMovingVertically = true
            }
            val isHorizontal = !mMovingVertically && abs(x) > abs(y) * 2
            if ((mVerticalRestricted && !isHorizontal) || abs(x) <= mTouchSlop) {
                return false
            }
            mTouchOffset = -x
            mTouchSlopped = true
        }
        val offset = x + mTouchOffset
        if (isChildReadyForOverScroll(-1)) {
            val del = mDelegate
            canLeft = del?.canOverScroll(if (mReversed) 1 else -1) == true
        } else {
            canLeft = false
        }
        if (isChildReadyForOverScroll(1)) {
            val del = mDelegate
            canRight = del?.canOverScroll(if (mReversed) -1 else 1) == true
        } else {
            canRight = false
        }
        if ((offset > 0 && canLeft) || (offset < 0 && canRight)) {
            newPull = -offset
            mOverScrolling = true
        }
        if (newPull != mPullX) {
            mPullX = newPull
            invalidate()
        }
        return mOverScrolling
    }

    override fun drawChild(canvas: Canvas, child: View, drawingTime: Long): Boolean {
        canvas.save()
        canvas.translate(-mPullX.toFloat(), 0.0f)
        val result = super.drawChild(canvas, child, drawingTime)
        canvas.restore()
        return result
    }
}
