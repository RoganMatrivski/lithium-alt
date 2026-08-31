package id.my.rgmtrv.lithium_alt.content

import android.content.Context
import android.widget.FrameLayout
import id.my.rgmtrv.lithium_alt.annotations.AnnotationController
import id.my.rgmtrv.lithium_alt.annotations.AnnotationRenderer
import id.my.rgmtrv.lithium_alt.book.EPubBook
import id.my.rgmtrv.lithium_alt.book.Rendition
import id.my.rgmtrv.lithium_alt.book.TocEntry
import id.my.rgmtrv.lithium_alt.fonts.Font
import id.my.rgmtrv.lithium_alt.themes.Theme

abstract class ContentView(
    @JvmField protected var mContext: Context,
    @JvmField protected var mBook: EPubBook,
    @JvmField protected var mContentClient: ContentClient
) : FrameLayout(mContext) {

    abstract class ContentClient {
        open fun loadExternalUrl(url: String) {}
        open fun loadUrl(url: String, pushBackStack: Boolean) {}
        open fun onInitDone() {}
        open fun onLoadDone() {}
        open fun onPagePress(x: Int, y: Int) {}
        open fun onPositionTouched() {}
        open fun onReadingProgressChanged(progress: Float, paperPage: Int) {}
        open fun onScroll() {}
        open fun onTocEntryChanged(tocEntry: TocEntry?) {}
        open fun showFootNote(url: String, str2: String, x: Int, y: Int) {}
        open fun showPicture(path: String, x: Int, y: Int, width: Int, height: Int) {}
    }

    open fun canOverScroll(): Boolean = true

    open fun createAnnotationRenderer(annotationController: AnnotationController): AnnotationRenderer? = null

    open fun getPage(): Int = 0

    open fun getPageCount(): Int = 1

    open fun getPaperPage(): Int = -1

    open fun getReadingProgress(): Float = 0.0f

    open fun getSupportedFeatures(): Int = 0

    open fun getTitle(): String? = null

    open fun hideShowcasedPicture() {}

    abstract fun init()

    open fun isPositionInView(progress: Float): Boolean = true

    open fun jumpToAnnotation(id: Long) {}

    open fun jumpToSearchResult(start: Int, end: Int) {}

    abstract fun loadUrl(url: String)

    open fun release() {}

    open fun restoreShowcasedPicture(pictureRestoreCallback: BookView.PictureRestoreCallback?) {}

    open fun setFont(font: Font?) {}

    open fun setLineHeight(lineHeight: Float) {}

    open fun setMargin(margin: Int) {}

    open fun setPage(page: Int, smooth: Boolean) {}

    open fun setReadingProgress(progress: Float, smooth: Boolean) {}

    open fun setRendition(rendition: Rendition?) {}

    open fun setTextAlign(align: Int) {}

    open fun setTextSize(textSize: Int) {}

    open fun setTheme(theme: Theme?) {}

    fun supportsFeature(feature: Int): Boolean {
        return (getSupportedFeatures() and feature) == feature
    }
}
