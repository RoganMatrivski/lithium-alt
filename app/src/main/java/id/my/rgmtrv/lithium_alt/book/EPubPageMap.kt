package id.my.rgmtrv.lithium_alt.book

import android.content.ContentValues
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import id.my.rgmtrv.lithium_alt.db.EPubPageMapTable
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.Serializable
import java.util.HashMap
import kotlin.math.ceil

class EPubPageMap : Serializable {
    @JvmField var items: MutableMap<String, Item> = HashMap()
    @JvmField var totalPageCount: Int = 0

    class Item : Serializable {
        @JvmField var pageCount: Int = 0
        @JvmField var pageStart: Int = 0
    }

    companion object {
        private const val CHARACTERS_PER_PAGE = 1800
        private const val TAG = "EPubPageMap"

        @JvmStatic
        fun generate(ePubBook: EPubBook): EPubPageMap? {
            val pageMap = EPubPageMap()
            var nextSpineItem: String? = null
            while (true) {
                nextSpineItem = ePubBook.nextSpineItem(nextSpineItem)
                if (nextSpineItem == null) {
                    return pageMap
                }
                val mimeType = ePubBook.getMimeType(nextSpineItem)
                val lowerCase = nextSpineItem.lowercase()
                var pageCount = 1
                if ("application/xhtml+xml".equals(mimeType, ignoreCase = true) ||
                    "text/html".equals(mimeType, ignoreCase = true) ||
                    lowerCase.endsWith(".html") || lowerCase.endsWith(".xhtml") ||
                    lowerCase.endsWith(".htm") || lowerCase.endsWith(".xml")
                ) {
                    val stream = ePubBook.getInputStreamForFile(nextSpineItem)
                    if (stream == null) {
                        Log.e(TAG, "InputStream for $nextSpineItem is null!")
                        return null
                    }
                    if (!ePubBook.getItemRendition(nextSpineItem).isFixedLayout) {
                        try {
                            pageCount = ceil(countInputStream(stream) / 1800.0).toInt()
                            try {
                                stream.close()
                            } catch (e: IOException) {
                                e.printStackTrace()
                            }
                        } catch (e2: IOException) {
                            e2.printStackTrace()
                            try {
                                stream.close()
                            } catch (e3: IOException) {
                                e3.printStackTrace()
                            }
                            return null
                        } catch (th: Throwable) {
                            try {
                                stream.close()
                            } catch (e4: IOException) {
                                e4.printStackTrace()
                            }
                            throw th
                        }
                    } else {
                        try {
                            stream.close()
                        } catch (e5: IOException) {
                            e5.printStackTrace()
                        }
                    }
                }
                val item = Item().apply {
                    this.pageCount = pageCount
                    this.pageStart = pageMap.totalPageCount
                }
                pageMap.totalPageCount += pageCount
                pageMap.items[nextSpineItem] = item
            }
        }

        @JvmStatic
        fun writeToCache(ePubPageMap: EPubPageMap, bookId: Long, sQLiteDatabase: SQLiteDatabase) {
            sQLiteDatabase.beginTransaction()
            try {
                sQLiteDatabase.delete(EPubPageMapTable.TABLE_NAME, "book_id=?", arrayOf(bookId.toString()))
                for ((key, item) in ePubPageMap.items) {
                    val contentValues = ContentValues().apply {
                        put("book_id", bookId)
                        put(EPubPageMapTable.COLUMN_SPINE_FILE, key)
                        put(EPubPageMapTable.COLUMN_PAGE_START, item.pageStart)
                        put(EPubPageMapTable.COLUMN_PAGE_COUNT, item.pageCount)
                    }
                    sQLiteDatabase.insertOrThrow(EPubPageMapTable.TABLE_NAME, null, contentValues)
                }
                sQLiteDatabase.setTransactionSuccessful()
            } catch (e: SQLException) {
                e.printStackTrace()
            } finally {
                sQLiteDatabase.endTransaction()
            }
        }

        @JvmStatic
        fun readFromCache(bookId: Long, sQLiteDatabase: SQLiteDatabase): EPubPageMap? {
            val cursor = sQLiteDatabase.query(
                EPubPageMapTable.TABLE_NAME,
                arrayOf("_id", EPubPageMapTable.COLUMN_SPINE_FILE, EPubPageMapTable.COLUMN_PAGE_START, EPubPageMapTable.COLUMN_PAGE_COUNT),
                "book_id=?",
                arrayOf(bookId.toString()),
                null, null, null
            )
            cursor.use { c ->
                if (c.count == 0) {
                    return null
                }
                val pageMap = EPubPageMap()
                while (c.moveToNext()) {
                    val file = c.getString(1)
                    val item = Item().apply {
                        pageStart = c.getInt(2)
                        pageCount = c.getInt(3)
                    }
                    pageMap.totalPageCount += item.pageCount
                    pageMap.items[file] = item
                }
                return pageMap
            }
        }

        @JvmStatic
        @Throws(IOException::class)
        fun countInputStream(inputStream: InputStream): Int {
            val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
            var count = 0
            var insideTag = false
            while (true) {
                val ch = reader.read()
                if (ch < 0) {
                    return count
                }
                if (!insideTag && ch == '<'.code) {
                    insideTag = true
                } else if (insideTag && ch == '>'.code) {
                    insideTag = false
                } else if (!insideTag) {
                    count++
                }
            }
        }
    }
}
