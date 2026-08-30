package id.my.rgmtrv.lithium_alt.annotations;

import android.graphics.Rect;
import android.os.Handler;
import android.webkit.JavascriptInterface;
import id.my.rgmtrv.lithium_alt.content.HtmlContentWebView;
import id.my.rgmtrv.lithium_alt.util.ThreadUtils;
import com.google.gson.Gson;
import java.util.concurrent.Callable;

public class HtmlAnnotationRenderer extends AnnotationRenderer {
    private static final String JS_NAME = "LithiumAnnotations";
    private static final String TAG = "HtmlAnnotationRenderer";
    private AnnotationController mController;
    private Handler mHandler;
    private HtmlContentWebView mWebView;

    public HtmlAnnotationRenderer(AnnotationController annotationController, HtmlContentWebView htmlContentWebView) {
        this.mController = annotationController;
        this.mWebView = htmlContentWebView;
        htmlContentWebView.getJsBridge().addObject("liNativeAnnotations", new JsApi());
        this.mHandler = new Handler();
    }

    @Override // id.my.rgmtrv.lithium_alt.annotations.AnnotationRenderer
    public void restoreAnnotation(long j, int i, String str, int i2, boolean z, int i3) {
        this.mWebView.executeJavascript("LithiumAnnotations.restoreAnnotation(" + j + ", " + i + ", '" + str + "', " + i2 + ", " + z + ", " + i3 + ")");
    }

    @Override // id.my.rgmtrv.lithium_alt.annotations.AnnotationRenderer
    public void deleteAnnotation(long j) {
        this.mWebView.executeJavascript("LithiumAnnotations.deleteAnnotation(" + j + ")");
    }

    @Override // id.my.rgmtrv.lithium_alt.annotations.AnnotationRenderer
    public void updateAnnotation(long j, int i, int i2, boolean z) {
        this.mWebView.executeJavascript("LithiumAnnotations.updateAnnotation(" + j + ", " + i + ", " + i2 + ", " + z + ")");
    }

    @Override // id.my.rgmtrv.lithium_alt.annotations.AnnotationRenderer
    public void setSelectionColor(int i) {
        this.mWebView.executeJavascript("LithiumAnnotations.setSelectionColor(" + i + ")");
    }

    @Override // id.my.rgmtrv.lithium_alt.annotations.AnnotationRenderer
    public void clearSelection() {
        this.mWebView.executeJavascript("LithiumAnnotations.clearSelection()");
    }

    @Override // id.my.rgmtrv.lithium_alt.annotations.AnnotationRenderer
    public void requestUpdatedBounds(int i, long j) {
        this.mWebView.executeJavascript("LithiumAnnotations.requestUpdatedBounds(" + i + ", " + j + ")");
    }

    @Override // id.my.rgmtrv.lithium_alt.annotations.AnnotationRenderer
    public void hideNoteMarkers() {
        this.mWebView.executeJavascript("LithiumAnnotations.hideNoteMarkers()");
    }

    @Override // id.my.rgmtrv.lithium_alt.annotations.AnnotationRenderer
    public void showNoteMarkers() {
        this.mWebView.executeJavascript("LithiumAnnotations.showNoteMarkers()");
    }

    
    class JsApi {
        private JsApi() {
        }

        public  void lambda$onSelectionCreated$0$HtmlAnnotationRenderer$JsApi() {
            HtmlAnnotationRenderer.this.mController.onSelectionCreated();
        }

