package id.my.rgmtrv.lithium_alt.content

import android.content.Context
import android.view.Gravity
import android.widget.FrameLayout
import id.my.rgmtrv.lithium_alt.annotations.AnnotationController
import id.my.rgmtrv.lithium_alt.annotations.AnnotationRenderer
import id.my.rgmtrv.lithium_alt.annotations.HtmlAnnotationRenderer
import id.my.rgmtrv.lithium_alt.book.EPubBook
import id.my.rgmtrv.lithium_alt.book.Rendition
import id.my.rgmtrv.lithium_alt.fonts.Font
import id.my.rgmtrv.lithium_alt.themes.Theme

class HtmlContentView(
    context: Context,
    ePubBook: EPubBook,
    contentClient: ContentClient
) : ContentView(context, ePubBook, contentClient) {

    private var mContentWebView: HtmlContentWebView? = null

    override fun canOverScroll(): Boolean = true

    override fun getSupportedFeatures(): Int {
        return mContentWebView?.supportedFeatures ?: 0
    }

    override fun init() {
        val webView = HtmlContentWebView(mContext, mContentClient, mBook)
        mContentWebView = webView
        webView.clearCache(false)
        val params = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT).apply {
            gravity = Gravity.CENTER
        }
        addView(mContentWebView, params)
    }

    override fun release() {
        mContentWebView?.destroy()
    }

    override fun loadUrl(url: String) {
        mContentWebView?.loadUrl(url)
    }

    override fun setPage(page: Int, smooth: Boolean) {
        mContentWebView?.setPage(page, smooth)
    }

    override fun getPage(): Int {
        return mContentWebView?.page ?: 0
    }

    override fun getPageCount(): Int {
        return mContentWebView?.pageCount ?: 1
    }

    override fun getPaperPage(): Int {
        return mContentWebView?.paperPage ?: -1
    }

    override fun setReadingProgress(progress: Float, smooth: Boolean) {
        mContentWebView?.setReadingProgress(progress, smooth)
    }

    override fun getReadingProgress(): Float {
        return mContentWebView?.readingProgress ?: 0.0f
    }

    override fun hideShowcasedPicture() {
        mContentWebView?.hideShowcasedImage()
    }

    override fun restoreShowcasedPicture(pictureRestoreCallback: BookView.PictureRestoreCallback?) {
        mContentWebView?.restoreShowcasedImage(pictureRestoreCallback)
    }

    override fun setTextSize(textSize: Int) {
        mContentWebView?.setTextSize(textSize)
    }

    override fun setMargin(margin: Int) {
        mContentWebView?.setMargin(margin)
    }

    override fun setFont(font: Font?) {
        mContentWebView?.setFont(font)
    }

    override fun setTheme(theme: Theme?) {
        mContentWebView?.setTheme(theme)
    }

    override fun setLineHeight(lineHeight: Float) {
        mContentWebView?.setLineSpacing(lineHeight)
    }

    override fun setTextAlign(align: Int) {
        mContentWebView?.setTextAlign(align)
    }

    override fun setRendition(rendition: Rendition?) {
        mContentWebView?.setRendition(rendition)
    }

    override fun canScrollHorizontally(direction: Int): Boolean {
        return mContentWebView?.canScrollHorizontally(direction) ?: false
    }

    override fun canScrollVertically(direction: Int): Boolean {
        return mContentWebView?.canScrollVertically(direction) ?: false
    }

    override fun isPositionInView(progress: Float): Boolean {
        return mContentWebView?.isPositionInView(progress) ?: false
    }

    override fun jumpToAnnotation(id: Long) {
        mContentWebView?.jumpToAnnotation(id)
    }

    override fun jumpToSearchResult(start: Int, end: Int) {
        mContentWebView?.jumpToSearchResult(start, end)
    }

    override fun getTitle(): String? {
        val title = mContentWebView?.title
        if (title == null || "about:blank" == title) {
            return null
        }
        return title
    }

    override fun createAnnotationRenderer(annotationController: AnnotationController): AnnotationRenderer? {
        val webView = mContentWebView ?: return null
        return HtmlAnnotationRenderer(annotationController, webView)
    }
}
