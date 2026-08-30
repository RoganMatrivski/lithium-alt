package id.my.rgmtrv.lithium_alt.db;

import android.provider.BaseColumns;
import id.my.rgmtrv.lithium_alt.sync.SyncDataDefinition;
import id.my.rgmtrv.lithium_alt.sync.SyncUpdateBookIdMethod;

public class AnnotationsTable implements BaseColumns, SyncBaseColumns {
    public static final String COLUMN_BOOK_ID = "book_id";
    public static final String COLUMN_CREATED_DATE = "created_date";
    public static final String COLUMN_SECTION_TITLE = "section_title";
    public static final String COLUMN_URL = "url";
    public static final String TABLE_NAME = "highlights";
    public static final String COLUMN_EDITED_DATE = "edited_date";
    public static final String COLUMN_RANGE = "range";
    public static final String COLUMN_TEXT = "selected_text";
    public static final String COLUMN_TYPE = "type";
    public static final String COLUMN_TYPE_TIMESTAMP = "type_timestamp";
    public static final String COLUMN_COLOR = "color";
    public static final String COLUMN_COLOR_TIMESTAMP = "color_timestamp";
    public static final String COLUMN_NOTE = "note";
    public static final String COLUMN_NOTE_TIMESTAMP = "note_timestamp";
    public static final SyncDataDefinition SYNC_DEFINITION = new SyncDataDefinition().setTableName(TABLE_NAME).setTimestampKey(COLUMN_EDITED_DATE).add(SyncDataDefinition.makeLinkedIdColumn("book_id", BooksTable.TABLE_NAME).setImmutable().setCustomSyncMethod(SyncUpdateBookIdMethod.INSTANCE)).addImmutable("url").addImmutable(COLUMN_RANGE).addImmutable("created_date").addImmutable(COLUMN_TEXT).addImmutable("section_title").add(COLUMN_TYPE, COLUMN_TYPE_TIMESTAMP).add(COLUMN_COLOR, COLUMN_COLOR_TIMESTAMP).add(COLUMN_NOTE, COLUMN_NOTE_TIMESTAMP);
}
