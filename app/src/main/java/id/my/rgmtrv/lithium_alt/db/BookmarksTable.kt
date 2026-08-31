package id.my.rgmtrv.lithium_alt.db

import android.provider.BaseColumns
import id.my.rgmtrv.lithium_alt.sync.SyncDataDefinition
import id.my.rgmtrv.lithium_alt.sync.SyncUpdateBookIdMethod

object BookmarksTable : BaseColumns, SyncBaseColumns {
    const val _ID: String = BaseColumns._ID
    const val COLUMN_BOOK_ID = "book_id"
    const val COLUMN_POSITION = "position"
    const val COLUMN_SECTION_TITLE = "section_title"
    const val COLUMN_TIMESTAMP = "timestamp"
    const val TABLE_NAME = "bookmarks"
    const val COLUMN_PAGE = "page"

    @JvmField
    val SYNC_DEFINITION: SyncDataDefinition = SyncDataDefinition()
        .setTableName(TABLE_NAME)
        .add(
            SyncDataDefinition.makeLinkedIdColumn("book_id", BooksTable.TABLE_NAME)
                .setImmutable()
                .setCustomSyncMethod(SyncUpdateBookIdMethod.INSTANCE)
        )
        .addImmutable("position")
        .addImmutable("section_title")
        .addImmutable(COLUMN_PAGE)
        .addImmutable("timestamp")
}
