package id.my.rgmtrv.lithium_alt.content

import android.animation.ObjectAnimator
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.ActionMode
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.MimeTypeMap
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.google.api.client.http.HttpStatusCodes
import com.google.gson.Gson
import id.my.rgmtrv.lithium_alt.SettingsHtmlActivity
import id.my.rgmtrv.lithium_alt.annotations.SelectionActionModeCallbackDummy
import id.my.rgmtrv.lithium_alt.annotations.SelectionActionModeDummy
import id.my.rgmtrv.lithium_alt.book.EPubBook
import id.my.rgmtrv.lithium_alt.book.Rendition
import id.my.rgmtrv.lithium_alt.book.TocEntry
import id.my.rgmtrv.lithium_alt.fonts.Font
import id.my.rgmtrv.lithium_alt.themes.Theme
import id.my.rgmtrv.lithium_alt.util.ThreadUtils
import id.my.rgmtrv.lithium_alt.util.Utils
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.io.UnsupportedEncodingException
import java.util.ArrayList
import java.util.HashMap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class HtmlContentWebView(
    context: Context,
    private val mContentClient: ContentView.ContentClient,
    private val mBook: EPubBook
) : WebView(context) {

    private val mAnchorPositions: MutableList<AnchorPositionItem> = ArrayList()
    private var mBookReady = false
    private var mContentScaleX = 0f
    private var mContentScaleY = 0f
    private val mContext: Context = context
    private var mCurrentTocEntry: TocEntry? = null
    private var mCurrentTocEntryPosition = 0
    private var mDensityFixedHeight = 0f
    private var mDensityFixedWidth = 0f
    private var mDestroyed = false
    private var mDisplaySettingsInjected = false
    private var mFixedViewportHeight = 0
    private var mFixedViewportWidth = 0
    private var mFont: Font? = null
    private val mHandler: Handler = Handler(Looper.getMainLooper())
    private val mJsBridge: JavaScriptBridge
    private var mLastTouchX = 0
    private var mLastTouchY = 0
    private var mLineSpacing = 1.3f
    private var mMargin = 0
    private var mNextTocEntryPosition = 0
    private val mOnLoadDoneRunnable: Runnable
    private var mPage = 0
    private var mPageCount = 1
    private val mPageSnapThreshold: Int
    private var mPagedHorizontally = false
    private val mPaperPagePositionMap: MutableMap<Int, Int> = HashMap()
    private var mPendingAnchor: String? = null
    private var mPendingAnnotation: Long = 0L
    private var mPendingReadingProgress = -1.0f
    private var mPendingSearchResultEnd = -1
    private var mPendingSearchResultStart = -1
    private var mPictureRestoreCallback: BookView.PictureRestoreCallback? = null
    private var mRendition: Rendition? = null
    private val mScrollXAnimator: ObjectAnimator
    private val mScrollYAnimator: ObjectAnimator
    private var mTextAlign = 0
    private var mTextSize = 100
    private var mTheme: Theme? = null
    private val mTouchSlop: Float
    private var mUrl: String? = null

    init {
        mOnLoadDoneRunnable = Runnable {
            mBookReady = true
            if (mPendingReadingProgress != -1.0f) {
                setReadingProgress(mPendingReadingProgress, false)
            } else {
                setPage(mPage, false)
            }
            val pendingAnchor = mPendingAnchor
            if (pendingAnchor != null) {
                executeJavascript("LithiumJs.jumpToAnchor('$pendingAnchor')")
            }
            if (mPendingAnnotation != 0L) {
                executeJavascript("LithiumJs.jumpToAnnotation($mPendingAnnotation)")
            }
            if (mPendingSearchResultStart != -1) {
                executeJavascript("LithiumJs.jumpToSearchResult($mPendingSearchResultStart,$mPendingSearchResultEnd)")
            }
            updateCurrentTocEntryMaybe()
            mContentClient.onLoadDone()
            Log.d(TAG, "Finished loading")
        }

        webViewClient = Client()
        webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
                val str = "[CONSOLE] ${consoleMessage.message()} (source: ${consoleMessage.sourceId()}:${consoleMessage.lineNumber()})"
                when (consoleMessage.messageLevel()) {
                    ConsoleMessage.MessageLevel.ERROR -> Log.e(TAG, str)
                    ConsoleMessage.MessageLevel.WARNING -> Log.w(TAG, str)
                    ConsoleMessage.MessageLevel.DEBUG -> Log.d(TAG, str)
                    ConsoleMessage.MessageLevel.LOG, ConsoleMessage.MessageLevel.TIP -> Log.i(TAG, str)
                    else -> Log.i(TAG, str)
                }
                return true
            }

            override fun onJsPrompt(view: WebView, url: String, message: String, defaultValue: String, result: JsPromptResult): Boolean {
                val strOnPrompt = mJsBridge.onPrompt(message)
                if (strOnPrompt != null) {
                    result.confirm(strOnPrompt)
                    return true
                }
                return super.onJsPrompt(view, url, message, defaultValue, result)
            }
        }

        mScrollXAnimator = ObjectAnimator.ofInt(this, "scrollX", 0, 0).apply { duration = 200L }
        mScrollYAnimator = ObjectAnimator.ofInt(this, "scrollY", 0, 0).apply { duration = 200L }
        mPageSnapThreshold = Utils.dpToPx(mContext, 50)
        mTextSize = 100
        mTouchSlop = ViewConfiguration.get(mContext).scaledTouchSlop.toFloat()

        overScrollMode = OVER_SCROLL_NEVER
        isHorizontalScrollBarEnabled = false
        isVerticalScrollBarEnabled = false
        settings.javaScriptEnabled = true
        settings.allowFileAccessFromFileURLs = true
        settings.allowFileAccess = true

        mJsBridge = JavaScriptBridge(this)
        mJsBridge.addObject("LithiumApp", JsInterface())
    }

    override fun loadUrl(url: String) {
        var normalized = Utils.normalizePath(url)
        if (normalized.startsWith("#")) {
            normalized = (mUrl ?: "") + normalized
        }
        val hashIdx = normalized.indexOf("#")
        var fragment: String? = null
        if (hashIdx > -1) {
            fragment = normalized.substring(hashIdx)
            normalized = normalized.substring(0, hashIdx)
        }
        if (normalized == mUrl) {
            if (fragment != null) {
                if (mBookReady) {
                    Log.d(TAG, "Jumping to $fragment")
                    executeJavascript("LithiumJs.jumpToAnchor('$fragment')")
                    return
                }
                mPendingAnchor = fragment
                return
            }
            setPage(0, false)
            return
        }
        mBookReady = false
        mPage = 0
        mPageCount = 1
        mUrl = normalized
        mPendingAnchor = fragment
        mPendingReadingProgress = -1.0f
        mPendingAnnotation = 0L
        mPendingSearchResultStart = -1
        mPendingSearchResultEnd = -1
        mDisplaySettingsInjected = false
        mHandler.removeCallbacks(mOnLoadDoneRunnable)
        if (Build.VERSION.SDK_INT < 19) {
            mJsBridge.resetExecQueue()
        }
        super.loadUrl("about:blank")
        mBookReady = false
        scrollX = 0
        settings.useWideViewPort = false
        settings.loadWithOverviewMode = false
        updateFixedLayout()
        requestLayout()
        super.loadUrl("file:///$normalized")
        Log.d(TAG, "Started loading")
    }

    fun setTextSize(size: Int) {
        mTextSize = size
        if (mRendition?.layoutStyle == Rendition.LAYOUT_FIXED) {
            return
        }
        settings.textZoom = size
        if (mUrl == null || !mDisplaySettingsInjected) {
            return
        }
        executeJavascript("LithiumJs.reflowIfNecessary()")
    }

    private fun updateFixedLayout() {
        val s = settings
        if (mRendition?.layoutStyle == Rendition.LAYOUT_FIXED) {
            s.textZoom = 100
        } else {
            s.textZoom = mTextSize
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        if (mRendition?.layoutStyle != Rendition.LAYOUT_FIXED || mFixedViewportWidth <= 0 || mFixedViewportHeight <= 0) {
            return
        }
        val measuredW = measuredWidth
        val measuredH = measuredHeight
        val vh = mFixedViewportHeight
        val vw = mFixedViewportWidth
        val finalW: Int
        val finalH: Int
        if (vh >= vw) {
            val ratio = vw.toDouble() / vh.toDouble()
            var calculatedW = (measuredH.toDouble() * ratio).roundToInt()
            if (calculatedW > measuredW) {
                finalH = (measuredW.toDouble() / ratio).roundToInt()
                finalW = measuredW
            } else {
                finalW = calculatedW
                finalH = measuredH
            }
        } else {
            val ratio = vh.toDouble() / vw.toDouble()
            var calculatedH = (measuredW.toDouble() * ratio).roundToInt()
            if (calculatedH > measuredH) {
                finalW = (measuredH.toDouble() / ratio).roundToInt()
                finalH = measuredH
            } else {
                finalW = measuredW
                finalH = calculatedH
            }
        }
        setMeasuredDimension(finalW, finalH)
        setInitialScale(1)
        setInitialScale(0)
        Log.d(TAG, "Measure in: size=$measuredW,$measuredH")
        Log.d(TAG, "Measure layout size: size=$mFixedViewportWidth,$mFixedViewportHeight")
        Log.d(TAG, "Measure fixed: size=$finalW,$finalH")
    }

    val path: String
        get() = Utils.getPathFromUrl(mUrl ?: "")

    fun executeJavascript(script: String) {
        if (Build.VERSION.SDK_INT >= 19 && !mJsBridge.isUsingExecQueue) {
            evaluateJavascript(script, null)
        } else {
            mJsBridge.addToExecQueue(script)
        }
    }

    val jsBridge: JavaScriptBridge
        get() = mJsBridge

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.action
        if (action == MotionEvent.ACTION_DOWN) {
            mLastTouchX = event.x.toInt()
            mLastTouchY = event.y.toInt()
        } else if ((action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) &&
            mRendition?.layoutStyle == Rendition.LAYOUT_REFLOW && mRendition?.flowStyle == Rendition.FLOW_PAGED
        ) {
            val currentScroll = if (mPagedHorizontally) scrollX else scrollY
            val targetScroll = if (mPagedHorizontally) (mDensityFixedWidth * mPage).roundToInt() else (mDensityFixedHeight * mPage).roundToInt()
            val isAnimating = mScrollXAnimator.isRunning || mScrollYAnimator.isRunning
            val isScrolledAway = currentScroll != targetScroll
            if ((!isAnimating && isScrolledAway) || abs(event.x - mLastTouchX) > mTouchSlop || abs(event.y - mLastTouchY) > mTouchSlop) {
                val cancelEvent = MotionEvent.obtain(event).apply { setAction(MotionEvent.ACTION_CANCEL) }
                super.onTouchEvent(cancelEvent)
                if (mPagedHorizontally) {
                    if (!mScrollXAnimator.isRunning) {
                        snapScroll()
                    }
                } else if (!mScrollYAnimator.isRunning) {
                    snapScroll()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun snapScroll() {
        val scroll = if (mPagedHorizontally) scrollX else scrollY
        val expected = if (mPagedHorizontally) (mDensityFixedWidth * mPage).roundToInt() else (mDensityFixedHeight * mPage).roundToInt()
        var newPage = mPage
        if (scroll > expected + mPageSnapThreshold) {
            newPage++
        } else if (scroll < expected - mPageSnapThreshold) {
            newPage--
        }
        setPage(max(0, min(newPage, mPageCount - 1)))
    }

    fun setPage(page: Int, smooth: Boolean = true) {
        if (!mBookReady) {
            mPage = page
            return
        }
        val targetScroll = ((if (mPagedHorizontally) mDensityFixedWidth else mDensityFixedHeight) * page).roundToInt()
        if (smooth) {
            if (mPagedHorizontally) {
                mScrollXAnimator.cancel()
                mScrollXAnimator.setIntValues(scrollX, targetScroll)
                mScrollXAnimator.start()
            } else {
                mScrollYAnimator.cancel()
                mScrollYAnimator.setIntValues(scrollY, targetScroll)
                mScrollYAnimator.start()
            }
        } else if (mPagedHorizontally) {
            if (mScrollXAnimator.isRunning) {
                mScrollXAnimator.cancel()
            }
            scrollX = targetScroll
        } else {
            if (mScrollYAnimator.isRunning) {
                mScrollYAnimator.cancel()
            }
            scrollY = targetScroll
        }
        val pageChanged = (mPage != page)
        mPage = page
        if (pageChanged) {
            val progress = readingProgress
            updateCurrentTocEntryMaybe()
            mContentClient.onReadingProgressChanged(progress, paperPage)
            mContentClient.onPositionTouched()
        }
    }

    fun setReadingProgress(progress: Float, smooth: Boolean) {
        if (!mBookReady) {
            mPendingReadingProgress = progress
            return
        }
        if (mRendition?.flowStyle == Rendition.FLOW_PAGED) {
            setPage(((mPageCount - 1) * progress).roundToInt(), smooth)
            return
        }
        if (mRendition?.flowStyle == Rendition.FLOW_SCROLLED) {
            val targetY = ((computeVerticalScrollRange() - height) * progress).roundToInt()
            if (smooth) {
                mScrollYAnimator.cancel()
                mScrollYAnimator.setIntValues(scrollY, targetY)
                mScrollYAnimator.start()
            } else {
                scrollTo(0, targetY)
            }
            mContentClient.onReadingProgressChanged(progress, paperPage)
            mContentClient.onPositionTouched()
        }
    }

    val readingProgress: Float
        get() {
            if (!mBookReady) {
                if (mPendingReadingProgress > -1.0f) {
                    return mPendingReadingProgress
                }
            }
            val range: Int
            val cur: Float
            if (mRendition?.flowStyle == Rendition.FLOW_PAGED) {
                if (mPageCount == 1) {
                    return 0.0f
                }
                cur = mPage.toFloat()
                range = mPageCount - 1
            } else {
                if (mRendition?.flowStyle != Rendition.FLOW_SCROLLED) {
                    return 0.0f
                }
                range = computeVerticalScrollRange() - height
                if (range <= 0) {
                    return 0.0f
                }
                cur = scrollY.toFloat()
            }
            return cur / range.toFloat()
        }

    override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
        super.onScrollChanged(l, t, oldl, oldt)
        mContentClient.onScroll()
        if (mRendition?.flowStyle != Rendition.FLOW_SCROLLED || mScrollYAnimator.isRunning) {
            return
        }
        val progress = readingProgress
        updateCurrentTocEntryMaybe()
        mContentClient.onReadingProgressChanged(progress, paperPage)
        mContentClient.onPositionTouched()
    }

    val paperPage: Int
        get() {
            val pos: Int
            val h: Int
            if (mRendition?.flowStyle == Rendition.FLOW_PAGED) {
                pos = mPage
                h = 0
            } else if (mRendition?.flowStyle == Rendition.FLOW_SCROLLED) {
                pos = scrollY
                h = height
            } else {
                pos = 0
                h = 0
            }
            var page = -1
            for (num in mPaperPagePositionMap.keys) {
                val pagePos = mPaperPagePositionMap[num] ?: continue
                if (pos >= pagePos - h && num > page) {
                    page = num
                }
            }
            return page
        }

    val page: Int
        get() = mPage

    val pageCount: Int
        get() = mPageCount

    fun updateCurrentTocEntryMaybe() {
        val scrollPos = if (mRendition?.flowStyle == Rendition.FLOW_PAGED) {
            mPage
        } else {
            scrollY + (height / 2)
        }
        if (scrollPos < mCurrentTocEntryPosition || (scrollPos >= mNextTocEntryPosition && mNextTocEntryPosition != -1)) {
            var foundEntry: TocEntry? = null
            var bestPos = -1
            for (item in mAnchorPositions) {
                if (item.position <= scrollPos && bestPos <= item.position) {
                    foundEntry = item.entry
                    bestPos = item.position
                }
            }
            var nextPos = -1
            for (item in mAnchorPositions) {
                if (nextPos == -1 || item.position < nextPos) {
                    if (item.position > bestPos) {
                        nextPos = item.position
                    }
                }
            }
            mCurrentTocEntryPosition = bestPos
            mNextTocEntryPosition = nextPos
            if (foundEntry == null) {
                foundEntry = mBook.findTocEntry(mUrl ?: "")
            }
            val changed = (mCurrentTocEntry != foundEntry)
            mCurrentTocEntry = foundEntry
            if (changed) {
                mContentClient.onTocEntryChanged(foundEntry)
            }
        }
    }

    fun hideShowcasedImage() {
        executeJavascript("LithiumJs.hideShowcasedImage()")
    }

    fun restoreShowcasedImage(pictureRestoreCallback: BookView.PictureRestoreCallback?) {
        var script = "LithiumJs.restoreShowcasedImage()"
        if (pictureRestoreCallback != null) {
            mPictureRestoreCallback = pictureRestoreCallback
            script = "LithiumJs.restoreShowcasedImage();LithiumApp.onRestoreShowcasedImageDone();"
        }
        executeJavascript(script)
    }

    fun getViewXScaled(f: Float): Int = (f / mContentScaleX).roundToInt()
    fun getViewYScaled(f: Float): Int = (f / mContentScaleY).roundToInt()
    fun getViewXScaled(i: Int): Int = getViewXScaled(i.toFloat())
    fun getViewYScaled(i: Int): Int = getViewYScaled(i.toFloat())

    fun getPageXScaled(f: Float): Float = f * mContentScaleX

    fun getPageYScaled(f: Float): Float = f * mContentScaleY

    private fun prepareContentStream(inputStream: InputStream?): InputStream? {
        if (inputStream == null) return null
        val sb = StringBuilder()
        try {
            val reader = BufferedReader(InputStreamReader(inputStream))
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                sb.append(line).append("\n")
            }
            val content = sb.toString()
            val headIndex = content.indexOf("<head>")
            val insertIndex = if (headIndex > -1) {
                headIndex + 6
            } else {
                val headTag = content.indexOf("<head")
                val closing = if (headTag > -1) content.indexOf(">", headTag) else -1
                if (closing > -1) closing + 1 else 0
            }
            var scripts = "<script type='text/javascript' src='file:///android_asset/js/lib/rangy-core.js' defer=''></script>" +
                    "<script type='text/javascript' src='file:///android_asset/js/lib/rangy-classapplier.js' defer=''></script>" +
                    "<script type='text/javascript' src='file:///android_asset/js/lib/rangy-highlighter.js' defer=''></script>" +
                    "<script type='text/javascript' src='file:///android_asset/js/lib/rangy-textrange.js' defer=''></script>" +
                    "<script type='text/javascript' src='file:///android_asset/js/lib/webfontloader.js'></script>" +
                    "<script type='text/javascript' src='file:///android_asset/js/epub.js'></script>" +
                    "<script type='text/javascript' src='file:///android_asset/js/annotations.js' defer=''></script>" +
                    "<script type='text/javascript' src='file:///android_asset/js/themes.js'></script>"

            if (mRendition?.layoutStyle == Rendition.LAYOUT_REFLOW) {
                scripts += "<link href='file:///android_asset/css/default.css' rel='stylesheet' type='text/css' data-exclude-from-footnote='true'></link>"
                if (mRendition?.flowStyle == Rendition.FLOW_SCROLLED) {
                    scripts += "<link href='file:///android_asset/css/scrolled.css' rel='stylesheet' type='text/css'></link>"
                }
            }
            if (mJsBridge.isUsingExecQueue) {
                scripts += "<script type='text/javascript' src='file:///android_asset/js/exec-queue.js' defer=''></script>"
            }
            if (Build.VERSION.SDK_INT < 19) {
                scripts += "<script type='text/javascript' src='file:///android_asset/js/lib/fastclick.js'></script><script type='text/javascript'>document.addEventListener('DOMContentLoaded', function() {   FastClick.attach(document.body);});</script>"
            }
            val anchorList = ArrayList<String>()
            val tocs = mBook.tocEntries
            val currentUrl = mUrl ?: ""
            if (tocs != null) {
                for (toc in tocs) {
                    val tocUrl = toc.url
                    if (tocUrl != null && tocUrl.startsWith("$currentUrl#")) {
                        anchorList.add(tocUrl.substring(tocUrl.indexOf("#")))
                    }
                }
            }
            val paperMap = HashMap<String, String>()
            val bookPaperMap = mBook.paperPageMap
            if (bookPaperMap != null) {
                for (num in bookPaperMap.keys) {
                    val anchor = bookPaperMap[num]
                    if (anchor != null && anchor.startsWith("$currentUrl#")) {
                        paperMap[num.toString()] = anchor.substring(anchor.indexOf("#"))
                    }
                }
            }
            var initCode = scripts + "<script type='text/javascript'>" + mJsBridge.setupJs +
                    "LithiumJs.setPageProperties({    layoutStyle: " + mRendition?.layoutStyle +
                    ",    flowStyle: " + mRendition?.flowStyle +
                    ",    tocAnchorList: " + JSONArray(anchorList).toString() +
                    ",    paperPageToAnchorMap: " + JSONObject(paperMap as Map<*, *>).toString() +
                    ",    apiLevel: " + Build.VERSION.SDK_INT + ",});"

            if (mRendition?.layoutStyle == Rendition.LAYOUT_REFLOW) {
                initCode += "document.addEventListener('DOMContentLoaded', function() {   LithiumJs.setMargin($mMargin);   LithiumJs.setFont(" +
                        GSON.toJson(mFont) + ");   " + getThemeSetCode(mTheme) +
                        "   LithiumJs.setLineSpacing($mLineSpacing);   LithiumJs.setTextAlign($mTextAlign);});"
            }
            val fullInjected = "$initCode</script><style type='text/css' id='__LithiumThemeStyle'></style>"
            mDisplaySettingsInjected = true
            return ByteArrayInputStream((content.substring(0, insertIndex) + fullInjected + content.substring(insertIndex)).toByteArray(Charsets.UTF_8))
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    fun getResponseForUrl(url: String): WebResourceResponse? {
        val uri = Uri.parse(url)
        val scheme = uri.scheme
        if (scheme != null && SettingsHtmlActivity.EXTRA_FILE != scheme) {
            return null
        }
        var path = uri.path ?: return null
        if (path.startsWith("/")) {
            path = path.substring(1)
        }
        var inputStream = mBook.getInputStreamForFile(path)
        var mimeType = mBook.getMimeType(path)
        if (mimeType == null) {
            val ext = Utils.getExtensionFromUrl(url)
            if (ext != null) {
                mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            }
        }
        if (path == mUrl) {
            inputStream = prepareContentStream(inputStream)
        }
        return WebResourceResponse(mimeType, "UTF-8", inputStream)
    }

    fun setRendition(rendition: Rendition?) {
        this.mRendition = rendition
    }

    override fun startActionMode(callback: ActionMode.Callback, type: Int): ActionMode {
        super.startActionMode(SelectionActionModeCallbackDummy(callback), type)
        return SelectionActionModeDummy()
    }

    override fun startActionMode(callback: ActionMode.Callback): ActionMode {
        super.startActionMode(SelectionActionModeCallbackDummy(callback))
        return SelectionActionModeDummy()
    }

    override fun destroy() {
        if (mScrollXAnimator.isRunning) {
            mScrollXAnimator.cancel()
        }
        if (mScrollYAnimator.isRunning) {
            mScrollYAnimator.cancel()
        }
        mDestroyed = true
        mHandler.removeCallbacksAndMessages(null)
        if (Build.VERSION.SDK_INT == 16) {
            return
        }
        super.destroy()
    }

    fun setMargin(margin: Int) {
        mMargin = margin
        if (mUrl == null || !mDisplaySettingsInjected) {
            return
        }
        executeJavascript("LithiumJs.setMargin($margin);")
    }

    fun setFont(font: Font?) {
        mFont = font
        if (mUrl == null || !mDisplaySettingsInjected) {
            return
        }
        executeJavascript("LithiumJs.setFont(" + GSON.toJson(font) + ");")
    }

    fun setTheme(theme: Theme?) {
        if (mRendition?.isFixedLayout == true) {
            return
        }
        mTheme = theme
        if (mUrl == null || !mDisplaySettingsInjected) {
            return
        }
        executeJavascript(getThemeSetCode(theme))
    }

    fun setLineSpacing(lineSpacing: Float) {
        mLineSpacing = lineSpacing
        if (mUrl == null || !mDisplaySettingsInjected) {
            return
        }
        executeJavascript("LithiumJs.setLineSpacing($lineSpacing)")
    }

    fun setTextAlign(textAlign: Int) {
        mTextAlign = textAlign
        if (mUrl == null || !mDisplaySettingsInjected) {
            return
        }
        executeJavascript("LithiumJs.setTextAlign($textAlign)")
    }

    private fun getThemeSetCode(theme: Theme?): String {
        return if (theme == null) {
            "LithiumThemes.set(null);"
        } else {
            "LithiumThemes.set(" + GSON.toJson(theme) + ");"
        }
    }

    val supportedFeatures: Int
        get() = if (mRendition?.isFixedLayout == true) 0 else 31

    fun isPositionInView(progress: Float): Boolean {
        if (!mBookReady) {
            return false
        }
        if (mRendition?.layoutStyle != Rendition.LAYOUT_REFLOW) {
            return true
        }
        if (mRendition?.flowStyle == Rendition.FLOW_PAGED) {
            return ((mPageCount - 1) * progress).roundToInt() == mPage
        }
        if (mRendition?.flowStyle == Rendition.FLOW_SCROLLED) {
            val h = height
            val targetY = (computeVerticalScrollRange() - h) * progress
            val curY = scrollY.toFloat()
            return curY >= targetY && curY < targetY + h
        }
        Log.e(TAG, "Unknown flow style: ${mRendition?.flowStyle}")
        return false
    }

    fun jumpToAnnotation(id: Long) {
        if (mBookReady) {
            executeJavascript("LithiumJs.jumpToAnnotation($id)")
            return
        }
        mPendingAnnotation = id
    }

    fun jumpToSearchResult(start: Int, end: Int) {
        if (mBookReady) {
            executeJavascript("LithiumJs.jumpToSearchResult($start,$end)")
            return
        }
        mPendingSearchResultStart = start
        mPendingSearchResultEnd = end
    }

    fun forceScaleUpdate(runnable: Runnable?) {
        mHandler.postDelayed({ setInitialScale(1) }, 20L)
        mHandler.postDelayed({
            setInitialScale(0)
            runnable?.run()
        }, 40L)
    }

    fun handleLinkNavigation(url: String) {
        val uri = Uri.parse(url)
        if (SettingsHtmlActivity.EXTRA_FILE == uri.scheme) {
            val path = uri.path
            if (path == null || path.length <= 1) {
                return
            }
            val fragment = uri.fragment
            val fragStr = if (fragment != null) "#$fragment" else ""
            mContentClient.loadUrl(path.substring(1) + fragStr, true)
            return
        }
        mContentClient.loadExternalUrl(url)
    }

    fun waitForWidthForPageCount(runnable: Runnable, targetPageCount: Int, timeoutMs: Int) {
        val startTime = System.currentTimeMillis()
        val checkRunnable = object : Runnable {
            override fun run() {
                val scrollRange = computeHorizontalScrollRange()
                val calcPages = if (width > 0) scrollRange / width else 0
                if (calcPages == targetPageCount) {
                    runnable.run()
                    return
                }
                if (System.currentTimeMillis() - startTime <= timeoutMs) {
                    mHandler.postDelayed(this, 33L)
                    return
                }
                Log.w(TAG, "waitForWidthForPageCount(): Wait expired. Expected=$targetPageCount, actual=$calcPages, actualWidth=$scrollRange")
                runnable.run()
            }
        }
        checkRunnable.run()
    }

    private inner class Client : WebViewClient() {
        override fun shouldInterceptRequest(view: WebView, url: String): WebResourceResponse? {
            val response = getResponseForUrl(url)
            return response ?: super.shouldInterceptRequest(view, url)
        }

        override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
            if (url == mUrl) {
                return false
            }
            handleLinkNavigation(url)
            return true
        }

        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            if (!request.isForMainFrame) {
                return super.shouldOverrideUrlLoading(view, request.url.toString())
            }
            return super.shouldOverrideUrlLoading(view, request)
        }
    }

    inner class JsInterface {
        @JavascriptInterface
        fun setFixedViewport(width: Int, height: Int) {
            ThreadUtils.runOnMainThread(mHandler) {
                mFixedViewportWidth = width
                mFixedViewportHeight = height
                requestLayout()
                val s = settings
                s.useWideViewPort = true
                s.loadWithOverviewMode = true
                null
            }
        }

        @JavascriptInterface
        fun onBookReady() {
            mHandler.post {
                if (mDestroyed) return@post
                mContentClient.onInitDone()
                Log.d(TAG, "Init done.")
                val doneRunnable = Runnable {
                    if (Build.VERSION.SDK_INT < 23) {
                        if (mRendition?.layoutStyle == Rendition.LAYOUT_FIXED || mRendition?.flowStyle == Rendition.FLOW_SCROLLED) {
                            mHandler.postDelayed(mOnLoadDoneRunnable, 400L)
                        } else {
                            waitForWidthForPageCount(mOnLoadDoneRunnable, mPageCount, HttpStatusCodes.STATUS_CODE_BAD_REQUEST)
                        }
                    } else {
                        postVisualStateCallback(0L, object : VisualStateCallback() {
                            override fun onComplete(requestId: Long) {
                                if (mDestroyed) return
                                mOnLoadDoneRunnable.run()
                            }
                        })
                    }
                }
                if (mRendition?.layoutStyle == Rendition.LAYOUT_FIXED) {
                    forceScaleUpdate(doneRunnable)
                } else {
                    doneRunnable.run()
                }
            }
        }

        @JavascriptInterface
        fun onPagingSetup(f1: Float, f2: Float, count: Int, horizontal: Boolean) {
            mHandler.post {
                if (mDestroyed) return@post
                mPageCount = count
                if (mPage >= mPageCount) {
                    mPage = mPageCount - 1
                }
                mPagedHorizontally = horizontal
                setPage(mPage)
                mContentClient.onReadingProgressChanged(readingProgress, paperPage)
                Log.d(TAG, "Paging setup.")
            }
        }

        @JavascriptInterface
        fun setPage(page: Int) {
            mHandler.post {
                if (mDestroyed) return@post
                this@HtmlContentWebView.setPage(page, false)
            }
        }

        @JavascriptInterface
        fun openFootNote(url: String, str2: String, x: Int, y: Int) {
            mHandler.post {
                mContentClient.showFootNote(url, str2, left + getViewXScaled(x.toFloat()), top + getViewYScaled(y.toFloat()))
            }
        }

        @JavascriptInterface
        fun onTouchUp() {
            mHandler.post {
                mContentClient.onPagePress(left + mLastTouchX, top + mLastTouchY)
            }
        }

        @JavascriptInterface
        fun openLink(url: String) {
            mHandler.post {
                handleLinkNavigation(url)
            }
        }

        @JavascriptInterface
        fun openImage(url: String, x: Float, y: Float, w: Float, h: Float) {
            mHandler.post {
                val path = Uri.parse(url).path
                if (path != null && path.isNotEmpty()) {
                    mPictureRestoreCallback = null
                    mContentClient.showPicture(path.substring(1), left + getViewXScaled(x), top + getViewYScaled(y), getViewXScaled(w), getViewYScaled(h))
                } else {
                    restoreShowcasedImage(null)
                }
            }
        }

        @JavascriptInterface
        fun setAnchorPositions(jsonStr: String?) {
            mHandler.post {
                mAnchorPositions.clear()
                if (jsonStr == null) return@post
                try {
                    val array = JSONArray(jsonStr)
                    for (i in 0 until array.length()) {
                        val itemArray = array.getJSONArray(i)
                        val anchor = itemArray.getString(0)
                        val entry = mBook.findTocEntry((mUrl ?: "") + anchor)
                        val pos = if (mRendition?.flowStyle == Rendition.FLOW_PAGED) {
                            itemArray.getInt(1)
                        } else {
                            getViewYScaled(itemArray.getDouble(1).toFloat())
                        }
                        if (entry != null) {
                            mAnchorPositions.add(AnchorPositionItem(entry, pos))
                        }
                    }
                } catch (e: JSONException) {
                    e.printStackTrace()
                }
            }
        }

        @JavascriptInterface
        fun notifySize(w: Int, h: Int) {
            val scaleX = w.toFloat() / width.toFloat()
            val scaleY = h.toFloat() / height.toFloat()
            val densityW = w * resources.displayMetrics.density
            val densityH = h * resources.displayMetrics.density
            mHandler.post {
                mContentScaleX = scaleX
                mContentScaleY = scaleY
                mDensityFixedWidth = densityW
                mDensityFixedHeight = densityH
            }
        }

        @JavascriptInterface
        fun setPaperPageMap(jsonStr: String) {
            mHandler.post {
                mPaperPagePositionMap.clear()
                try {
                    val jsonObject = JSONObject(jsonStr)
                    val keys = jsonObject.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        var pos = jsonObject.getInt(key)
                        if (mRendition?.flowStyle == Rendition.FLOW_SCROLLED) {
                            pos = getViewYScaled(pos.toFloat())
                        }
                        mPaperPagePositionMap[key.toInt()] = pos
                    }
                } catch (e: JSONException) {
                    e.printStackTrace()
                }
            }
        }

        @JavascriptInterface
        fun onRestoreShowcasedImageDone() {
            mHandler.post {
                val callback = mPictureRestoreCallback ?: return@post
                if (Build.VERSION.SDK_INT < 23) {
                    mHandler.postDelayed({
                        if (mPictureRestoreCallback === callback) {
                            mPictureRestoreCallback?.onRestored()
                        }
                    }, 200L)
                } else {
                    postVisualStateCallback(1L, object : VisualStateCallback() {
                        override fun onComplete(requestId: Long) {
                            if (mPictureRestoreCallback === callback) {
                                mPictureRestoreCallback?.onRestored()
                            }
                        }
                    })
                }
            }
        }
    }

    private class AnchorPositionItem(val entry: TocEntry, val position: Int)

    companion object {
        private val GSON = Gson()
        private const val TAG = "HtmlContentWebView"
    }
}
