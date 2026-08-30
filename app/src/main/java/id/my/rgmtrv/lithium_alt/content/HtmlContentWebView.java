package id.my.rgmtrv.lithium_alt.content;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.util.Log;
import android.view.ActionMode;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.webkit.ConsoleMessage;
import android.webkit.JavascriptInterface;
import android.webkit.JsPromptResult;
import android.webkit.MimeTypeMap;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import id.my.rgmtrv.lithium_alt.SettingsHtmlActivity;
import id.my.rgmtrv.lithium_alt.annotations.SelectionActionModeCallbackDummy;
import id.my.rgmtrv.lithium_alt.annotations.SelectionActionModeDummy;
import id.my.rgmtrv.lithium_alt.book.EPubBook;
import id.my.rgmtrv.lithium_alt.book.Rendition;
import id.my.rgmtrv.lithium_alt.book.TocEntry;
import id.my.rgmtrv.lithium_alt.fonts.Font;
import id.my.rgmtrv.lithium_alt.themes.Theme;
import id.my.rgmtrv.lithium_alt.util.ThreadUtils;
import id.my.rgmtrv.lithium_alt.util.Utils;
import com.google.api.client.http.HttpStatusCodes;
import com.google.gson.Gson;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class HtmlContentWebView extends WebView {
    private static final Gson GSON = new Gson();
    private static final String TAG = "HtmlContentWebView";
    private List<AnchorPositionItem> mAnchorPositions;
    private EPubBook mBook;
    private boolean mBookReady;
    private ContentView.ContentClient mContentClient;
    private float mContentScaleX;
    private float mContentScaleY;
    private Context mContext;
    private TocEntry mCurrentTocEntry;
    private int mCurrentTocEntryPosition;
    private float mDensityFixedHeight;
    private float mDensityFixedWidth;
    private boolean mDestroyed;
    private boolean mDisplaySettingsInjected;
    private int mFixedViewportHeight;
    private int mFixedViewportWidth;
    private Font mFont;
    private Handler mHandler;
    private JavaScriptBridge mJsBridge;
    private int mLastTouchX;
    private int mLastTouchY;
    private float mLineSpacing;
    private int mMargin;
    private int mNextTocEntryPosition;
    private Runnable mOnLoadDoneRunnable;
    private int mPage;
    private int mPageCount;
    private int mPageSnapThreshold;
    private boolean mPagedHorizontally;
    private Map<Integer, Integer> mPaperPagePositionMap;
    private String mPendingAnchor;
    private long mPendingAnnotation;
    private float mPendingReadingProgress;
    private int mPendingSearchResultEnd;
    private int mPendingSearchResultStart;
    private BookView.PictureRestoreCallback mPictureRestoreCallback;
    private Rendition mRendition;
    private ObjectAnimator mScrollXAnimator;
    private ObjectAnimator mScrollYAnimator;
    private int mTextAlign;
    private int mTextSize;
    private Theme mTheme;
    private float mTouchSlop;
    private String mUrl;

    public HtmlContentWebView(Context context, ContentView.ContentClient contentClient, EPubBook ePubBook) {
        super(context);
        this.mLineSpacing = 1.3f;
        this.mAnchorPositions = new ArrayList();
        this.mPaperPagePositionMap = new HashMap();
        this.mOnLoadDoneRunnable = new Runnable() { 
            @Override // java.lang.Runnable
            public void run() {
                HtmlContentWebView.this.mBookReady = true;
                if (HtmlContentWebView.this.mPendingReadingProgress != -1.0f) {
                    HtmlContentWebView htmlContentWebView = HtmlContentWebView.this;
                    htmlContentWebView.setReadingProgress(htmlContentWebView.mPendingReadingProgress, false);
                } else {
                    HtmlContentWebView htmlContentWebView2 = HtmlContentWebView.this;
                    htmlContentWebView2.setPage(htmlContentWebView2.mPage, false);
                }
                if (HtmlContentWebView.this.mPendingAnchor != null) {
                    HtmlContentWebView.this.executeJavascript("LithiumJs.jumpToAnchor('" + HtmlContentWebView.this.mPendingAnchor + "')");
                }
                if (HtmlContentWebView.this.mPendingAnnotation != 0) {
                    HtmlContentWebView.this.executeJavascript("LithiumJs.jumpToAnnotation(" + HtmlContentWebView.this.mPendingAnnotation + ")");
                }
                if (HtmlContentWebView.this.mPendingSearchResultStart != -1) {
                    HtmlContentWebView.this.executeJavascript("LithiumJs.jumpToSearchResult(" + HtmlContentWebView.this.mPendingSearchResultStart + "," + HtmlContentWebView.this.mPendingSearchResultEnd + ")");
                }
                HtmlContentWebView.this.updateCurrentTocEntryMaybe();
                HtmlContentWebView.this.mContentClient.onLoadDone();
                Log.d(HtmlContentWebView.TAG, "Finished loading");
            }
        };
        this.mContext = context;
        this.mHandler = new Handler();
        this.mContentClient = contentClient;
        this.mBook = ePubBook;
        setWebViewClient(new Client());
        setWebChromeClient(new WebChromeClient() { 
            @Override // android.webkit.WebChromeClient
            public boolean onConsoleMessage(ConsoleMessage consoleMessage) {
                String str = "[CONSOLE] " + consoleMessage.message() + " (source: " + consoleMessage.sourceId() + ":" + consoleMessage.lineNumber() + ")";
                int i = AnonymousClass4.$SwitchMap$android$webkit$ConsoleMessage$MessageLevel[consoleMessage.messageLevel().ordinal()];
                if (i == 1) {
                    Log.e(HtmlContentWebView.TAG, str);
                } else if (i == 2) {
                    Log.w(HtmlContentWebView.TAG, str);
                } else if (i == 3) {
                    Log.d(HtmlContentWebView.TAG, str);
                } else if (i == 4 || i == 5) {
                    Log.i(HtmlContentWebView.TAG, str);
                }
                return true;
            }

            @Override // android.webkit.WebChromeClient
            public boolean onJsPrompt(WebView webView, String str, String str2, String str3, JsPromptResult jsPromptResult) {
                String strOnPrompt = HtmlContentWebView.this.mJsBridge.onPrompt(str2);
                if (strOnPrompt != null) {
                    jsPromptResult.confirm(strOnPrompt);
                    return true;
                }
                return super.onJsPrompt(webView, str, str2, str3, jsPromptResult);
            }
        });
        ObjectAnimator objectAnimatorOfInt = ObjectAnimator.ofInt(this, "scrollX", 0, 0);
        this.mScrollXAnimator = objectAnimatorOfInt;
        objectAnimatorOfInt.setDuration(200L);
        ObjectAnimator objectAnimatorOfInt2 = ObjectAnimator.ofInt(this, "scrollY", 0, 0);
        this.mScrollYAnimator = objectAnimatorOfInt2;
        objectAnimatorOfInt2.setDuration(200L);
        this.mPageSnapThreshold = Utils.dpToPx(this.mContext, 50);
        this.mTextSize = 100;
        this.mTouchSlop = ViewConfiguration.get(this.mContext).getScaledTouchSlop();
        setOverScrollMode(2);
        setHorizontalScrollBarEnabled(false);
        setVerticalScrollBarEnabled(false);
        getSettings().setJavaScriptEnabled(true);
        getSettings().setAllowFileAccessFromFileURLs(true);
        getSettings().setAllowFileAccess(true);
        JavaScriptBridge javaScriptBridge = new JavaScriptBridge(this);
        this.mJsBridge = javaScriptBridge;
        javaScriptBridge.addObject("LithiumApp", new JsInterface());
    }

    
    static  class AnonymousClass4 {
        static final  int[] $SwitchMap$android$webkit$ConsoleMessage$MessageLevel;

        static {
            int[] iArr = new int[ConsoleMessage.MessageLevel.values().length];
            $SwitchMap$android$webkit$ConsoleMessage$MessageLevel = iArr;
            try {
                iArr[ConsoleMessage.MessageLevel.ERROR.ordinal()] = 1;
            } catch (NoSuchFieldError unused) {
            }
            try {
                $SwitchMap$android$webkit$ConsoleMessage$MessageLevel[ConsoleMessage.MessageLevel.WARNING.ordinal()] = 2;
            } catch (NoSuchFieldError unused2) {
            }
            try {
                $SwitchMap$android$webkit$ConsoleMessage$MessageLevel[ConsoleMessage.MessageLevel.DEBUG.ordinal()] = 3;
            } catch (NoSuchFieldError unused3) {
            }
            try {
                $SwitchMap$android$webkit$ConsoleMessage$MessageLevel[ConsoleMessage.MessageLevel.LOG.ordinal()] = 4;
            } catch (NoSuchFieldError unused4) {
            }
            try {
                $SwitchMap$android$webkit$ConsoleMessage$MessageLevel[ConsoleMessage.MessageLevel.TIP.ordinal()] = 5;
            } catch (NoSuchFieldError unused5) {
            }
        }
    }

    @Override // android.webkit.WebView
    public void loadUrl(String str) {
        String strNormalizePath = Utils.normalizePath(str);
        if (strNormalizePath.startsWith("#")) {
            strNormalizePath = this.mUrl + strNormalizePath;
        }
        int iIndexOf = strNormalizePath.indexOf("#");
        String strSubstring = null;
        if (iIndexOf > -1) {
            strSubstring = strNormalizePath.substring(iIndexOf);
            strNormalizePath = strNormalizePath.substring(0, iIndexOf);
        }
        if (strNormalizePath.equals(this.mUrl)) {
            if (strSubstring != null) {
                if (this.mBookReady) {
                    Log.d(TAG, "Jumping to " + strSubstring);
                    executeJavascript("LithiumJs.jumpToAnchor('" + strSubstring + "')");
                    return;
                }
                this.mPendingAnchor = strSubstring;
                return;
            }
            setPage(0, false);
            return;
        }
        this.mBookReady = false;
        this.mPage = 0;
        this.mPageCount = 1;
        this.mUrl = strNormalizePath;
        this.mPendingAnchor = strSubstring;
        this.mPendingReadingProgress = -1.0f;
        this.mPendingAnnotation = 0L;
        this.mPendingSearchResultStart = -1;
        this.mPendingSearchResultEnd = -1;
        this.mDisplaySettingsInjected = false;
        this.mHandler.removeCallbacks(this.mOnLoadDoneRunnable);
        if (Build.VERSION.SDK_INT < 19) {
            this.mJsBridge.resetExecQueue();
        }
        super.loadUrl("about:blank");
        this.mBookReady = false;
        setScrollX(0);
        getSettings().setUseWideViewPort(false);
        getSettings().setLoadWithOverviewMode(false);
        updateFixedLayout();
        requestLayout();
        super.loadUrl("file:///" + strNormalizePath);
        Log.d(TAG, "Started loading");
    }

    public void setTextSize(int i) {
        this.mTextSize = i;
        if (this.mRendition.layoutStyle == 2) {
            return;
        }
        getSettings().setTextZoom(i);
        if (this.mUrl == null || !this.mDisplaySettingsInjected) {
            return;
        }
        executeJavascript("LithiumJs.reflowIfNecessary()");
    }

    private void updateFixedLayout() {
        WebSettings settings = getSettings();
        if (this.mRendition.layoutStyle == 2) {
            settings.setTextZoom(100);
        } else {
            settings.setTextZoom(this.mTextSize);
        }
    }

    @Override // android.webkit.WebView, android.widget.AbsoluteLayout, android.view.View
    protected void onMeasure(int i, int i2) {
        int iRound;
        int iRound2;
        super.onMeasure(i, i2);
        if (this.mRendition.layoutStyle != 2 || this.mFixedViewportWidth <= 0 || this.mFixedViewportHeight <= 0) {
            return;
        }
        int measuredWidth = getMeasuredWidth();
        int measuredHeight = getMeasuredHeight();
        int i3 = this.mFixedViewportHeight;
        int i4 = this.mFixedViewportWidth;
        if (i3 >= i4) {
            double d = i4;
            double d2 = i3;
            Double.isNaN(d);
            Double.isNaN(d2);
            double d3 = d / d2;
            double d4 = measuredHeight;
            Double.isNaN(d4);
            iRound2 = (int) Math.round(d4 * d3);
            if (iRound2 > measuredWidth) {
                double d5 = measuredWidth;
                Double.isNaN(d5);
                iRound = (int) Math.round(d5 / d3);
                iRound2 = measuredWidth;
            } else {
                iRound = measuredHeight;
            }
        } else {
            double d6 = i3;
            double d7 = i4;
            Double.isNaN(d6);
            Double.isNaN(d7);
            double d8 = d6 / d7;
            double d9 = measuredWidth;
            Double.isNaN(d9);
            iRound = (int) Math.round(d9 * d8);
            if (iRound > measuredHeight) {
                double d10 = measuredHeight;
                Double.isNaN(d10);
                iRound2 = (int) Math.round(d10 / d8);
                iRound = measuredHeight;
            } else {
                iRound2 = measuredWidth;
            }
        }
        setMeasuredDimension(iRound2, iRound);
        setInitialScale(1);
        setInitialScale(0);
        Log.d(TAG, "Measure in: size=" + measuredWidth + "," + measuredHeight);
        Log.d(TAG, "Measure layout size: size=" + this.mFixedViewportWidth + "," + this.mFixedViewportHeight);
        Log.d(TAG, "Measure fixed: size=" + iRound2 + "," + iRound);
    }

    public String getPath() {
        return Utils.getPathFromUrl(this.mUrl);
    }

    public void executeJavascript(String str) {
        if (Build.VERSION.SDK_INT >= 19 && !this.mJsBridge.isUsingExecQueue()) {
            evaluateJavascript(str, null);
        } else {
            this.mJsBridge.addToExecQueue(str);
        }
    }

    public JavaScriptBridge getJsBridge() {
        return this.mJsBridge;
    }

    @Override // android.webkit.WebView, android.view.View
    public boolean onTouchEvent(MotionEvent motionEvent) {
        int action = motionEvent.getAction();
        if (action == 0) {
            this.mLastTouchX = (int) motionEvent.getX();
            this.mLastTouchY = (int) motionEvent.getY();
        } else if ((action == 1 || action == 3) && this.mRendition.layoutStyle == 1 && this.mRendition.flowStyle == 1) {
            if (((this.mScrollXAnimator.isRunning() || this.mScrollYAnimator.isRunning() || (this.mPagedHorizontally ? getScrollX() : getScrollY()) == (this.mPagedHorizontally ? Math.round(this.mDensityFixedWidth * ((float) this.mPage)) : Math.round(this.mDensityFixedHeight * ((float) this.mPage)))) ? false : true) || Math.abs(motionEvent.getX() - this.mLastTouchX) > this.mTouchSlop || Math.abs(motionEvent.getY() - this.mLastTouchY) > this.mTouchSlop) {
                MotionEvent motionEventObtain = MotionEvent.obtain(motionEvent);
                motionEventObtain.setAction(3);
                super.onTouchEvent(motionEventObtain);
                if (this.mPagedHorizontally) {
                    if (!this.mScrollXAnimator.isRunning()) {
                        snapScroll();
                    }
                } else if (!this.mScrollYAnimator.isRunning()) {
                    snapScroll();
                }
                return true;
            }
        }
        return super.onTouchEvent(motionEvent);
    }

    private void snapScroll() {
        int scrollX = this.mPagedHorizontally ? getScrollX() : getScrollY();
        int iRound = this.mPagedHorizontally ? Math.round(this.mDensityFixedWidth * this.mPage) : Math.round(this.mDensityFixedHeight * this.mPage);
        int i = this.mPage;
        int i2 = this.mPageSnapThreshold;
        if (scrollX > iRound + i2) {
            i++;
        } else if (scrollX < iRound - i2) {
            i--;
        }
        setPage(Math.max(0, Math.min(i, this.mPageCount - 1)));
    }

    public void setPage(int i, boolean z) {
        if (!this.mBookReady) {
            this.mPage = i;
            return;
        }
        int iRound = Math.round(i * (this.mPagedHorizontally ? this.mDensityFixedWidth : this.mDensityFixedHeight));
        if (z) {
            if (this.mPagedHorizontally) {
                this.mScrollXAnimator.cancel();
                this.mScrollXAnimator.setIntValues(getScrollX(), iRound);
                this.mScrollXAnimator.start();
            } else {
                this.mScrollYAnimator.cancel();
                this.mScrollYAnimator.setIntValues(getScrollY(), iRound);
                this.mScrollYAnimator.start();
            }
        } else if (this.mPagedHorizontally) {
            if (this.mScrollXAnimator.isRunning()) {
                this.mScrollXAnimator.cancel();
            }
            setScrollX(iRound);
        } else {
            if (this.mScrollYAnimator.isRunning()) {
                this.mScrollYAnimator.cancel();
            }
            setScrollY(iRound);
        }
        boolean z2 = this.mPage != i;
        this.mPage = i;
        if (z2) {
            float readingProgress = getReadingProgress();
            updateCurrentTocEntryMaybe();
            this.mContentClient.onReadingProgressChanged(readingProgress, getPaperPage());
            this.mContentClient.onPositionTouched();
        }
    }

    public void setPage(int i) {
        setPage(i, true);
    }

    public void setReadingProgress(float f, boolean z) {
        if (!this.mBookReady) {
            this.mPendingReadingProgress = f;
            return;
        }
        if (this.mRendition.flowStyle == 1) {
            setPage(Math.round(f * (this.mPageCount - 1)), z);
            return;
        }
        if (this.mRendition.flowStyle == 2) {
            int iRound = Math.round((computeVerticalScrollRange() - getHeight()) * f);
            if (z) {
                this.mScrollYAnimator.cancel();
                this.mScrollYAnimator.setIntValues(getScrollY(), iRound);
                this.mScrollYAnimator.start();
            } else {
                scrollTo(0, iRound);
            }
            this.mContentClient.onReadingProgressChanged(f, getPaperPage());
            this.mContentClient.onPositionTouched();
        }
    }

    public float getReadingProgress() {
        int iComputeVerticalScrollRange;
        float scrollY;
        if (!this.mBookReady) {
            float f = this.mPendingReadingProgress;
            if (f > -1.0f) {
                return f;
            }
        }
        if (this.mRendition.flowStyle == 1) {
            int i = this.mPageCount;
            if (i == 1) {
                return 0.0f;
            }
            scrollY = this.mPage;
            iComputeVerticalScrollRange = i - 1;
        } else {
            if (this.mRendition.flowStyle != 2 || (iComputeVerticalScrollRange = computeVerticalScrollRange() - getHeight()) <= 0) {
                return 0.0f;
            }
            scrollY = getScrollY();
        }
        return scrollY / iComputeVerticalScrollRange;
    }

    @Override // android.webkit.WebView, android.view.View
    protected void onScrollChanged(int i, int i2, int i3, int i4) {
        super.onScrollChanged(i, i2, i3, i4);
        this.mContentClient.onScroll();
        if (this.mRendition.flowStyle != 2 || this.mScrollYAnimator.isRunning()) {
            return;
        }
        float readingProgress = getReadingProgress();
        updateCurrentTocEntryMaybe();
        this.mContentClient.onReadingProgressChanged(readingProgress, getPaperPage());
        this.mContentClient.onPositionTouched();
    }

    
    public int getPaperPage() {
        int pos = 0;
        int height = 0;
        if (this.mRendition.flowStyle == 1) {
            pos = this.mPage;
            height = 0;
        } else if (this.mRendition.flowStyle == 2) {
            pos = getScrollY();
            height = getHeight();
        }
        int paperPage = -1;
        if (this.mPaperPagePositionMap != null) {
            for (Integer num : this.mPaperPagePositionMap.keySet()) {
                if (pos >= this.mPaperPagePositionMap.get(num).intValue() - height && num.intValue() > paperPage) {
                    paperPage = num.intValue();
                }
            }
        }
        return paperPage;
    }

    public int getPage() {
        return this.mPage;
    }

    public int getPageCount() {
        return this.mPageCount;
    }

    
    public void updateCurrentTocEntryMaybe() {
        int scrollY;
        int i;
        if (this.mRendition.flowStyle == 1) {
            scrollY = this.mPage;
        } else {
            scrollY = getScrollY() + (getHeight() / 2);
        }
        if (scrollY < this.mCurrentTocEntryPosition || (scrollY >= (i = this.mNextTocEntryPosition) && i != -1)) {
            TocEntry tocEntryFindTocEntry = null;
            int i2 = -1;
            for (AnchorPositionItem anchorPositionItem : this.mAnchorPositions) {
                int i3 = anchorPositionItem.position;
                if (i3 <= scrollY && i2 <= i3) {
                    tocEntryFindTocEntry = anchorPositionItem.entry;
                    i2 = i3;
                }
            }
            Iterator<AnchorPositionItem> it = this.mAnchorPositions.iterator();
            int i4 = -1;
            while (it.hasNext()) {
                int i5 = it.next().position;
                if (i4 == -1 || i5 < i4) {
                    if (i5 > i2) {
                        i4 = i5;
                    }
                }
            }
            this.mCurrentTocEntryPosition = i2;
            this.mNextTocEntryPosition = i4;
            if (tocEntryFindTocEntry == null) {
                tocEntryFindTocEntry = this.mBook.findTocEntry(this.mUrl);
            }
            boolean z = this.mCurrentTocEntry != tocEntryFindTocEntry;
            this.mCurrentTocEntry = tocEntryFindTocEntry;
            if (z) {
                this.mContentClient.onTocEntryChanged(tocEntryFindTocEntry);
            }
        }
    }

    public void hideShowcasedImage() {
        executeJavascript("LithiumJs.hideShowcasedImage()");
    }

    public void restoreShowcasedImage(BookView.PictureRestoreCallback pictureRestoreCallback) {
        String str = "LithiumJs.restoreShowcasedImage()";
        if (pictureRestoreCallback != null) {
            this.mPictureRestoreCallback = pictureRestoreCallback;
            str = "LithiumJs.restoreShowcasedImage();LithiumApp.onRestoreShowcasedImageDone();";
        }
        executeJavascript(str);
    }

    public int getViewXScaled(float f) {
        return Math.round(f / this.mContentScaleX);
    }

    public int getViewYScaled(float f) {
        return Math.round(f / this.mContentScaleY);
    }

    public float getPageXScaled(float f) {
        return f * this.mContentScaleX;
    }

    public float getPageYScaled(float f) {
        return f * this.mContentScaleY;
    }

    private InputStream prepareContentStream(InputStream inputStream) {
        int i;
        StringBuilder sb = new StringBuilder();
        try {
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream));
            while (true) {
                String line = bufferedReader.readLine();
                if (line == null) {
                    break;
                }
                sb.append(line);
                sb.append("\n");
            }
            String string = sb.toString();
            int iIndexOf = string.indexOf("<head>");
            if (iIndexOf > -1) {
                i = iIndexOf + 6;
            } else {
                int iIndexOf2 = string.indexOf("<head");
                if (iIndexOf2 > -1) {
                    iIndexOf2 = string.indexOf(">", iIndexOf2);
                }
                i = iIndexOf2 > -1 ? iIndexOf2 + 1 : 0;
            }
            String str = (((((("<script type='text/javascript' src='file:///android_asset/js/lib/rangy-core.js' defer=''></script><script type='text/javascript' src='file:///android_asset/js/lib/rangy-classapplier.js' defer=''></script>") + "<script type='text/javascript' src='file:///android_asset/js/lib/rangy-highlighter.js' defer=''></script>") + "<script type='text/javascript' src='file:///android_asset/js/lib/rangy-textrange.js' defer=''></script>") + "<script type='text/javascript' src='file:///android_asset/js/lib/webfontloader.js'></script>") + "<script type='text/javascript' src='file:///android_asset/js/epub.js'></script>") + "<script type='text/javascript' src='file:///android_asset/js/annotations.js' defer=''></script>") + "<script type='text/javascript' src='file:///android_asset/js/themes.js'></script>";
            if (this.mRendition.layoutStyle == 1) {
                str = str + "<link href='file:///android_asset/css/default.css' rel='stylesheet' type='text/css' data-exclude-from-footnote='true'></link>";
                if (this.mRendition.flowStyle == 2) {
                    str = str + "<link href='file:///android_asset/css/scrolled.css' rel='stylesheet' type='text/css'></link>";
                }
            }
            if (this.mJsBridge.isUsingExecQueue()) {
                str = str + "<script type='text/javascript' src='file:///android_asset/js/exec-queue.js' defer=''></script>";
            }
            if (Build.VERSION.SDK_INT < 19) {
                str = (str + "<script type='text/javascript' src='file:///android_asset/js/lib/fastclick.js'></script>") + "<script type='text/javascript'>document.addEventListener('DOMContentLoaded', function() {   FastClick.attach(document.body);});</script>";
            }
            ArrayList arrayList = new ArrayList();
            Iterator<TocEntry> it = this.mBook.getTocEntries().iterator();
            while (it.hasNext()) {
                String str2 = it.next().url;
                if (str2.startsWith(this.mUrl + "#")) {
                    arrayList.add(str2.substring(str2.indexOf("#")));
                }
            }
            HashMap map = new HashMap();
            Map<Integer, String> paperPageMap = this.mBook.getPaperPageMap();
            if (paperPageMap != null) {
                for (Integer num : paperPageMap.keySet()) {
                    String str3 = paperPageMap.get(num);
                    if (str3.startsWith(this.mUrl + "#")) {
                        map.put(String.valueOf(num), str3.substring(str3.indexOf("#")));
                    }
                }
            }
            String str4 = str + "<script type='text/javascript'>" + this.mJsBridge.getSetupJs() + "LithiumJs.setPageProperties({    layoutStyle: " + this.mRendition.layoutStyle + ",    flowStyle: " + this.mRendition.flowStyle + ",    tocAnchorList: " + new JSONArray((Collection) arrayList).toString() + ",    paperPageToAnchorMap: " + new JSONObject(map).toString() + ",    apiLevel: " + Build.VERSION.SDK_INT + ",});";
            if (this.mRendition.layoutStyle == 1) {
                str4 = str4 + "document.addEventListener('DOMContentLoaded', function() {   LithiumJs.setMargin(" + this.mMargin + ");   LithiumJs.setFont(" + GSON.toJson(this.mFont) + ");   " + getThemeSetCode(this.mTheme) + "   LithiumJs.setLineSpacing(" + this.mLineSpacing + ");   LithiumJs.setTextAlign(" + this.mTextAlign + ");});";
            }
            String str5 = str4 + "</script><style type='text/css' id='__LithiumThemeStyle'></style>";
            this.mDisplaySettingsInjected = true;
            try {
                return new ByteArrayInputStream((string.substring(0, i) + str5 + string.substring(i)).getBytes("UTF-8"));
            } catch (UnsupportedEncodingException e) {
                e.printStackTrace();
                return null;
            }
        } catch (Exception e2) {
            e2.printStackTrace();
            return null;
        }
    }

    
    public WebResourceResponse getResponseForUrl(String str) {
        String extensionFromUrl;
        Uri uri = Uri.parse(str);
        String scheme = uri.getScheme();
        if (scheme != null && !SettingsHtmlActivity.EXTRA_FILE.equals(scheme)) {
            return null;
        }
        String path = uri.getPath();
        if (path.startsWith("/")) {
            path = path.substring(1);
        }
        InputStream inputStreamForFile = this.mBook.getInputStreamForFile(path);
        String mimeType = this.mBook.getMimeType(path);
        if (mimeType == null && (extensionFromUrl = Utils.getExtensionFromUrl(str)) != null) {
            mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extensionFromUrl);
        }
        if (path.equals(this.mUrl)) {
            inputStreamForFile = prepareContentStream(inputStreamForFile);
        }
        return new WebResourceResponse(mimeType, "UTF-8", inputStreamForFile);
    }

    public void setRendition(Rendition rendition) {
        this.mRendition = rendition;
    }

    @Override // android.view.View
    public ActionMode startActionMode(ActionMode.Callback callback, int i) {
        super.startActionMode(new SelectionActionModeCallbackDummy(callback), i);
        return new SelectionActionModeDummy();
    }

    @Override // android.view.View
    public ActionMode startActionMode(ActionMode.Callback callback) {
        super.startActionMode(new SelectionActionModeCallbackDummy(callback));
        return new SelectionActionModeDummy();
    }

    @Override // android.webkit.WebView
    public void destroy() {
        if (this.mScrollXAnimator.isRunning()) {
            this.mScrollXAnimator.cancel();
        }
        if (this.mScrollYAnimator.isRunning()) {
            this.mScrollYAnimator.cancel();
        }
        this.mDestroyed = true;
        this.mHandler.removeCallbacksAndMessages(null);
        if (Build.VERSION.SDK_INT == 16) {
            return;
        }
        super.destroy();
    }

    public void setMargin(int i) {
        this.mMargin = i;
        if (this.mUrl == null || !this.mDisplaySettingsInjected) {
            return;
        }
        executeJavascript("LithiumJs.setMargin(" + i + ");");
    }

    public void setFont(Font font) {
        this.mFont = font;
        if (this.mUrl == null || !this.mDisplaySettingsInjected) {
            return;
        }
        executeJavascript("LithiumJs.setFont(" + GSON.toJson(font) + ");");
    }

    public void setTheme(Theme theme) {
        if (this.mRendition.isFixedLayout()) {
            return;
        }
        this.mTheme = theme;
        if (this.mUrl == null || !this.mDisplaySettingsInjected) {
            return;
        }
        executeJavascript(getThemeSetCode(theme));
    }

    public void setLineSpacing(float f) {
        this.mLineSpacing = f;
        if (this.mUrl == null || !this.mDisplaySettingsInjected) {
            return;
        }
        executeJavascript("LithiumJs.setLineSpacing(" + f + ")");
    }

    public void setTextAlign(int i) {
        this.mTextAlign = i;
        if (this.mUrl == null || !this.mDisplaySettingsInjected) {
            return;
        }
        executeJavascript("LithiumJs.setTextAlign(" + i + ")");
    }

    private String getThemeSetCode(Theme theme) {
        if (theme == null) {
            return "LithiumThemes.set(null);";
        }
        return "LithiumThemes.set(" + GSON.toJson(theme) + ");";
    }

    public int getSupportedFeatures() {
        return this.mRendition.isFixedLayout() ? 0 : 31;
    }

    public boolean isPositionInView(float f) {
        if (!this.mBookReady) {
            return false;
        }
        if (this.mRendition.layoutStyle != 1) {
            return true;
        }
        if (this.mRendition.flowStyle == 1) {
            return Math.round(f * ((float) (this.mPageCount - 1))) == this.mPage;
        }
        if (this.mRendition.flowStyle == 2) {
            int height = getHeight();
            float fComputeVerticalScrollRange = (computeVerticalScrollRange() - height) * f;
            float scrollY = getScrollY();
            return scrollY >= fComputeVerticalScrollRange && scrollY < fComputeVerticalScrollRange + ((float) height);
        }
        Log.e(TAG, "Unknown flow style: " + this.mRendition.flowStyle);
        return false;
    }

    public void jumpToAnnotation(long j) {
        if (this.mBookReady) {
            executeJavascript("LithiumJs.jumpToAnnotation(" + j + ")");
            return;
        }
        this.mPendingAnnotation = j;
    }

    public void jumpToSearchResult(int i, int i2) {
        if (this.mBookReady) {
            executeJavascript("LithiumJs.jumpToSearchResult(" + i + "," + i2 + ")");
            return;
        }
        this.mPendingSearchResultStart = i;
        this.mPendingSearchResultEnd = i2;
    }

    
    public void forceScaleUpdate(final Runnable runnable) {
        this.mHandler.postDelayed(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                lambda$forceScaleUpdate$0$HtmlContentWebView();
            }
        }, 20L);
        this.mHandler.postDelayed(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                lambda$forceScaleUpdate$1$HtmlContentWebView(runnable);
            }
        }, 40L);
    }

    public  void lambda$forceScaleUpdate$0$HtmlContentWebView() {
        setInitialScale(1);
    }

    public  void lambda$forceScaleUpdate$1$HtmlContentWebView(Runnable runnable) {
        setInitialScale(0);
        if (runnable != null) {
            runnable.run();
        }
    }

    
    public void handleLinkNavigation(String str) {
        String str2;
        Uri uri = Uri.parse(str);
        if (SettingsHtmlActivity.EXTRA_FILE.equals(uri.getScheme())) {
            String path = uri.getPath();
            if (path == null || path.length() <= 1) {
                return;
            }
            String fragment = uri.getFragment();
            ContentView.ContentClient contentClient = this.mContentClient;
            StringBuilder sb = new StringBuilder();
            sb.append(path.substring(1));
            if (fragment != null) {
                str2 = "#" + fragment;
            } else {
                str2 = "";
            }
            sb.append(str2);
            contentClient.loadUrl(sb.toString(), true);
            return;
        }
        this.mContentClient.loadExternalUrl(str);
    }

    
    public void waitForWidthForPageCount(final Runnable runnable, final int i, final int i2) {
        final long jCurrentTimeMillis = System.currentTimeMillis();
        new Runnable() { 
            @Override // java.lang.Runnable
            public void run() {
                int iComputeHorizontalScrollRange = HtmlContentWebView.this.computeHorizontalScrollRange();
                int width = HtmlContentWebView.this.getWidth() > 0 ? iComputeHorizontalScrollRange / HtmlContentWebView.this.getWidth() : 0;
                if (width == i) {
                    runnable.run();
                    return;
                }
                if (System.currentTimeMillis() - jCurrentTimeMillis <= i2) {
                    HtmlContentWebView.this.mHandler.postDelayed(this, 33L);
                    return;
                }
                Log.w(HtmlContentWebView.TAG, "waitForWidthForPageCount(): Wait expired. Expected=" + i + ", actual=" + width + ", actualWidth=" + iComputeHorizontalScrollRange);
                runnable.run();
            }
        }.run();
    }

    private class Client extends WebViewClient {
        private Client() {
        }

        @Override // android.webkit.WebViewClient
        public WebResourceResponse shouldInterceptRequest(WebView webView, String str) {
            WebResourceResponse responseForUrl = HtmlContentWebView.this.getResponseForUrl(str);
            return responseForUrl != null ? responseForUrl : super.shouldInterceptRequest(webView, str);
        }

        @Override // android.webkit.WebViewClient
        public boolean shouldOverrideUrlLoading(WebView webView, String str) {
            if (str.equals(HtmlContentWebView.this.mUrl)) {
                return false;
            }
            HtmlContentWebView.this.handleLinkNavigation(str);
            return true;
        }

        @Override // android.webkit.WebViewClient
        public boolean shouldOverrideUrlLoading(WebView webView, WebResourceRequest webResourceRequest) {
            if (!webResourceRequest.isForMainFrame()) {
                return super.shouldOverrideUrlLoading(webView, webResourceRequest.getUrl().toString());
            }
            return super.shouldOverrideUrlLoading(webView, webResourceRequest);
        }
    }

    
    class JsInterface {
        private JsInterface() {
        }

        @JavascriptInterface
        public void setFixedViewport(final int i, final int i2) {
            ThreadUtils.runOnMainThread(HtmlContentWebView.this.mHandler, () -> {
                HtmlContentWebView.this.mFixedViewportWidth = i;
                HtmlContentWebView.this.mFixedViewportHeight = i2;
                HtmlContentWebView.this.requestLayout();
                WebSettings settings = HtmlContentWebView.this.getSettings();
                settings.setUseWideViewPort(true);
                settings.setLoadWithOverviewMode(true);
                return null;
            });
        }

        @JavascriptInterface
        public void onBookReady() {
            HtmlContentWebView.this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$onBookReady$2$HtmlContentWebView$JsInterface();
                }
            });
        }

        public  void lambda$onBookReady$2$HtmlContentWebView$JsInterface() {
            if (HtmlContentWebView.this.mDestroyed) {
                return;
            }
            HtmlContentWebView.this.mContentClient.onInitDone();
            Log.d(HtmlContentWebView.TAG, "Init done.");
            Runnable runnable = new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$onBookReady$1$HtmlContentWebView$JsInterface();
                }
            };
            if (HtmlContentWebView.this.mRendition.layoutStyle == 2) {
                HtmlContentWebView.this.forceScaleUpdate(runnable);
            } else {
                runnable.run();
            }
        }

        public  void lambda$onBookReady$1$HtmlContentWebView$JsInterface() {
            if (Build.VERSION.SDK_INT < 23) {
                if (HtmlContentWebView.this.mRendition.layoutStyle == 2 || HtmlContentWebView.this.mRendition.flowStyle == 2) {
                    HtmlContentWebView.this.mHandler.postDelayed(HtmlContentWebView.this.mOnLoadDoneRunnable, 400L);
                    return;
                } else {
                    HtmlContentWebView htmlContentWebView = HtmlContentWebView.this;
                    htmlContentWebView.waitForWidthForPageCount(htmlContentWebView.mOnLoadDoneRunnable, HtmlContentWebView.this.mPageCount, HttpStatusCodes.STATUS_CODE_BAD_REQUEST);
                    return;
                }
            }
            HtmlContentWebView.this.postVisualStateCallback(0L, new WebView.VisualStateCallback() { 
                @Override // android.webkit.WebView.VisualStateCallback
                public void onComplete(long j) {
                    if (HtmlContentWebView.this.mDestroyed) {
                        return;
                    }
                    HtmlContentWebView.this.mOnLoadDoneRunnable.run();
                }
            });
        }

        @JavascriptInterface
        public void onPagingSetup(float f, float f2, final int i, final boolean z) {
            HtmlContentWebView.this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$onPagingSetup$3$HtmlContentWebView$JsInterface(i, z);
                }
            });
        }

        public  void lambda$onPagingSetup$3$HtmlContentWebView$JsInterface(int i, boolean z) {
            if (HtmlContentWebView.this.mDestroyed) {
                return;
            }
            HtmlContentWebView.this.mPageCount = i;
            if (HtmlContentWebView.this.mPage >= HtmlContentWebView.this.mPageCount) {
                HtmlContentWebView htmlContentWebView = HtmlContentWebView.this;
                htmlContentWebView.mPage = htmlContentWebView.mPageCount - 1;
            }
            HtmlContentWebView.this.mPagedHorizontally = z;
            HtmlContentWebView htmlContentWebView2 = HtmlContentWebView.this;
            htmlContentWebView2.setPage(htmlContentWebView2.mPage);
            HtmlContentWebView.this.mContentClient.onReadingProgressChanged(HtmlContentWebView.this.getReadingProgress(), HtmlContentWebView.this.getPaperPage());
            Log.d(HtmlContentWebView.TAG, "Paging setup.");
        }

        @JavascriptInterface
        public void setPage(final int i) {
            HtmlContentWebView.this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$setPage$4$HtmlContentWebView$JsInterface(i);
                }
            });
        }

        public  void lambda$setPage$4$HtmlContentWebView$JsInterface(int i) {
            if (HtmlContentWebView.this.mDestroyed) {
                return;
            }
            HtmlContentWebView.this.setPage(i, false);
        }

        public  void lambda$openFootNote$5$HtmlContentWebView$JsInterface(String str, String str2, int i, int i2) {
            HtmlContentWebView.this.mContentClient.showFootNote(str, str2, HtmlContentWebView.this.getLeft() + HtmlContentWebView.this.getViewXScaled(i), HtmlContentWebView.this.getTop() + HtmlContentWebView.this.getViewYScaled(i2));
        }

        @JavascriptInterface
        public void openFootNote(final String str, final String str2, final int i, final int i2) {
            HtmlContentWebView.this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$openFootNote$5$HtmlContentWebView$JsInterface(str, str2, i, i2);
                }
            });
        }

        public  void lambda$onTouchUp$6$HtmlContentWebView$JsInterface() {
            HtmlContentWebView.this.mContentClient.onPagePress(HtmlContentWebView.this.getLeft() + HtmlContentWebView.this.mLastTouchX, HtmlContentWebView.this.getTop() + HtmlContentWebView.this.mLastTouchY);
        }

        @JavascriptInterface
        public void onTouchUp() {
            HtmlContentWebView.this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$onTouchUp$6$HtmlContentWebView$JsInterface();
                }
            });
        }

        public  void lambda$openLink$7$HtmlContentWebView$JsInterface(String str) {
            HtmlContentWebView.this.handleLinkNavigation(str);
        }

        @JavascriptInterface
        public void openLink(final String str) {
            HtmlContentWebView.this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$openLink$7$HtmlContentWebView$JsInterface(str);
                }
            });
        }

        @JavascriptInterface
        public void openImage(final String str, final float f, final float f2, final float f3, final float f4) {
            HtmlContentWebView.this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$openImage$8$HtmlContentWebView$JsInterface(str, f, f2, f3, f4);
                }
            });
        }

        public  void lambda$openImage$8$HtmlContentWebView$JsInterface(String str, float f, float f2, float f3, float f4) {
            String path = Uri.parse(str).getPath();
            if (path != null && path.length() != 0) {
                HtmlContentWebView.this.mPictureRestoreCallback = null;
                HtmlContentWebView.this.mContentClient.showPicture(path.substring(1), HtmlContentWebView.this.getLeft() + HtmlContentWebView.this.getViewXScaled(f), HtmlContentWebView.this.getTop() + HtmlContentWebView.this.getViewYScaled(f2), HtmlContentWebView.this.getViewXScaled(f3), HtmlContentWebView.this.getViewYScaled(f4));
                return;
            }
            HtmlContentWebView.this.restoreShowcasedImage(null);
        }

        @JavascriptInterface
        public void setAnchorPositions(final String str) {
            HtmlContentWebView.this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$setAnchorPositions$9$HtmlContentWebView$JsInterface(str);
                }
            });
        }

        public  void lambda$setAnchorPositions$9$HtmlContentWebView$JsInterface(String str) {
            int viewYScaled;
            HtmlContentWebView.this.mAnchorPositions.clear();
            if (str == null) {
                return;
            }
            try {
                JSONArray jSONArray = new JSONArray(str);
                for (int i = 0; i < jSONArray.length(); i++) {
                    JSONArray jSONArray2 = jSONArray.getJSONArray(i);
                    String string = jSONArray2.getString(0);
                    TocEntry tocEntryFindTocEntry = HtmlContentWebView.this.mBook.findTocEntry(HtmlContentWebView.this.mUrl + string);
                    if (HtmlContentWebView.this.mRendition.flowStyle == 1) {
                        viewYScaled = jSONArray2.getInt(1);
                    } else {
                        viewYScaled = HtmlContentWebView.this.getViewYScaled((float) jSONArray2.getDouble(1));
                    }
                    if (tocEntryFindTocEntry != null) {
                        HtmlContentWebView.this.mAnchorPositions.add(new AnchorPositionItem(tocEntryFindTocEntry, viewYScaled));
                    }
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        @JavascriptInterface
        public void notifySize(int i, int i2) {
            float f = i;
            final float width = f / HtmlContentWebView.this.getWidth();
            float f2 = i2;
            final float height = f2 / HtmlContentWebView.this.getHeight();
            final float f3 = f * HtmlContentWebView.this.getResources().getDisplayMetrics().density;
            final float f4 = f2 * HtmlContentWebView.this.getResources().getDisplayMetrics().density;
            HtmlContentWebView.this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$notifySize$10$HtmlContentWebView$JsInterface(width, height, f3, f4);
                }
            });
        }

        public  void lambda$notifySize$10$HtmlContentWebView$JsInterface(float f, float f2, float f3, float f4) {
            HtmlContentWebView.this.mContentScaleX = f;
            HtmlContentWebView.this.mContentScaleY = f2;
            HtmlContentWebView.this.mDensityFixedWidth = f3;
            HtmlContentWebView.this.mDensityFixedHeight = f4;
        }

        @JavascriptInterface
        public void setPaperPageMap(final String str) {
            HtmlContentWebView.this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$setPaperPageMap$11$HtmlContentWebView$JsInterface(str);
                }
            });
        }

        public  void lambda$setPaperPageMap$11$HtmlContentWebView$JsInterface(String str) {
            HtmlContentWebView.this.mPaperPagePositionMap.clear();
            try {
                JSONObject jSONObject = new JSONObject(str);
                Iterator<String> itKeys = jSONObject.keys();
                while (itKeys.hasNext()) {
                    String next = itKeys.next();
                    int viewYScaled = jSONObject.getInt(next);
                    if (HtmlContentWebView.this.mRendition.flowStyle == 2) {
                        viewYScaled = HtmlContentWebView.this.getViewYScaled(viewYScaled);
                    }
                    HtmlContentWebView.this.mPaperPagePositionMap.put(Integer.valueOf(Integer.parseInt(next)), Integer.valueOf(viewYScaled));
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        @JavascriptInterface
        public void onRestoreShowcasedImageDone() {
            HtmlContentWebView.this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$onRestoreShowcasedImageDone$13$HtmlContentWebView$JsInterface();
                }
            });
        }

        public  void lambda$onRestoreShowcasedImageDone$13$HtmlContentWebView$JsInterface() {
            final BookView.PictureRestoreCallback pictureRestoreCallback = HtmlContentWebView.this.mPictureRestoreCallback;
            if (pictureRestoreCallback == null) {
                return;
            }
            if (Build.VERSION.SDK_INT < 23) {
                HtmlContentWebView.this.mHandler.postDelayed(new Runnable() { 
                    @Override // java.lang.Runnable
                    public final void run() {
                        lambda$onRestoreShowcasedImageDone$12$HtmlContentWebView$JsInterface(pictureRestoreCallback);
                    }
                }, 200L);
            } else {
                HtmlContentWebView.this.postVisualStateCallback(1L, new WebView.VisualStateCallback() { 
                    @Override // android.webkit.WebView.VisualStateCallback
                    public void onComplete(long j) {
                        if (HtmlContentWebView.this.mPictureRestoreCallback == pictureRestoreCallback) {
                            HtmlContentWebView.this.mPictureRestoreCallback.onRestored();
                        }
                    }
                });
            }
        }

        public  void lambda$onRestoreShowcasedImageDone$12$HtmlContentWebView$JsInterface(BookView.PictureRestoreCallback pictureRestoreCallback) {
            if (HtmlContentWebView.this.mPictureRestoreCallback == pictureRestoreCallback) {
                HtmlContentWebView.this.mPictureRestoreCallback.onRestored();
            }
        }
    }

    private static class AnchorPositionItem {
        public TocEntry entry;
        public int position;

        public AnchorPositionItem(TocEntry tocEntry, int i) {
            this.entry = tocEntry;
            this.position = i;
        }
    }
}
