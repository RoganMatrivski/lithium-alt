package id.my.rgmtrv.lithium_alt.book

import android.content.Context
import android.graphics.Bitmap
import id.my.rgmtrv.lithium_alt.exceptions.BookLoadException
import id.my.rgmtrv.lithium_alt.exceptions.UnsupportedBookException
import id.my.rgmtrv.lithium_alt.util.Utils

abstract class Book {
    abstract fun close()
    abstract fun findTocEntry(url: String): TocEntry?
    abstract fun getCoverBitmap(context: Context): Bitmap?
    abstract val creator: String?
    abstract val language: String?
    abstract val pageDirection: Int
    abstract val paperPages: Set<Int>
    abstract val searchProvider: SearchProvider
    abstract val title: String?
    abstract val tocEntries: List<TocEntry>?

    @Throws(BookLoadException::class)
    protected abstract fun load(pathOrUri: String)

    protected fun scaleToThumbnail(context: Context, bitmap: Bitmap): Bitmap {
        var scaledWidth: Int
        var scaledHeight: Int
        val width = bitmap.width
        val height = bitmap.height
        val targetSize = Utils.dpToPx(context, THUMBNAIL_SIZE)
        if (width > height) {
            scaledHeight = ((height.toFloat() / width) * targetSize).toInt()
            scaledWidth = targetSize
        } else {
            scaledWidth = ((width.toFloat() / height) * targetSize).toInt()
            scaledHeight = targetSize
        }
        if (scaledWidth == 0 || scaledHeight == 0) {
            return bitmap
        }
        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, scaledWidth, scaledHeight, true)
        if (scaledBitmap != bitmap) {
            bitmap.recycle()
        }
        return scaledBitmap
    }

    val maxPaperPage: Int
        get() {
            var max = 0
            for (page in paperPages) {
                if (page > max) {
                    max = page
                }
            }
            return max
        }

    companion object {
        const val DIRECTION_LTR = 0
        const val DIRECTION_RTL = 1
        const val THUMBNAIL_SIZE = 320

        @JvmStatic
        @Throws(BookLoadException::class)
        fun create(pathOrUri: String): Book {
            if (pathOrUri.startsWith("content://") || pathOrUri.startsWith("s3://") || pathOrUri.startsWith("webdav://") || pathOrUri.lowercase().endsWith(".epub")) {
                val book = EPubBook()
                book.load(pathOrUri)
                return book
            }
            val lastDot = pathOrUri.lastIndexOf(".")
            val ext = if (lastDot >= 0) pathOrUri.substring(lastDot + 1).lowercase() else ""
            throw UnsupportedBookException("$ext is unsupported.")
        }
    }
}
