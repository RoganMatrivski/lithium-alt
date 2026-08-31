package id.my.rgmtrv.lithium_alt.content

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import android.view.MotionEvent
import com.google.gson.Gson
import com.google.gson.JsonParser
import id.my.rgmtrv.lithium_alt.R
import id.my.rgmtrv.lithium_alt.annotations.AnnotationController
import id.my.rgmtrv.lithium_alt.annotations.AnnotationRenderer
import id.my.rgmtrv.lithium_alt.book.Book
import id.my.rgmtrv.lithium_alt.book.EPubBook
import id.my.rgmtrv.lithium_alt.book.EPubPageMap
import id.my.rgmtrv.lithium_alt.book.Rendition
import id.my.rgmtrv.lithium_alt.book.SearchResult
import id.my.rgmtrv.lithium_alt.book.TocEntry
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider
import id.my.rgmtrv.lithium_alt.fonts.Font
import id.my.rgmtrv.lithium_alt.themes.Theme
import id.my.rgmtrv.lithium_alt.util.AsyncHelper
import id.my.rgmtrv.lithium_alt.util.Utils
import id.my.rgmtrv.lithium_alt.widget.OverScrollView
import java.io.IOException
import java.io.InputStream
import kotlin.math.roundToInt

class EPubBookView(
    context: Context,
    bookId: Long,
    book: Book,
    callbacks: Callbacks
) : BookView(context, bookId, book, callbacks),
    OverScrollView.Delegate,
    BookView.FootNoteProvider {

    private var mAnnotationController: AnnotationController? = null
    private val mAsync: AsyncHelper = AsyncHelper()
    private val mBook: EPubBook = book as EPubBook
    private val mContentClient: ContentView.ContentClient = EPubContentClient()
    private var mContentView: ContentView? = null
    private val mContext: Context = context
    private var mCvLastTouchX = 0
    private var mCvLastTouchY = 0
    private var mFlow = 0
    private var mFont: Font? = null
    private var mInitialContentViewLoaded = false
    private var mIsLoading = false
    private var mLineHeight = 0f
    private var mLoadAborted = false
    private var mLoadStartTime = 0L
    private var mMargin = 0
    private val mOverScrollView: OverScrollView
    private var mPageMap: EPubPageMap? = null
    private var mRefreshing = false
    private var mRendition: Rendition? = null
    private var mTextAlign = 0
    private var mTextSize = 100
    private var mTheme: Theme? = null
    private var mUrl: String? = null

    init {
        setFeatures(31)
        mOverScrollView = OverScrollView(context, null)
        mOverScrollView.setDelegate(this)
        addView(mOverScrollView)
        loadPageMap(bookId, book)
    }

    private fun loadPageMap(bookId: Long, book: Book) {
        mAsync.run(
            PageMapLoadTask(DatabaseProvider.getDatabase(mContext), bookId, book),
            AsyncHelper.OnDone { obj ->
                val pageMap = obj as? EPubPageMap
                if (pageMap == null) {
                    mLoadAborted = true
                    mCallbacks.onLoadFailed()
                } else {
                    mPageMap = pageMap
                    if (mInitialContentViewLoaded) {
                        doLoadDone()
                    }
                }
            }
        )
    }

    fun loadUrl(url: String, pushBackStack: Boolean) {
        mOverScrollView.cancel()
        val normalized = Utils.normalizePath(url)
        val stripped = Utils.stripHashFromUrl(normalized)
        if (mContentView != null) {
            if (pushBackStack) {
                mCallbacks.pushBackStack()
            }
            if (stripped == mUrl && !mRefreshing) {
                mContentView?.loadUrl(normalized)
                return
            }
        }
        mRendition = createRendition(stripped, null)
        val curContentView = mContentView
        if (curContentView != null) {
            mOverScrollView.removeView(curContentView)
            curContentView.release()
        }
        if (mBook.containsFile(stripped)) {
            val mimeType = mBook.getMimeType(stripped)
            if (mimeType != null) {
                mContentView = createViewForMimeType(mimeType)
            } else {
                val ext = Utils.getExtensionFromUrl(stripped) ?: "html"
                mContentView = createViewForMimeType(guessMimeFromExtension(ext))
            }
            if (mContentView == null) {
                mContentView = ErrorContentView(mContext, mBook, mContentClient, R.layout.error_unsupported_content_view)
            }
        } else {
            mContentView = ErrorContentView(mContext, mBook, mContentClient, R.layout.error_missing_content_view)
        }
        val cv = mContentView!!
        cv.setOnTouchListener { _, motionEvent ->
            if (motionEvent.action == MotionEvent.ACTION_DOWN) {
                mCvLastTouchX = motionEvent.x.toInt()
                mCvLastTouchY = motionEvent.y.toInt()
            }
            false
        }
        cv.setOnClickListener {
            mCallbacks.onPagePress(mCvLastTouchX, mCvLastTouchY)
        }
        cv.isSoundEffectsEnabled = false
        mOverScrollView.addView(cv)
        cv.init()
        cv.setRendition(mRendition)
        setFeatures(cv.getSupportedFeatures())
        if (cv.supportsFeature(FEATURE_CUSTOM_TEXT_SIZE)) {
            cv.setTextSize(mTextSize)
        }
        cv.setMargin(mMargin)
        if (mRendition?.isFixedLayout != true) {
            cv.setTheme(mTheme)
        }
        var tocEntry = mBook.findTocEntry(normalized)
        if (tocEntry == null) {
            tocEntry = mBook.findTocEntry(stripped)
        }
        mCallbacks.onTocEntryChanged(tocEntry)
        mUrl = stripped
        mLoadStartTime = System.currentTimeMillis()
        mIsLoading = true
        Log.d(TAG, "Begin loading $stripped ($normalized)")
        mCallbacks.onLoadStart(mRefreshing)
        mCallbacks.onFeaturesChanged()
        mRefreshing = false
        cv.loadUrl(normalized)
    }

    private fun createViewForMimeType(mimeType: String?): ContentView? {
        if (mimeType == null) return null
        return when (mimeType) {
            "image/jpeg", "image/bmp", "image/png" -> BitmapContentView(mContext, mBook, mContentClient)
            "text/html", "application/xhtml+xml" -> HtmlContentView(mContext, mBook, mContentClient)
            else -> null
        }
    }

    private fun createRendition(url: String, rendition: Rendition?): Rendition {
        val r = Rendition(Rendition.LAYOUT_REFLOW, Rendition.FLOW_PAGED)
        val baseRendition = rendition ?: mBook.getItemRendition(url)
        r.extend(baseRendition)
        when (mFlow) {
            1 -> r.extend(Rendition.withFlowStyle(Rendition.FLOW_PAGED))
            2 -> r.extend(Rendition.withFlowStyle(Rendition.FLOW_SCROLLED))
        }
        return r
    }

    override fun getPosition(): String {
        val posObj = PositionObject(
            url = mUrl,
            position = mContentView?.getReadingProgress() ?: 0.0f
        )
        return Gson().toJson(posObj)
    }

    override fun setPosition(position: String?) {
        if (position == null) {
            loadUrl(mBook.nextSpineItem(null) ?: "", false)
            return
        }
        val posObj = Gson().fromJson(position, PositionObject::class.java)
        loadUrl(posObj.url ?: "", false)
        mContentView?.setReadingProgress(posObj.position, false)
        mCallbacks.onReadingProgressChanged()
    }

    override fun isAtPosition(position: String): Boolean {
        val cv = mContentView ?: return false
        val posObj = Gson().fromJson(position, PositionObject::class.java)
        return posObj.url == mUrl && cv.isPositionInView(posObj.position)
    }

    override fun getContextString(): String? = mUrl

    override fun restorePictureShowcase(pictureRestoreCallback: BookView.PictureRestoreCallback?) {
        mContentView?.restoreShowcasedPicture(pictureRestoreCallback)
    }

    override fun createAnnotationRenderer(annotationController: AnnotationController): AnnotationRenderer? {
        mAnnotationController = annotationController
        return mContentView?.createAnnotationRenderer(annotationController)
    }

    override fun setTextSize(textSize: Int) {
        mTextSize = textSize
        mContentView?.setTextSize(textSize)
    }

    override fun setMargin(margin: Int) {
        mMargin = margin
        mContentView?.setMargin(margin)
    }

    override fun setFont(font: Font?) {
        mFont = font
        mContentView?.setFont(font)
    }

    override fun setTheme(theme: Theme?) {
        mTheme = theme
        mContentView?.setTheme(theme)
    }

    override fun setLineSpacing(lineSpacing: Float) {
        mLineHeight = lineSpacing
        mContentView?.setLineHeight(lineSpacing)
    }

    override fun setTextAlign(align: Int) {
        mTextAlign = align
        mContentView?.setTextAlign(align)
    }

    override fun canOverScroll(direction: Int): Boolean {
        val cv = mContentView
        if (cv == null || mIsLoading || !cv.canOverScroll() || (mAnnotationController?.isBusy() == true)) {
            return false
        }
        return if (direction == -1) {
            mBook.previousSpineItem(mUrl) != null
        } else {
            mBook.nextSpineItem(mUrl) != null
        }
    }

    override fun onOverScroll(direction: Int) {
        val targetSpine: String?
        val progress: Float
        if (direction == -1) {
            targetSpine = mBook.previousSpineItem(mUrl)
            progress = 1.0f
        } else {
            targetSpine = mBook.nextSpineItem(mUrl)
            progress = 0.0f
        }
        if (targetSpine != null) {
            loadUrl(targetSpine, false)
            mContentView?.setReadingProgress(progress, false)
            mCallbacks.onReadingProgressChanged()
            mCallbacks.onPositionTouched()
        }
    }

    override fun isFixedLayout(): Boolean {
        return mRendition?.isFixedLayout == true
    }

    override fun getPage(): Int {
        val pageMap = mPageMap ?: return 0
        val item = pageMap.items[mUrl] ?: return -1
        val progress = mContentView?.getReadingProgress() ?: 0.0f
        return item.pageStart + ((item.pageCount - 1) * progress).roundToInt()
    }

    override fun getPageCount(): Int {
        return mPageMap?.totalPageCount ?: 1
    }

    override fun setPage(page: Int, smooth: Boolean) {
        val pageMap = mPageMap ?: return
        var targetUrl: String? = null
        var progress = 0.0f
        for (key in pageMap.items.keys) {
            val item = pageMap.items[key] ?: continue
            if (page >= item.pageStart && page - item.pageStart < item.pageCount) {
                if (item.pageCount <= 0) {
                    break
                }
                progress = (page - item.pageStart).toFloat() / (item.pageCount - 1).toFloat()
                targetUrl = key
                break
            }
        }
        if (targetUrl != null) {
            loadUrl(targetUrl, false)
            mContentView?.setReadingProgress(progress, false)
        }
    }

    override fun getLegacyPage(): Int {
        if (mIsLoading) {
            return -1
        }
        return mContentView?.getPage() ?: 0
    }

    override fun getLegacyPageCount(): Int {
        return mContentView?.getPageCount() ?: 0
    }

    override fun setLegacyPage(page: Int, smooth: Boolean) {
        mContentView?.setPage(page, smooth)
    }

    override fun advancePage(direction: Int) {
        val cv = mContentView
        if (cv == null || mIsLoading) {
            return
        }
        val curPage = cv.getPage()
        val boundary = if (direction > 0) cv.getPageCount() - 1 else 0
        if (curPage != boundary) {
            cv.setPage(curPage + direction, true)
            return
        }
        if (cv.canOverScroll()) {
            if (direction == -1 && mBook.previousSpineItem(mUrl) != null) {
                mOverScrollView.doOverScroll(-1)
            } else if (direction == 1 && mBook.nextSpineItem(mUrl) != null) {
                mOverScrollView.doOverScroll(1)
            }
        }
    }

    override fun getPaperPage(): Int {
        return mContentView?.getPaperPage() ?: -1
    }

    override fun getFlow(): Int {
        return if (mRendition?.flowStyle != Rendition.FLOW_SCROLLED) FLOW_PAGING else FLOW_SCROLLING
    }

    override fun setPreferredFlow(flow: Int) {
        mFlow = flow
        val cv = mContentView
        val url = mUrl
        if (cv != null && url != null) {
            val progress = cv.getReadingProgress()
            mRefreshing = true
            loadUrl(url, false)
            mContentView?.setReadingProgress(progress, false)
        }
    }

    override fun setScrollPosition(progress: Float, smooth: Boolean) {
        mContentView?.setReadingProgress(progress, smooth)
    }

    override fun getScrollPosition(): Float {
        return mContentView?.getReadingProgress() ?: 0.0f
    }

    override fun setNonContentBackgroundColor(color: Int) {
        mOverScrollView.setBackgroundColor(color)
    }

    override fun jumpToToc(url: String) {
        loadUrl(url, true)
        mCallbacks.onReadingProgressChanged()
        mCallbacks.onPositionTouched()
    }

    override fun jumpToPaperPage(pageNumber: Int) {
        val paperPageMap = mBook.paperPageMap
        if (paperPageMap == null || !paperPageMap.containsKey(pageNumber)) {
            Log.e(TAG, "jumpToPaperPage called with invalid page number: $pageNumber")
            return
        }
        val url = paperPageMap[pageNumber]
        if (url != null) {
            loadUrl(url, true)
            mCallbacks.onReadingProgressChanged()
            mCallbacks.onPositionTouched()
        }
    }

    override fun jumpToAnnotation(id: Long, url: String, str2: String) {
        if (url != mUrl) {
            loadUrl(url, false)
        }
        mContentView?.jumpToAnnotation(id)
    }

    override fun jumpToSearchResult(searchResult: SearchResult) {
        if (searchResult.type == SearchResult.TYPE_TOC_ENTRY) {
            val pos = searchResult.position ?: return
            loadUrl(pos, false)
            return
        }
        val pos = searchResult.position ?: return
        val jsonObject = JsonParser().parse(pos).asJsonObject
        val filename = jsonObject.get("filename").asString
        val start = jsonObject.get("start").asInt
        val end = jsonObject.get("end").asInt
        if (filename != mUrl) {
            loadUrl(filename, false)
        }
        mContentView?.jumpToSearchResult(start, end)
    }

    override fun release() {
        mOverScrollView.cancel()
        if (mContentView != null) {
            mOverScrollView.removeAllViews()
            mContentView?.release()
        }
        mAsync.release()
    }

    override fun getTitle(): String? {
        return mContentView?.getTitle()
    }

    override val footNoteBaseUrl: String?
        get() = "file:///$mUrl"

    override fun getFootNoteResource(path: String): InputStream? {
        return mBook.getInputStreamForFile(path)
    }

    override fun getFootNoteResourceMimeType(path: String): String? {
        return mBook.getMimeType(path)
    }

    override fun onFootNoteNavigation(url: String) {
        var u = url
        if (u.startsWith("file:///")) {
            u = u.substring(8)
        }
        loadUrl(u, true)
    }

    fun doLoadDone() {
        mIsLoading = false
        mOverScrollView.setVerticalRestricted(getFlow() == FLOW_SCROLLING)
        mCallbacks.onLoadDone()
    }

    private inner class EPubContentClient : ContentView.ContentClient() {
        override fun showFootNote(url: String, str2: String, x: Int, y: Int) {
            mCallbacks.showFootNote(url, str2, x, y)
        }

        override fun showPicture(path: String, x: Int, y: Int, width: Int, height: Int) {
            val stream = mBook.getInputStreamForFile(path) ?: return
            mAsync.run(
                PictureLoadTask(stream),
                AsyncHelper.OnDone { obj ->
                    val bitmap = obj as? Bitmap
                    if (bitmap != null) {
                        mContentView?.hideShowcasedPicture()
                        mCallbacks.showPicture(bitmap, x, y, width, height)
                    } else {
                        Log.e(TAG, "Failed to decode photo $path")
                    }
                }
            )
        }

        override fun loadUrl(url: String, pushBackStack: Boolean) {
            this@EPubBookView.loadUrl(url, pushBackStack)
        }

        override fun loadExternalUrl(url: String) {
            mCallbacks.loadExternalUrl(url)
        }

        override fun onInitDone() {
            mCallbacks.onInitDone()
        }

        override fun onLoadDone() {
            if (mLoadAborted) return
            mInitialContentViewLoaded = true
            if (mPageMap != null) {
                doLoadDone()
            }
        }

        override fun onReadingProgressChanged(progress: Float, paperPage: Int) {
            mCallbacks.onReadingProgressChanged()
        }

        override fun onPositionTouched() {
            mCallbacks.onPositionTouched()
        }

        override fun onTocEntryChanged(tocEntry: TocEntry?) {
            mCallbacks.onTocEntryChanged(tocEntry)
        }

        override fun onPagePress(x: Int, y: Int) {
            mCallbacks.onPagePress(x, y)
        }

        override fun onScroll() {
            mCallbacks.onScroll()
        }
    }

    private data class PositionObject(
        var position: Float = 0f,
        var url: String? = null
    )

    private class PictureLoadTask(private val mIs: InputStream) : AsyncHelper.Task<Bitmap>() {
        override fun run(): Bitmap? {
            return try {
                BitmapFactory.decodeStream(mIs)
            } finally {
                try {
                    mIs.close()
                } catch (e: IOException) {
                    e.printStackTrace()
                }
            }
        }
    }

    private class PageMapLoadTask(
        private val mDatabase: SQLiteDatabase?,
        private val mBookId: Long,
        private val mBook: Book
    ) : AsyncHelper.Task<EPubPageMap>() {
        override fun run(): EPubPageMap? {
            val db = mDatabase ?: return null
            var fromCache = EPubPageMap.readFromCache(mBookId, db)
            if (fromCache == null) {
                fromCache = EPubPageMap.generate(mBook as EPubBook)
                if (fromCache == null) {
                    return null
                }
                EPubPageMap.writeToCache(fromCache, mBookId, db)
            }
            return fromCache
        }
    }

    companion object {
        private const val TAG = "EPubBookView"

        @JvmStatic
        fun guessMimeFromExtension(ext: String): String? {
            return when (ext.lowercase()) {
                "bmp" -> "image/bmp"
                "htm", "xml", "html", "xhtml" -> "application/xhtml+xml"
                "jpg", "jpeg" -> "image/jpeg"
                "png" -> "image/png"
                else -> null
            }
        }

        @JvmStatic
        fun convertOldPosition(url: String, progress: Float): String {
            return Gson().toJson(PositionObject(progress, url))
        }
    }
}
