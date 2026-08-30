package id.my.rgmtrv.lithium_alt.db;

import android.provider.BaseColumns;
import id.my.rgmtrv.lithium_alt.sync.SyncDataDefinition;

public class CategoriesTable implements BaseColumns, SyncBaseColumns {
    public static final String COLUMN_CREATED_DATE = "created_date";
    public static final String COLUMN_MODIFIED_DATE = "modified_date";
    public static final String COLUMN_NAME = "name";
    public static final String TABLE_NAME = "categories";
    public static final SyncDataDefinition SYNC_DEFINITION = new SyncDataDefinition().setTableName(TABLE_NAME).setTimestampKey("modified_date").addImmutable("created_date").add("name");
}
