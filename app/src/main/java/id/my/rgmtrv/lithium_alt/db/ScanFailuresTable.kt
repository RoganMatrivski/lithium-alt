package id.my.rgmtrv.lithium_alt.db

import android.provider.BaseColumns

object ScanFailuresTable : BaseColumns {
    const val _ID: String = BaseColumns._ID
    const val COLUMN_FILE_PATH = "file_path"
    const val COLUMN_LAST_ATTEMPT_VER = "last_attempt_ver"
    const val TABLE_NAME = "scan_failures"
}
