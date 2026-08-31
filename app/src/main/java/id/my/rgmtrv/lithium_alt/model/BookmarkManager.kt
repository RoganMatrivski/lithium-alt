package id.my.rgmtrv.lithium_alt.model

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import id.my.rgmtrv.lithium_alt.db.BookmarksTable
import id.my.rgmtrv.lithium_alt.db.SyncBaseColumns
import id.my.rgmtrv.lithium_alt.sync.SyncUtils

class BookmarkManager(private val mDb: SQLiteDatabase) {

    fun interface BookmarkMatcher {
        fun matches(position: String?): Boolean
    }

    fun findBookmark(bookId: Long, bookmarkMatcher: BookmarkMatcher): Long {
        mDb.query(
            BookmarksTable.TABLE_NAME,
            arrayOf("_id", "position"),
            "book_id=?",
            arrayOf(bookId.toString()),
            null, null, null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                if (bookmarkMatcher.matches(cursor.getString(1))) {
                    return id
                }
            }
        }
        return NOT_FOUND
    }

    fun insertBookmark(bookId: Long, position: String?, sectionTitle: String?, page: Int): Long {
        val contentValues = ContentValues().apply {
            put("book_id", bookId)
            put("position", position)
            put("section_title", sectionTitle)
            put(BookmarksTable.COLUMN_PAGE, page)
            put("timestamp", System.currentTimeMillis())
            put(SyncBaseColumns._SYNC_ID, SyncUtils.newSyncId())
        }
        return mDb.insert(BookmarksTable.TABLE_NAME, null, contentValues)
    }

    fun deleteBookmark(bookId: Long, bookmarkMatcher: BookmarkMatcher) {
        val idsToDelete = ArrayList<Long>()
        mDb.query(
            BookmarksTable.TABLE_NAME,
            arrayOf("_id", "position"),
            "book_id=?",
            arrayOf(bookId.toString()),
            null, null, null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                if (bookmarkMatcher.matches(cursor.getString(1))) {
                    idsToDelete.add(id)
                }
            }
        }
        for (id in idsToDelete) {
            deleteBookmark(id)
        }
    }

    fun deleteBookmark(id: Long) {
        SyncUtils.deleteAndMark(mDb, BookmarksTable.TABLE_NAME, "_id=?", arrayOf(id.toString()))
    }

    companion object {
        const val NOT_FOUND: Long = -1
    }
}