        @JavascriptInterface
        public void onSelectionCreated() {
            HtmlAnnotationRenderer.this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$onSelectionCreated$0$HtmlAnnotationRenderer$JsApi();
                }
            });
        }

        public  void lambda$onSelectionStarted$1$HtmlAnnotationRenderer$JsApi() {
            HtmlAnnotationRenderer.this.mController.onSelectionStarted();
        }

        @JavascriptInterface
        public void onSelectionStarted() {
            HtmlAnnotationRenderer.this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$onSelectionStarted$1$HtmlAnnotationRenderer$JsApi();
                }
            });
        }

        @JavascriptInterface
        public void onSelectionStopped(int i, int i2, int i3, int i4, final String str) {
            final Rect rect = new Rect(HtmlAnnotationRenderer.this.mWebView.getViewXScaled(i) + HtmlAnnotationRenderer.this.mWebView.getLeft(), HtmlAnnotationRenderer.this.mWebView.getViewYScaled(i2) + HtmlAnnotationRenderer.this.mWebView.getTop(), HtmlAnnotationRenderer.this.mWebView.getViewXScaled(i3) + HtmlAnnotationRenderer.this.mWebView.getLeft(), HtmlAnnotationRenderer.this.mWebView.getViewYScaled(i4) + HtmlAnnotationRenderer.this.mWebView.getTop());
            HtmlAnnotationRenderer.this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$onSelectionStopped$2$HtmlAnnotationRenderer$JsApi(rect, str);
                }
            });
        }

        public  void lambda$onSelectionStopped$2$HtmlAnnotationRenderer$JsApi(Rect rect, String str) {
            HtmlAnnotationRenderer.this.mController.onSelectionStopped(rect, str);
        }

        public  void lambda$onSelectionDestroyed$3$HtmlAnnotationRenderer$JsApi() {
            HtmlAnnotationRenderer.this.mController.onSelectionDestroyed();
        }

        @JavascriptInterface
        public void onSelectionDestroyed() {
            HtmlAnnotationRenderer.this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$onSelectionDestroyed$3$HtmlAnnotationRenderer$JsApi();
                }
            });
        }

        @JavascriptInterface
        public void onAnnotationSelected(final long j, int i, int i2, int i3, int i4, final String str) {
            final Rect rect = new Rect(HtmlAnnotationRenderer.this.mWebView.getViewXScaled(i) + HtmlAnnotationRenderer.this.mWebView.getLeft(), HtmlAnnotationRenderer.this.mWebView.getViewYScaled(i2) + HtmlAnnotationRenderer.this.mWebView.getTop(), HtmlAnnotationRenderer.this.mWebView.getViewXScaled(i3) + HtmlAnnotationRenderer.this.mWebView.getLeft(), HtmlAnnotationRenderer.this.mWebView.getViewYScaled(i4) + HtmlAnnotationRenderer.this.mWebView.getTop());
            HtmlAnnotationRenderer.this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$onAnnotationSelected$4$HtmlAnnotationRenderer$JsApi(j, rect, str);
                }
            });
        }

        public  void lambda$onAnnotationSelected$4$HtmlAnnotationRenderer$JsApi(long j, Rect rect, String str) {
            HtmlAnnotationRenderer.this.mController.selectAnnotation(j, rect, str);
        }

        @JavascriptInterface
        public void onBoundsUpdated(final int i, int i2, int i3, int i4, int i5) {
            final Rect rect = new Rect(HtmlAnnotationRenderer.this.mWebView.getViewXScaled(i2) + HtmlAnnotationRenderer.this.mWebView.getLeft(), HtmlAnnotationRenderer.this.mWebView.getViewYScaled(i3) + HtmlAnnotationRenderer.this.mWebView.getTop(), HtmlAnnotationRenderer.this.mWebView.getViewXScaled(i4) + HtmlAnnotationRenderer.this.mWebView.getLeft(), HtmlAnnotationRenderer.this.mWebView.getViewYScaled(i5) + HtmlAnnotationRenderer.this.mWebView.getTop());
            HtmlAnnotationRenderer.this.mHandler.post(() -> HtmlAnnotationRenderer.this.mController.onBoundsUpdated(i, rect));
        }

        @JavascriptInterface
        public boolean shouldInsertAnnotation() {
            return ((Boolean) ThreadUtils.runOnMainThread(HtmlAnnotationRenderer.this.mHandler, () -> Boolean.valueOf(HtmlAnnotationRenderer.this.mController.shouldInsertAnnotation()))).booleanValue();
        }

        @JavascriptInterface
        public String insertAnnotation(String str, String str2, int i) {
            return new Gson().toJson(HtmlAnnotationRenderer.this.mController.finalizeAnnotation(str, str2, i));
        }

        @JavascriptInterface
        public void upgradeAnnotation19(final long j, final String str) {
            ThreadUtils.runOnMainThread(HtmlAnnotationRenderer.this.mHandler, () -> {
                HtmlAnnotationRenderer.this.mController.upgradeAnnotation19(j, str);
                return null;
            });
        }
    }
}
