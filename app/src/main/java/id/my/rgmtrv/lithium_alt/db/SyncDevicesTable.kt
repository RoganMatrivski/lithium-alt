package id.my.rgmtrv.lithium_alt.db

import android.provider.BaseColumns

object SyncDevicesTable : BaseColumns {
    const val _ID: String = BaseColumns._ID
    const val COLUMN_ADDED_DATE = "added_date"
    const val COLUMN_ID = "device_id"
    const val COLUMN_LAST_TIMESTAMP = "last_timestamp"
    const val COLUMN_MODEL = "model"
    const val TABLE_NAME = "sync_devices"
}
