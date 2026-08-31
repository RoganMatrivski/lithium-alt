package id.my.rgmtrv.lithium_alt.storage

import android.content.ContentValues
import android.content.Context
import android.util.Log
import id.my.rgmtrv.lithium_alt.db.CloudStorageConfigsTable
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider

object CloudStorageRepository {
    private const val TAG = "CloudStorageRepo"

    @JvmStatic
    fun getConfigs(context: Context): List<CloudStorageConfig> {
        val configs = mutableListOf<CloudStorageConfig>()
        val db = DatabaseProvider.getDatabase(context)
        try {
            db.query(
                CloudStorageConfigsTable.TABLE_NAME,
                null,
                null,
                null,
                null,
                null,
                "_id ASC"
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    configs.add(
                        CloudStorageConfig(
                            id = cursor.getLong(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable._ID)),
                            name = cursor.getString(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_NAME)),
                            type = StorageSourceType.fromString(cursor.getString(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_TYPE))),
                            endpoint = cursor.getString(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_ENDPOINT)),
                            region = cursor.getString(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_REGION)) ?: "us-east-1",
                            bucket = cursor.getString(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_BUCKET)),
                            prefix = cursor.getString(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_PREFIX)) ?: "",
                            accessKey = cursor.getString(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_ACCESS_KEY)),
                            secretKey = cursor.getString(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_SECRET_KEY)),
                            pathStyle = cursor.getInt(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_PATH_STYLE)) == 1,
                            createdDate = cursor.getLong(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_CREATED_DATE)),
                            lastSyncDate = cursor.getLong(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_LAST_SYNC_DATE))
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get cloud storage configs", e)
        }
        return configs
    }

    @JvmStatic
    fun getConfigById(context: Context, id: Long): CloudStorageConfig? {
        val db = DatabaseProvider.getDatabase(context)
        try {
            db.query(
                CloudStorageConfigsTable.TABLE_NAME,
                null,
                "${CloudStorageConfigsTable._ID}=?",
                arrayOf(id.toString()),
                null,
                null,
                null
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    return CloudStorageConfig(
                        id = cursor.getLong(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable._ID)),
                        name = cursor.getString(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_NAME)),
                        type = StorageSourceType.fromString(cursor.getString(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_TYPE))),
                        endpoint = cursor.getString(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_ENDPOINT)),
                        region = cursor.getString(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_REGION)) ?: "us-east-1",
                        bucket = cursor.getString(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_BUCKET)),
                        prefix = cursor.getString(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_PREFIX)) ?: "",
                        accessKey = cursor.getString(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_ACCESS_KEY)),
                        secretKey = cursor.getString(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_SECRET_KEY)),
                        pathStyle = cursor.getInt(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_PATH_STYLE)) == 1,
                        createdDate = cursor.getLong(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_CREATED_DATE)),
                        lastSyncDate = cursor.getLong(cursor.getColumnIndexOrThrow(CloudStorageConfigsTable.COLUMN_LAST_SYNC_DATE))
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get cloud storage config by id: $id", e)
        }
        return null
    }

    @JvmStatic
    fun saveConfig(context: Context, config: CloudStorageConfig): CloudStorageConfig {
        val db = DatabaseProvider.getDatabase(context)
        val cv = ContentValues().apply {
            put(CloudStorageConfigsTable.COLUMN_NAME, config.name)
            put(CloudStorageConfigsTable.COLUMN_TYPE, config.type.name)
            put(CloudStorageConfigsTable.COLUMN_ENDPOINT, config.endpoint)
            put(CloudStorageConfigsTable.COLUMN_REGION, config.region)
            put(CloudStorageConfigsTable.COLUMN_BUCKET, config.bucket)
            put(CloudStorageConfigsTable.COLUMN_PREFIX, config.prefix)
            put(CloudStorageConfigsTable.COLUMN_ACCESS_KEY, config.accessKey)
            put(CloudStorageConfigsTable.COLUMN_SECRET_KEY, config.secretKey)
            put(CloudStorageConfigsTable.COLUMN_PATH_STYLE, if (config.pathStyle) 1 else 0)
            put(CloudStorageConfigsTable.COLUMN_CREATED_DATE, config.createdDate)
            put(CloudStorageConfigsTable.COLUMN_LAST_SYNC_DATE, config.lastSyncDate)
        }

        return if (config.id > 0) {
            db.update(CloudStorageConfigsTable.TABLE_NAME, cv, "${CloudStorageConfigsTable._ID}=?", arrayOf(config.id.toString()))
            config
        } else {
            val newId = db.insert(CloudStorageConfigsTable.TABLE_NAME, null, cv)
            config.copy(id = newId)
        }
    }

    @JvmStatic
    fun deleteConfig(context: Context, id: Long) {
        val db = DatabaseProvider.getDatabase(context)
        db.delete(CloudStorageConfigsTable.TABLE_NAME, "${CloudStorageConfigsTable._ID}=?", arrayOf(id.toString()))
    }
}
