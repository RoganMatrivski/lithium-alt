package id.my.rgmtrv.lithium_alt.util

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.os.Build
import android.view.View
import android.view.ViewAnimationUtils

object AnimationUtils {
    @JvmStatic
    fun createCircularReveal(view: View, i: Int, i2: Int, f: Float, f2: Float): Animator {
        if (Build.VERSION.SDK_INT >= 21) {
            return ViewAnimationUtils.createCircularReveal(view, i, i2, f, f2)
        }
        val z = f2 > f
        return ObjectAnimator.ofFloat(view, "alpha", if (z) 0.0f else 1.0f, if (z) 1.0f else 0.0f)
    }

    @JvmStatic
    fun visibleBefore(view: View): Animator.AnimatorListener {
        return object : AnimatorListenerAdapter() {
            override fun onAnimationStart(animator: Animator) {
                view.visibility = View.VISIBLE
            }
        }
    }

    @JvmStatic
    fun goneAfter(view: View): Animator.AnimatorListener {
        return object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animator: Animator) {
                view.visibility = View.GONE
            }
        }
    }

    @JvmStatic
    fun invisibleAfter(view: View): Animator.AnimatorListener {
        return object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animator: Animator) {
                view.visibility = View.INVISIBLE
            }
        }
    }
}
