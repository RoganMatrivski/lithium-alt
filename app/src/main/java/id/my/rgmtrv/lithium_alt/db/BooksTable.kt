package id.my.rgmtrv.lithium_alt.db

import android.provider.BaseColumns
import id.my.rgmtrv.lithium_alt.sync.SyncDataDefinition

object BooksTable : BaseColumns {
    const val _ID: String = BaseColumns._ID
    const val COLUMN_ADDED_DATE = "added_date"
    const val COLUMN_COPIED = "copied"
    const val COLUMN_COVER = "cover"
    const val COLUMN_COVER_BACKGROUND = "cover_bg"
    const val COLUMN_CREATOR = "creator"
    const val COLUMN_FILE_PATH = "file_path"
    const val COLUMN_FOLDER = "folder"
    const val COLUMN_HIDDEN = "hidden"
    const val COLUMN_LIBRARY_VERSION = "library_version"
    const val COLUMN_TITLE = "title"
    const val CURRENT_LIBRARY_VERSION = 3
    const val TABLE_NAME = "books"
    const val COLUMN_HASH = "hash"
    const val COLUMN_CURRENT_POSITION = "current_position"
    const val COLUMN_CURRENT_POSITION_TIMESTAMP = "current_position_timestamp"
    const val COLUMN_LAST_OPEN_DATE = "last_open_date"
    const val COLUMN_GROUP_ADDED_DATE = "group_added_date"

    @JvmField
    val SYNC_DEFINITION: SyncDataDefinition = SyncDataDefinition()
        .setTableName(TABLE_NAME)
        .setModifyOnly()
        .setSyncIdKey(COLUMN_HASH)
        .add(COLUMN_CURRENT_POSITION, COLUMN_CURRENT_POSITION_TIMESTAMP)
        .addTimestampHigh(COLUMN_LAST_OPEN_DATE)
        .addTimestampLow("added_date")
        .addTimestampLow(COLUMN_GROUP_ADDED_DATE)

    object Deprecated {
        const val COLUMN_CURRENT_FILE = "current_file"
        const val COLUMN_CURRENT_PROGRESS = "current_progress"
    }
}
