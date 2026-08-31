package id.my.rgmtrv.lithium_alt.db

import android.provider.BaseColumns

object SearchHistoryTable : BaseColumns {
    const val _ID: String = BaseColumns._ID
    const val COLUMN_FIELD = "field"
    const val COLUMN_LAST_SEARCH = "last_search"
    const val COLUMN_QUERY = "query"
    const val TABLE_NAME = "search_history"
}
