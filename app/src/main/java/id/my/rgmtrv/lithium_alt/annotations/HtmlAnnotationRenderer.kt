package id.my.rgmtrv.lithium_alt.annotations

import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import com.google.gson.Gson
import id.my.rgmtrv.lithium_alt.content.HtmlContentWebView
import id.my.rgmtrv.lithium_alt.util.ThreadUtils

class HtmlAnnotationRenderer(
    private val mController: AnnotationController,
    private val mWebView: HtmlContentWebView
) : AnnotationRenderer() {

    private val mHandler = Handler(Looper.getMainLooper())

    init {
        mWebView.jsBridge.addObject("liNativeAnnotations", JsApi())
    }

    override fun restoreAnnotation(id: Long, type: Int, range: String, color: Int, hasNote: Boolean, upgradeFlag: Int) {
        mWebView.executeJavascript("LithiumAnnotations.restoreAnnotation($id, $type, '$range', $color, $hasNote, $upgradeFlag)")
    }

    override fun deleteAnnotation(id: Long) {
        mWebView.executeJavascript("LithiumAnnotations.deleteAnnotation($id)")
    }

    override fun updateAnnotation(id: Long, type: Int, color: Int, hasNote: Boolean) {
        mWebView.executeJavascript("LithiumAnnotations.updateAnnotation($id, $type, $color, $hasNote)")
    }

    override fun setSelectionColor(color: Int) {
        mWebView.executeJavascript("LithiumAnnotations.setSelectionColor($color)")
    }

    override fun clearSelection() {
        mWebView.executeJavascript("LithiumAnnotations.clearSelection()")
    }

    override fun requestUpdatedBounds(requestId: Int, annotationId: Long) {
        mWebView.executeJavascript("LithiumAnnotations.requestUpdatedBounds($requestId, $annotationId)")
    }

    override fun hideNoteMarkers() {
        mWebView.executeJavascript("LithiumAnnotations.hideNoteMarkers()")
    }

    override fun showNoteMarkers() {
        mWebView.executeJavascript("LithiumAnnotations.showNoteMarkers()")
    }

    inner class JsApi {
        @JavascriptInterface
        fun onSelectionCreated() {
            mHandler.post {
                mController.onSelectionCreated()
            }
        }

        @JavascriptInterface
        fun onSelectionStarted() {
            mHandler.post {
                mController.onSelectionStarted()
            }
        }

        @JavascriptInterface
        fun onSelectionStopped(left: Int, top: Int, right: Int, bottom: Int, text: String?) {
            val rect = Rect(
                mWebView.getViewXScaled(left) + mWebView.left,
                mWebView.getViewYScaled(top) + mWebView.top,
                mWebView.getViewXScaled(right) + mWebView.left,
                mWebView.getViewYScaled(bottom) + mWebView.top
            )
            mHandler.post {
                mController.onSelectionStopped(rect, text)
            }
        }

        @JavascriptInterface
        fun onSelectionDestroyed() {
            mHandler.post {
                mController.onSelectionDestroyed()
            }
        }

        @JavascriptInterface
        fun onAnnotationSelected(id: Long, left: Int, top: Int, right: Int, bottom: Int, text: String?) {
            val rect = Rect(
                mWebView.getViewXScaled(left) + mWebView.left,
                mWebView.getViewYScaled(top) + mWebView.top,
                mWebView.getViewXScaled(right) + mWebView.left,
                mWebView.getViewYScaled(bottom) + mWebView.top
            )
            mHandler.post {
                mController.selectAnnotation(id, rect, text)
            }
        }

        @JavascriptInterface
        fun onBoundsUpdated(requestId: Int, left: Int, top: Int, right: Int, bottom: Int) {
            val rect = Rect(
                mWebView.getViewXScaled(left) + mWebView.left,
                mWebView.getViewYScaled(top) + mWebView.top,
                mWebView.getViewXScaled(right) + mWebView.left,
                mWebView.getViewYScaled(bottom) + mWebView.top
            )
            mHandler.post {
                mController.onBoundsUpdated(requestId, rect)
            }
        }

        @JavascriptInterface
        fun shouldInsertAnnotation(): Boolean {
            return ThreadUtils.runOnMainThread(mHandler) {
                mController.shouldInsertAnnotation()
            } as Boolean
        }

        @JavascriptInterface
        fun insertAnnotation(range: String?, text: String?, color: Int): String {
            return Gson().toJson(mController.finalizeAnnotation(range, text, color))
        }

        @JavascriptInterface
        fun upgradeAnnotation19(id: Long, text: String?) {
            ThreadUtils.runOnMainThread(mHandler) {
                mController.upgradeAnnotation19(id, text)
                null
            }
        }
    }

    companion object {
        private const val JS_NAME = "LithiumAnnotations"
        private const val TAG = "HtmlAnnotationRenderer"
    }
}
