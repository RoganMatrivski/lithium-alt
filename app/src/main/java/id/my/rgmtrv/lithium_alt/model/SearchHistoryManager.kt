package id.my.rgmtrv.lithium_alt.model

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import id.my.rgmtrv.lithium_alt.db.SearchHistoryTable

class SearchHistoryManager(private val mDb: SQLiteDatabase, private val mField: String) {

    fun submitQuery(query: String) {
        val cursor = mDb.query(
            SearchHistoryTable.TABLE_NAME,
            arrayOf("_id"),
            "query=? AND field=?",
            arrayOf(query, mField),
            null, null, null
        )
        if (cursor.moveToNext()) {
            val id = cursor.getLong(0)
            cursor.close()
            val contentValues = ContentValues().apply {
                put(SearchHistoryTable.COLUMN_LAST_SEARCH, System.currentTimeMillis())
            }
            mDb.update(SearchHistoryTable.TABLE_NAME, contentValues, "_id=?", arrayOf(id.toString()))
            return
        }
        cursor.close()

        val contentValues = ContentValues().apply {
            put("query", query)
            put(SearchHistoryTable.COLUMN_FIELD, mField)
            put(SearchHistoryTable.COLUMN_LAST_SEARCH, System.currentTimeMillis())
        }
        mDb.insert(SearchHistoryTable.TABLE_NAME, null, contentValues)
    }

    val queries: List<String>
        get() {
            val list = ArrayList<String>()
            mDb.query(
                SearchHistoryTable.TABLE_NAME,
                arrayOf("query"),
                "field=?",
                arrayOf(mField),
                null, null,
                "last_search DESC"
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    list.add(cursor.getString(0))
                }
            }
            return list
        }

    fun clearHistory(): Boolean {
        return mDb.delete(SearchHistoryTable.TABLE_NAME, "field=?", arrayOf(mField)) > 0
    }
}
