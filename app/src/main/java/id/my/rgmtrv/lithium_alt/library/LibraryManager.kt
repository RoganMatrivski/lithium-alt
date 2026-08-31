package id.my.rgmtrv.lithium_alt.library

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.util.Log
import androidx.palette.graphics.Palette
import id.my.rgmtrv.lithium_alt.book.Book
import id.my.rgmtrv.lithium_alt.book.EPubBook
import id.my.rgmtrv.lithium_alt.book.EPubPageMap
import id.my.rgmtrv.lithium_alt.db.BooksTable
import id.my.rgmtrv.lithium_alt.db.ScanFailuresTable
import id.my.rgmtrv.lithium_alt.exceptions.BookLoadException
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

class LibraryManager(private val mContext: Context, private val mDb: SQLiteDatabase) {

    @JvmOverloads
    fun scanBook(filePath: String, flags: Int, hash: String, groupAddedDate: Long): ScanResult {
        return scanBook(filePath, null, flags, hash, groupAddedDate)
    }

    fun scanBook(filePath: String, folder: String?, flags: Int, hash: String, groupAddedDate: Long): ScanResult {
        val resolvedFolder = folder ?: if (filePath.contains("/")) filePath.substring(0, filePath.lastIndexOf("/")) else filePath
        val result = scanBookInternal(filePath, resolvedFolder, flags, hash, groupAddedDate)
        if (result.exception != null && result.exception !is DatabaseError) {
            reportScanFailed(filePath)
        } else {
            clearScanFailure(filePath)
        }
        return result
    }

    private fun scanBookInternal(filePath: String, folder: String?, flags: Int, hash: String, groupAddedDate: Long): ScanResult {
        return try {
            val book = Book.create(filePath)
            val coverBitmap = book.getCoverBitmap(mContext)
            val currentTimeMillis = System.currentTimeMillis()
            val contentValues = ContentValues().apply {
                put("file_path", filePath)
                put("folder", folder ?: if (filePath.contains("/")) filePath.substring(0, filePath.lastIndexOf("/")) else filePath)
                put(BooksTable.COLUMN_TITLE, book.title)
                put(BooksTable.COLUMN_CREATOR, book.creator)
                if (coverBitmap != null) {
                    val newCoverPath = getNewCoverPath(hash)
                    saveBitmapToPath(coverBitmap, newCoverPath)
                    put(BooksTable.COLUMN_COVER, newCoverPath)
                    put(BooksTable.COLUMN_COVER_BACKGROUND, getCoverBackgroundColor(coverBitmap))
                    coverBitmap.recycle()
                } else {
                    put(BooksTable.COLUMN_COVER_BACKGROUND, 0)
                }
                put("added_date", currentTimeMillis)
                put(BooksTable.COLUMN_GROUP_ADDED_DATE, groupAddedDate)
                put(BooksTable.COLUMN_COPIED, (flags and FLAG_COPIED) > 0)
                put(BooksTable.COLUMN_HASH, hash)
            }

            val pageMap = if (book is EPubBook) {
                val generated = EPubPageMap.generate(book)
                if (generated == null) {
                    Log.e(TAG, "Page map generation failed!")
                    book.close()
                    return ScanResult(PageMapGenerationFailedException())
                }
                generated
            } else {
                null
            }

            book.close()
            val rowId = mDb.insert(BooksTable.TABLE_NAME, null, contentValues)
            if (rowId > -1 && pageMap != null) {
                EPubPageMap.writeToCache(pageMap, rowId, mDb)
            }
            if (rowId == -1L) {
                ScanResult(DatabaseError())
            } else {
                ScanResult(rowId)
            }
        } catch (e: BookLoadException) {
            e.printStackTrace()
            ScanResult(e)
        }
    }

    fun updateBookCover(filePath: String, hash: String) {
        try {
            val coverBitmap = Book.create(filePath).getCoverBitmap(mContext)
            var newCoverPath: String? = null
            if (coverBitmap != null) {
                newCoverPath = getNewCoverPath(hash)
                saveBitmapToPath(coverBitmap, newCoverPath)
            }
            val contentValues = ContentValues().apply {
                put(BooksTable.COLUMN_COVER, newCoverPath)
                put(BooksTable.COLUMN_COVER_BACKGROUND, if (coverBitmap != null) getCoverBackgroundColor(coverBitmap) else 0)
            }
            mDb.update(BooksTable.TABLE_NAME, contentValues, "file_path=?", arrayOf(filePath))
            coverBitmap?.recycle()
        } catch (e: BookLoadException) {
            e.printStackTrace()
        }
    }

    private fun getCoverBackgroundColor(bitmap: Bitmap): Int {
        val palette = Palette.from(bitmap).generate()
        val darkVibrantColor = palette.getDarkVibrantColor(0)
        return if (darkVibrantColor == 0) palette.getDarkMutedColor(0) else darkVibrantColor
    }

    val scanFailureRetryMap: MutableMap<String, Boolean>
        get() {
            val map = HashMap<String, Boolean>()
            mDb.query(
                ScanFailuresTable.TABLE_NAME,
                arrayOf("file_path", ScanFailuresTable.COLUMN_LAST_ATTEMPT_VER),
                null, null, null, null, null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    map[cursor.getString(0)] = cursor.getInt(1) < 93
                }
            }
            return map
        }

    fun reportScanFailed(filePath: String) {
        mDb.query(
            ScanFailuresTable.TABLE_NAME,
            arrayOf("_id"),
            "file_path=?",
            arrayOf(filePath),
            null, null, null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                val contentValues = ContentValues().apply {
                    put(ScanFailuresTable.COLUMN_LAST_ATTEMPT_VER, 93)
                }
                mDb.update(ScanFailuresTable.TABLE_NAME, contentValues, "_id=?", arrayOf(cursor.getLong(0).toString()))
            } else {
                val contentValues = ContentValues().apply {
                    put("file_path", filePath)
                    put(ScanFailuresTable.COLUMN_LAST_ATTEMPT_VER, 93)
                }
                mDb.insert(ScanFailuresTable.TABLE_NAME, null, contentValues)
            }
        }
    }

    fun clearScanFailure(filePath: String) {
        mDb.delete(ScanFailuresTable.TABLE_NAME, "file_path=?", arrayOf(filePath))
    }

    private fun getNewCoverPath(hash: String): String {
        val suffix = "${UUID.randomUUID()}.${System.currentTimeMillis()}"
        return File(mContext.filesDir, "${hash}_$suffix.jpg").absolutePath
    }

    private fun saveBitmapToPath(bitmap: Bitmap, path: String): Boolean {
        return try {
            FileOutputStream(path).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }
            true
        } catch (e: IOException) {
            e.printStackTrace()
            false
        }
    }

    class ScanResult {
        @JvmField var exception: BookLoadException? = null
        @JvmField var id: Long = 0

        constructor(id: Long) {
            this.id = id
        }

        constructor(exception: BookLoadException?) {
            this.exception = exception
        }
    }

    private class DatabaseError : BookLoadException()

    private class PageMapGenerationFailedException : BookLoadException()

    companion object {
        const val FLAG_COPIED = 1
        private const val TAG = "LibraryManager"
    }
}
