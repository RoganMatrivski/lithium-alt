package id.my.rgmtrv.lithium_alt.widget

import android.animation.ValueAnimator
import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.ViewConfiguration
import android.widget.FrameLayout
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import com.github.chrisbanes.photoview.PhotoView
import com.google.api.client.http.HttpStatusCodes
import id.my.rgmtrv.lithium_alt.util.Utils
import kotlin.math.abs
import kotlin.math.min

class PhotoViewDragToCloseFrame @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr), ValueAnimator.AnimatorUpdateListener {

    private val mCancelAnimation: ValueAnimator = ValueAnimator.ofFloat(1.0f, 0.0f)
    private var mCancelRatio: Float = 0f
    private var mCancelScale: Float = 0f
    private var mCancelTranslationY: Float = 0f
    private var mDragging: Boolean = false
    private val mFinalDistance: Int = Utils.dpToPx(context, FINAL_DISTANCE_DP)
    private var mLastY: Float = 0f
    private var mListener: Listener? = null
    private var mPhotoView: PhotoView? = null
    private var mPointerId: Int = 0
    private var mStopped: Boolean = false
    private val mTouchSlop: Int = ViewConfiguration.get(context).scaledTouchSlop
    private var mTouchY: Float = 0f
    private var mTranslationY: Float = 0f
    private var mVelocityTracker: VelocityTracker? = null

    interface Listener {
        fun onDragClose()
        fun onDragCloseRatio(ratio: Float)
    }

    init {
        mCancelAnimation.addUpdateListener(this)
        mCancelAnimation.duration = 300L
        mCancelAnimation.interpolator = FastOutSlowInInterpolator()
    }

    fun setOnCloseListener(listener: Listener?) {
        this.mListener = listener
    }

    fun stop() {
        if (mCancelAnimation.isRunning) {
            mCancelAnimation.cancel()
        }
        mVelocityTracker?.recycle()
        mVelocityTracker = null
        mStopped = true
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (mStopped) {
            return false
        }
        if (mPhotoView == null) {
            mPhotoView = getChildAt(0) as? PhotoView
        }
        val pv = mPhotoView
        if (pv != null && pv.scale != 1.0f) {
            mVelocityTracker?.recycle()
            mVelocityTracker = null
            return super.onInterceptTouchEvent(ev)
        }
        if (mVelocityTracker == null) {
            mVelocityTracker = VelocityTracker.obtain()
        }
        mVelocityTracker?.addMovement(ev)
        val action = ev.action
        if (action == MotionEvent.ACTION_DOWN) {
            mTouchY = ev.y
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            mVelocityTracker?.recycle()
            mVelocityTracker = null
        } else if (action != MotionEvent.ACTION_MOVE) {
            // Other actions
        } else if (ev.pointerCount == 1) {
            val y = ev.y
            if (abs(y - mTouchY) > mTouchSlop) {
                mDragging = true
                mPointerId = ev.getPointerId(0)
                mLastY = y
                mTranslationY = 0.0f
                return true
            }
        }
        return super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (mStopped) {
            return false
        }
        if (!mDragging) {
            return super.onTouchEvent(ev)
        }
        val pointerIndex = ev.findPointerIndex(mPointerId)
        if (pointerIndex == -1) {
            finish()
            return false
        }
        if (mVelocityTracker == null) {
            mVelocityTracker = VelocityTracker.obtain()
        }
        mVelocityTracker?.addMovement(ev)
        val action = ev.action
        if (action == MotionEvent.ACTION_MOVE) {
            val y = mTranslationY + (ev.getY(pointerIndex) - mLastY)
            mTranslationY = y
            mPhotoView?.translationY = y
            mLastY = ev.getY(pointerIndex)
            val minRatio = min(abs(mTranslationY) / mFinalDistance, 1.0f)
            val scale = ((-0.100000024f) * minRatio) + 1.0f
            mPhotoView?.scaleX = scale
            mPhotoView?.scaleY = scale
            mListener?.onDragCloseRatio(minRatio)
            return true
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            val tracker = mVelocityTracker
            if (tracker != null) {
                tracker.computeCurrentVelocity(HttpStatusCodes.STATUS_CODE_MULTIPLE_CHOICES)
                if (abs(tracker.getYVelocity(mPointerId)) > mFinalDistance) {
                    mListener?.onDragClose()
                    mDragging = false
                } else {
                    finish()
                }
                tracker.recycle()
                mVelocityTracker = null
            } else {
                finish()
            }
            return true
        }
        return super.onTouchEvent(ev)
    }

    private fun finish() {
        val absDist = abs(mTranslationY)
        if (absDist > mFinalDistance * CLOSE_THRESHOLD) {
            mListener?.onDragClose()
        } else {
            val pv = mPhotoView
            mCancelScale = pv?.scaleX ?: 1.0f
            mCancelTranslationY = mTranslationY
            mCancelRatio = min(absDist / mFinalDistance, 1.0f)
            mCancelAnimation.start()
        }
        mDragging = false
    }

    override fun onAnimationUpdate(animation: ValueAnimator) {
        val fraction = animation.animatedFraction
        val scale = mCancelScale + ((1.0f - mCancelScale) * fraction)
        mPhotoView?.scaleX = scale
        mPhotoView?.scaleY = scale
        val transY = mCancelTranslationY + ((0.0f - mCancelTranslationY) * fraction)
        mPhotoView?.translationY = transY
        val ratio = mCancelRatio + ((0.0f - mCancelRatio) * fraction)
        mListener?.onDragCloseRatio(ratio)
    }

    companion object {
        private const val CLOSE_THRESHOLD = 0.5f
        private const val FINAL_DISTANCE_DP = 100
        private const val FINAL_SCALE_FACTOR = 0.9f
    }
}
