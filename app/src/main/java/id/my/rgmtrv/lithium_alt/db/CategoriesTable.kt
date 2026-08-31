package id.my.rgmtrv.lithium_alt.db

import android.provider.BaseColumns
import id.my.rgmtrv.lithium_alt.sync.SyncDataDefinition

object CategoriesTable : BaseColumns, SyncBaseColumns {
    const val _ID: String = BaseColumns._ID
    const val COLUMN_CREATED_DATE = "created_date"
    const val COLUMN_MODIFIED_DATE = "modified_date"
    const val COLUMN_NAME = "name"
    const val TABLE_NAME = "categories"

    @JvmField
    val SYNC_DEFINITION: SyncDataDefinition = SyncDataDefinition()
        .setTableName(TABLE_NAME)
        .setTimestampKey("modified_date")
        .addImmutable("created_date")
        .add("name")
}
