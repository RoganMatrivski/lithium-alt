package id.my.rgmtrv.lithium_alt

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.transition.ChangeBounds
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import androidx.core.view.ViewCompat
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import com.github.chrisbanes.photoview.OnViewTapListener
import com.github.chrisbanes.photoview.PhotoView
import id.my.rgmtrv.lithium_alt.widget.PhotoViewDragToCloseFrame
import id.my.rgmtrv.lithium_alt.widget.ScrimInsetsFrameLayout

class PhotoActivity : BaseActivity(), View.OnSystemUiVisibilityChangeListener, OnViewTapListener, PhotoViewDragToCloseFrame.Listener {

    private var mBitmap: Bitmap? = null
    private var mChromeVisible: Boolean = true
    private var mCloseFrame: PhotoViewDragToCloseFrame? = null
    private var mDecorView: View? = null
    private var mImageView: PhotoView? = null
    private var mScrimLayout: ScrimInsetsFrameLayout? = null
    private val mWindowBg = ColorDrawable(ViewCompat.MEASURED_STATE_MASK)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(mWindowBg)
        if (Build.VERSION.SDK_INT >= 19) {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = 1792
        }
        if (Build.VERSION.SDK_INT >= 28) {
            val attributes = window.attributes
            attributes.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            window.attributes = attributes
        }
        if (Build.VERSION.SDK_INT >= 21) {
            window.sharedElementEnterTransition = ChangeBounds().apply {
                duration = 250L
                interpolator = FastOutSlowInInterpolator()
            }
            window.sharedElementsUseOverlay = false
        }
        setToolbarHasElevation(false)
        setContentView(R.layout.activity_photo)
        setUseScreenSettings(true)
        setDisplayUpButton(true)

        val decorView = window.decorView
        mDecorView = decorView
        @Suppress("DEPRECATION")
        decorView.setOnSystemUiVisibilityChangeListener(this)

        @Suppress("DEPRECATION")
        var bitmap = lastCustomNonConfigurationInstance as? Bitmap
        mBitmap = bitmap
        if (bitmap == null) {
            mBitmap = sPhotoCarry
            sPhotoCarry = null
        }

        mScrimLayout = findViewById<ScrimInsetsFrameLayout>(R.id.scrim_layout)?.also { scrim ->
            scrim.setOnInsetsCallback { insets ->
                findViewById<View>(R.id.ui_container)?.setPadding(insets.left, insets.top, insets.right, insets.bottom)
            }
        }

        mCloseFrame = findViewById<PhotoViewDragToCloseFrame>(R.id.close_frame)?.also {
            it.setOnCloseListener(this)
        }

        mImageView = findViewById<PhotoView>(R.id.showcasedImage)?.also { pv ->
            pv.setOnViewTapListener(this)
            pv.setImageDrawable(OpaqueBitmapDrawable(resources, mBitmap))
            ViewCompat.setTransitionName(pv, "showcased_image")
        }

        mChromeVisible = true
    }

    @Suppress("DEPRECATION")
    override fun onRetainCustomNonConfigurationInstance(): Any? {
        return mBitmap
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("chrome_visible", mChromeVisible)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        setChromeVisible(savedInstanceState.getBoolean("chrome_visible"), false)
    }

    override fun finishAfterTransition() {
        super.finishAfterTransition()
        mCloseFrame?.stop()
    }

    private fun setChromeVisible(visible: Boolean, animate: Boolean) {
        if (mChromeVisible == visible) {
            return
        }
        if (Build.VERSION.SDK_INT >= 19) {
            @Suppress("DEPRECATION")
            mDecorView?.systemUiVisibility = if (visible) 1792 else 3846
        }
        if (animate) {
            toolbar?.animate()
                ?.alpha(if (visible) 1.0f else 0.0f)
                ?.setDuration(100L)
                ?.setInterpolator(DecelerateInterpolator())
                ?.setListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationStart(animation: Animator) {
                        if (visible) {
                            setToolbarVisible(true)
                        }
                    }

                    override fun onAnimationEnd(animation: Animator) {
                        setToolbarVisible(visible)
                    }
                })
        } else {
            setToolbarVisible(visible)
        }
        mChromeVisible = visible
    }

    @Suppress("DEPRECATION")
    override fun onSystemUiVisibilityChange(visibility: Int) {
        if ((visibility and View.SYSTEM_UI_FLAG_FULLSCREEN) == 0) {
            setChromeVisible(true, true)
        } else {
            setChromeVisible(false, true)
        }
    }

    override fun onViewTap(view: View?, x: Float, y: Float) {
        setChromeVisible(!mChromeVisible, true)
    }

    override fun onDragCloseRatio(ratio: Float) {
        if (Build.VERSION.SDK_INT >= 21) {
            mWindowBg.alpha = ((-255.0f * ratio) + 255.0f).toInt()
        }
        toolbar?.alpha = 1.0f - ratio
    }

    override fun onDragClose() {
        supportFinishAfterTransition()
    }

    private class OpaqueBitmapDrawable(resources: Resources, bitmap: Bitmap?) : BitmapDrawable(resources, bitmap) {
        private var mBounds: Rect? = null
        private var mDrawBackground: Boolean = bitmap?.hasAlpha() ?: false

        @Suppress("DEPRECATION")
        override fun getOpacity(): Int = android.graphics.PixelFormat.OPAQUE

        override fun onBoundsChange(bounds: Rect) {
            super.onBoundsChange(bounds)
            mBounds = bounds
        }

        override fun draw(canvas: Canvas) {
            val bounds = mBounds
            if (mDrawBackground && bounds != null) {
                canvas.save()
                canvas.clipRect(bounds)
                canvas.drawColor(-1)
                canvas.restore()
            }
            super.draw(canvas)
        }
    }

    companion object {
        @JvmField
        var sPhotoCarry: Bitmap? = null
    }
}
