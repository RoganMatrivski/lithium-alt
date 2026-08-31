package id.my.rgmtrv.lithium_alt.db

import android.provider.BaseColumns

object CloudStorageConfigsTable : BaseColumns {
    const val _ID: String = BaseColumns._ID
    const val TABLE_NAME = "cloud_storage_configs"
    const val COLUMN_NAME = "name"
    const val COLUMN_TYPE = "type"              // "S3", "WEBDAV", etc.
    const val COLUMN_ENDPOINT = "endpoint"      // Custom URL or null for AWS default
    const val COLUMN_REGION = "region"          // e.g. "us-east-1"
    const val COLUMN_BUCKET = "bucket"          // Bucket name
    const val COLUMN_PREFIX = "prefix"          // Root prefix/folder (e.g. "books/")
    const val COLUMN_ACCESS_KEY = "access_key"  // Access Key ID
    const val COLUMN_SECRET_KEY = "secret_key"  // Secret Access Key
    const val COLUMN_PATH_STYLE = "path_style"  // 1 for path-style (MinIO), 0 for virtual-host
    const val COLUMN_CREATED_DATE = "created_date"
    const val COLUMN_LAST_SYNC_DATE = "last_sync_date"
}
