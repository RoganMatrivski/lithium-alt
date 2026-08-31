package id.my.rgmtrv.lithium_alt.db

import android.provider.BaseColumns
import id.my.rgmtrv.lithium_alt.sync.SyncDataDefinition
import id.my.rgmtrv.lithium_alt.sync.SyncUpdateBookIdMethod

object AnnotationsTable : BaseColumns, SyncBaseColumns {
    const val _ID: String = BaseColumns._ID
    const val COLUMN_BOOK_ID = "book_id"
    const val COLUMN_CREATED_DATE = "created_date"
    const val COLUMN_SECTION_TITLE = "section_title"
    const val COLUMN_URL = "url"
    const val TABLE_NAME = "highlights"
    const val COLUMN_EDITED_DATE = "edited_date"
    const val COLUMN_RANGE = "range"
    const val COLUMN_TEXT = "selected_text"
    const val COLUMN_TYPE = "type"
    const val COLUMN_TYPE_TIMESTAMP = "type_timestamp"
    const val COLUMN_COLOR = "color"
    const val COLUMN_COLOR_TIMESTAMP = "color_timestamp"
    const val COLUMN_NOTE = "note"
    const val COLUMN_NOTE_TIMESTAMP = "note_timestamp"

    @JvmField
    val SYNC_DEFINITION: SyncDataDefinition = SyncDataDefinition()
        .setTableName(TABLE_NAME)
        .setTimestampKey(COLUMN_EDITED_DATE)
        .add(
            SyncDataDefinition.makeLinkedIdColumn("book_id", BooksTable.TABLE_NAME)
                .setImmutable()
                .setCustomSyncMethod(SyncUpdateBookIdMethod.INSTANCE)
        )
        .addImmutable("url")
        .addImmutable(COLUMN_RANGE)
        .addImmutable("created_date")
        .addImmutable(COLUMN_TEXT)
        .addImmutable("section_title")
        .add(COLUMN_TYPE, COLUMN_TYPE_TIMESTAMP)
        .add(COLUMN_COLOR, COLUMN_COLOR_TIMESTAMP)
        .add(COLUMN_NOTE, COLUMN_NOTE_TIMESTAMP)
}
