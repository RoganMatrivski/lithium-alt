package id.my.rgmtrv.lithium_alt.content

import android.content.Context
import android.graphics.Bitmap
import android.widget.FrameLayout
import id.my.rgmtrv.lithium_alt.annotations.AnnotationController
import id.my.rgmtrv.lithium_alt.annotations.AnnotationRenderer
import id.my.rgmtrv.lithium_alt.book.Book
import id.my.rgmtrv.lithium_alt.book.SearchResult
import id.my.rgmtrv.lithium_alt.book.TocEntry
import id.my.rgmtrv.lithium_alt.fonts.Font
import id.my.rgmtrv.lithium_alt.themes.Theme
import java.io.InputStream

abstract class BookView(
    context: Context,
    bookId: Long,
    book: Book,
    @JvmField protected var mCallbacks: Callbacks
) : FrameLayout(context) {

    private var mFeatures: Int = 0

    abstract class Callbacks {
        open fun loadExternalUrl(url: String) {}
        open fun onFeaturesChanged() {}
        open fun onInitDone() {}
        open fun onLoadDone() {}
        open fun onLoadFailed() {}
        open fun onLoadStart(refreshing: Boolean) {}
        open fun onPagePress(x: Int, y: Int) {}
        open fun onPositionTouched() {}
        open fun onReadingProgressChanged() {}
        open fun onScroll() {}
        open fun onTocEntryChanged(tocEntry: TocEntry?) {}
        open fun pushBackStack() {}
        open fun showFootNote(url: String, str2: String, x: Int, y: Int) {}
        open fun showPicture(bitmap: Bitmap, x: Int, y: Int, width: Int, height: Int) {}
    }

    interface FootNoteProvider {
        val footNoteBaseUrl: String?
        fun getFootNoteResource(path: String): InputStream?
        fun getFootNoteResourceMimeType(path: String): String?
        fun onFootNoteNavigation(url: String)
    }

    fun interface PictureRestoreCallback {
        fun onRestored()
    }

    annotation class TextAlign

    open fun advancePage(direction: Int) {}

    open fun createAnnotationRenderer(annotationController: AnnotationController): AnnotationRenderer? = null

    open fun getContextString(): String? = null

    open fun getFlow(): Int = FLOW_PAGING

    open fun getPage(): Int = 0

    open fun getPageCount(): Int = 0

    open fun getPaperPage(): Int = PAPER_PAGE_UNKNOWN

    abstract fun getPosition(): String

    open fun getScrollPosition(): Float = 0.0f

    open fun getTitle(): String? = null

    abstract fun isAtPosition(position: String): Boolean

    open fun isFixedLayout(): Boolean = false

    open fun jumpToAnnotation(id: Long, url: String, str2: String) {}

    open fun jumpToPaperPage(pageNumber: Int) {}

    open fun jumpToSearchResult(searchResult: SearchResult) {}

    open fun jumpToToc(url: String) {}

    open fun release() {}

    open fun restorePictureShowcase(pictureRestoreCallback: PictureRestoreCallback?) {}

    open fun setFont(font: Font?) {}

    open fun setLineSpacing(lineSpacing: Float) {}

    open fun setMargin(margin: Int) {}

    open fun setNonContentBackgroundColor(color: Int) {}

    open fun setPage(page: Int, smooth: Boolean) {}

    abstract fun setPosition(position: String?)

    open fun setPreferredFlow(flow: Int) {}

    open fun setScrollPosition(progress: Float, smooth: Boolean) {}

    open fun setTextAlign(align: Int) {}

    open fun setTextSize(textSize: Int) {}

    open fun setTheme(theme: Theme?) {}

    open fun setLegacyPage(page: Int, smooth: Boolean) {
        setPage(page, smooth)
    }

    open fun getLegacyPage(): Int = getPage()

    open fun getLegacyPageCount(): Int = getPageCount()


    protected fun setFeatures(features: Int) {
        this.mFeatures = features
    }

    fun getFeatures(): Int = this.mFeatures

    fun supportsFeature(feature: Int): Boolean = (feature and this.mFeatures) > 0

    companion object {
        const val FEATURE_CUSTOM_LINE_SPACING = 8
        const val FEATURE_CUSTOM_MARGIN = 2
        const val FEATURE_CUSTOM_TEXT_SIZE = 1
        const val FEATURE_FONTS = 4
        const val FEATURE_TEXT_ALIGN = 16
        const val FLOW_AUTO = 0
        const val FLOW_PAGING = 1
        const val FLOW_SCROLLING = 2
        const val PAGE_UNKNOWN = -1
        const val PAPER_PAGE_UNKNOWN = -1
        const val TEXT_ALIGN_DEFAULT = 0
        const val TEXT_ALIGN_JUSTIFY = 2
        const val TEXT_ALIGN_START = 1
    }
}
