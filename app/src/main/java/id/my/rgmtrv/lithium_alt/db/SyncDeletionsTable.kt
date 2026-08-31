package id.my.rgmtrv.lithium_alt.db

import android.provider.BaseColumns

object SyncDeletionsTable : BaseColumns {
    const val _ID: String = BaseColumns._ID
    const val COLUMN_DEVICE_ID = "device_id"
    const val COLUMN_SYNC_ID = "sync_id"
    const val COLUMN_TABLE = "table_name"
    const val COLUMN_TIMESTAMP = "timestamp"
    const val TABLE_NAME = "sync_deletions"
}
