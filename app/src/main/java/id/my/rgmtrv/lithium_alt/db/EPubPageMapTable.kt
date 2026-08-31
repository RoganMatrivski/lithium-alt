package id.my.rgmtrv.lithium_alt.db

import android.provider.BaseColumns

object EPubPageMapTable : BaseColumns {
    const val _ID: String = BaseColumns._ID
    const val COLUMN_BOOK_ID = "book_id"
    const val COLUMN_PAGE_COUNT = "page_count"
    const val COLUMN_PAGE_START = "page_start"
    const val COLUMN_SPINE_FILE = "spine_file"
    const val TABLE_NAME = "epub_page_map"
}
