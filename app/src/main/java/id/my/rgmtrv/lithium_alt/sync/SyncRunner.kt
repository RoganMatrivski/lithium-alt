package id.my.rgmtrv.lithium_alt.sync

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteCantOpenDatabaseException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.os.Build
import android.util.Log
import android.util.LongSparseArray
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.google.api.client.http.FileContent
import com.google.api.services.drive.Drive
import com.google.api.services.drive.model.File
import id.my.rgmtrv.lithium_alt.BuildConfig
import id.my.rgmtrv.lithium_alt.db.AnnotationsTable
import id.my.rgmtrv.lithium_alt.db.BookCategoryLinksTable
import id.my.rgmtrv.lithium_alt.db.BookmarksTable
import id.my.rgmtrv.lithium_alt.db.BooksTable
import id.my.rgmtrv.lithium_alt.db.CategoriesTable
import id.my.rgmtrv.lithium_alt.db.DatabaseOpenHelper
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider
import id.my.rgmtrv.lithium_alt.db.SyncDeletionsTable
import id.my.rgmtrv.lithium_alt.db.SyncDevicesTable
import id.my.rgmtrv.lithium_alt.db.ThemesTable
import java.io.IOException
import java.util.Collections

object SyncRunner {
    private const val DRIVE_SPACE = "appDataFolder"
    private const val MANIFEST_MIME_TYPE = "application/x-lithium-manifest"
    private const val METADATA_DEVICE_MODEL = "device_model"
    private const val METADATA_MIN_VERSION = "min_version"
    private const val METADATA_TIMESTAMP = "timestamp"
    private const val METADATA_VERSION_CODE = "version_code"
    private const val METADATA_VERSION_NAME = "version_name"
    private const val PREF_DEVICE_FILE_ID = "device_file_id"
    private const val PUBLIC_MANIFEST_NAME = "public_manifest.db"
    private const val TAG = "SyncRunner"

    private val TABLES_TO_COPY = arrayOf(
        SyncDeletionsTable.TABLE_NAME,
        BooksTable.TABLE_NAME,
        AnnotationsTable.TABLE_NAME,
        CategoriesTable.TABLE_NAME,
        BookCategoryLinksTable.TABLE_NAME,
        BookmarksTable.TABLE_NAME,
        ThemesTable.TABLE_NAME
    )

    @JvmField
    val DEFINITIONS = arrayOf(
        BooksTable.SYNC_DEFINITION,
        AnnotationsTable.SYNC_DEFINITION,
        BookmarksTable.SYNC_DEFINITION,
        CategoriesTable.SYNC_DEFINITION,
        BookCategoryLinksTable.SYNC_DEFINITION,
        ThemesTable.SYNC_DEFINITION
    )

    private val sPublicManifestLock = Any()

    @JvmStatic
    fun sync(context: Context, sQLiteDatabase: SQLiteDatabase, isPush: Boolean): Boolean {
        val syncManager = SyncManager.getInstance(context)
        syncManager.startSyncing(false)
        return try {
            syncImpl(context, sQLiteDatabase, isPush)
        } finally {
            syncManager.endSyncing()
        }
    }

    private fun syncImpl(context: Context, sQLiteDatabase: SQLiteDatabase, isPush: Boolean): Boolean {
        val lastSignedInAccount = GoogleSignIn.getLastSignedInAccount(context) ?: return false
        val syncManager = SyncManager.getInstance(context)
        val shouldForceRefresh = syncManager.shouldNextSyncForceRefresh()
        val deviceId = syncManager.deviceId
        val preferences = syncManager.preferences
        val driveService = SyncUtils.buildDriveService(context, lastSignedInAccount)

        return try {
            val fileList = driveService.files().list()
                .setSpaces(DRIVE_SPACE)
                .setFields("files(id,name,mimeType,createdTime,modifiedTime)")
                .execute()

            val existingDevices = HashSet<String>()
            val deviceTimestamps = HashMap<String, Long>()
            sQLiteDatabase.query(
                SyncDevicesTable.TABLE_NAME,
                arrayOf("device_id", SyncDevicesTable.COLUMN_LAST_TIMESTAMP),
                null, null, null, null, null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val dId = cursor.getString(0)
                    val lastTs = cursor.getLong(1)
                    existingDevices.add(dId)
                    deviceTimestamps[dId] = lastTs
                }
            }

            val remoteDevices = HashSet<String>()
            var myDeviceFileId: String? = null

            val files = fileList.files ?: emptyList()
            for (file in files) {
                if (MANIFEST_MIME_TYPE == file.mimeType) {
                    val name = file.name
                    val id = file.id
                    remoteDevices.add(name)
                    if (deviceId == name) {
                        myDeviceFileId = id
                    } else {
                        val pathForDevice = getPathForDevice(context, name)
                        val modifiedTime = file.modifiedTime?.value ?: 0L
                        var shouldDownload = true
                        if (deviceTimestamps.containsKey(name) && modifiedTime == deviceTimestamps[name]) {
                            if (!shouldForceRefresh) {
                                shouldDownload = false
                            }
                        }
                        if (!shouldDownload || SyncUtils.download(driveService, id, pathForDevice)) {
                            try {
                                val manifestDb = SQLiteDatabase.openDatabase(pathForDevice, null, SQLiteDatabase.OPEN_READONLY)
                                try {
                                    val metadata = getMetadata(manifestDb, METADATA_DEVICE_MODEL)
                                    val minVersion = getMetadataInt(manifestDb, METADATA_MIN_VERSION, 0)
                                    if (93 < minVersion) {
                                        Log.d(TAG, "App is too old to sync device (minVersion=$minVersion.)")
                                        manifestDb.close()
                                    } else {
                                        Log.d(TAG, "Syncing $metadata")
                                        syncFromManifest(sQLiteDatabase, manifestDb)
                                        manifestDb.close()
                                        if (!existingDevices.contains(name)) {
                                            val createdTime = file.createdTime?.value ?: 0L
                                            addDeviceToDb(name, metadata ?: "", createdTime, modifiedTime, sQLiteDatabase)
                                        } else {
                                            val contentValues = ContentValues().apply {
                                                put(SyncDevicesTable.COLUMN_LAST_TIMESTAMP, modifiedTime)
                                            }
                                            sQLiteDatabase.update(SyncDevicesTable.TABLE_NAME, contentValues, "device_id=?", arrayOf(name))
                                        }
                                    }
                                } catch (e: SQLiteException) {
                                    Log.e(TAG, "Failed to read metadata.", e)
                                    manifestDb.close()
                                }
                            } catch (unused: SQLiteCantOpenDatabaseException) {
                            }
                        }
                    }
                }
            }

            if (!existingDevices.contains(deviceId)) {
                addDeviceToDb(deviceId, Build.MODEL, System.currentTimeMillis(), 0L, sQLiteDatabase)
            }

            if (isPush) {
                synchronized(sPublicManifestLock) {
                    val manifestFile = buildPublicManifest(context, sQLiteDatabase)
                    if (manifestFile != null) {
                        val fileContent = FileContent(MANIFEST_MIME_TYPE, manifestFile)
                        if (myDeviceFileId != null) {
                            try {
                                driveService.files().update(myDeviceFileId, null, fileContent).execute()
                            } catch (e2: IOException) {
                                Log.e(TAG, "Failed to update manifest", e2)
                            }
                        } else {
                            val newFile = File().apply {
                                this.name = deviceId
                                parents = Collections.singletonList(DRIVE_SPACE)
                            }
                            var newId: String? = null
                            try {
                                newId = driveService.files().create(newFile, fileContent).setFields("id").execute().id
                            } catch (e3: IOException) {
                                Log.e(TAG, "Failed to create manifest", e3)
                            }
                            if (newId != null) {
                                preferences.edit().putString(PREF_DEVICE_FILE_ID, newId).apply()
                            }
                        }
                    }
                }
            }

            existingDevices.removeAll(remoteDevices)
            for (str5 in existingDevices) {
                sQLiteDatabase.delete(SyncDevicesTable.TABLE_NAME, "device_id=?", arrayOf(str5))
                val file3 = java.io.File(getPathForDevice(context, str5))
                if (file3.exists() && !file3.delete()) {
                    Log.e(TAG, "Failed to delete " + file3.absolutePath)
                }
            }
            true
        } catch (e4: IOException) {
            Log.e(TAG, "Failed to get file list.", e4)
            false
        }
    }

    @JvmStatic
    fun softSync(context: Context, sQLiteDatabase: SQLiteDatabase) {
        val syncManager = SyncManager.getInstance(context)
        syncManager.startSyncing(true)
        try {
            softSyncImpl(context, sQLiteDatabase, syncManager)
        } finally {
            syncManager.endSyncing()
        }
    }

    private fun softSyncImpl(context: Context, sQLiteDatabase: SQLiteDatabase, syncManager: SyncManager) {
        val cursorQuery = sQLiteDatabase.query(
            SyncDevicesTable.TABLE_NAME,
            arrayOf("device_id", SyncDevicesTable.COLUMN_LAST_TIMESTAMP),
            null, null, null, null, null
        )
        val deviceId = syncManager.deviceId
        while (cursorQuery.moveToNext()) {
            val string = cursorQuery.getString(0)
            if (deviceId != string) {
                try {
                    val manifestDb = SQLiteDatabase.openDatabase(getPathForDevice(context, string), null, SQLiteDatabase.OPEN_READONLY)
                    try {
                        if (93 < getMetadataInt(manifestDb, METADATA_MIN_VERSION, 0)) {
                            manifestDb.close()
                        } else {
                            syncFromManifest(sQLiteDatabase, manifestDb)
                            manifestDb.close()
                        }
                    } catch (e: SQLiteException) {
                        Log.e(TAG, "Failed to read metadata.", e)
                        manifestDb.close()
                    }
                } catch (unused: SQLiteCantOpenDatabaseException) {
                }
            }
        }
        cursorQuery.close()
    }

    private fun getPathForDevice(context: Context, str: String): String {
        return java.io.File(context.filesDir, "sync_$str.db").absolutePath
    }

    private fun pushPublicManifest(context: Context) {
        val lastSignedInAccount = GoogleSignIn.getLastSignedInAccount(context) ?: return
        val syncManager = SyncManager.getInstance(context)
        val preferences = syncManager.preferences
        var fileId = preferences.getString(PREF_DEVICE_FILE_ID, null)
        val databasePath = context.getDatabasePath(PUBLIC_MANIFEST_NAME)
        if (!databasePath.exists()) {
            Log.e(TAG, "Can't push, local file doesn't exist.")
            return
        }
        val driveService = SyncUtils.buildDriveService(context, lastSignedInAccount)
        val fileContent = FileContent(MANIFEST_MIME_TYPE, databasePath)
        if (fileId != null) {
            try {
                driveService.files().update(fileId, null, fileContent).execute()
            } catch (e: IOException) {
                Log.e(TAG, "Failed to update manifest", e)
                if (e is GoogleJsonResponseException && e.details?.code == 404) {
                    fileId = null
                }
            }
        }
        if (fileId == null) {
            val file2 = File().apply {
                name = syncManager.deviceId
                parents = Collections.singletonList(DRIVE_SPACE)
            }
            try {
                fileId = driveService.files().create(file2, fileContent).setFields("id").execute().id
                if (fileId != null) {
                    preferences.edit().putString(PREF_DEVICE_FILE_ID, fileId).apply()
                }
            } catch (e2: IOException) {
                Log.e(TAG, "Failed to create manifest", e2)
            }
        }
    }

    private fun buildPublicManifest(context: Context, sQLiteDatabase: SQLiteDatabase): java.io.File? {
        val databasePath = context.getDatabasePath(PUBLIC_MANIFEST_NAME)
        if (databasePath.exists() && !databasePath.delete()) {
            Log.e(TAG, "Failed to delete public manifest.")
            return null
        }
        val databaseOpenHelper = DatabaseOpenHelper(context, PUBLIC_MANIFEST_NAME)
        val writableDatabase = databaseOpenHelper.writableDatabase
        writableDatabase.beginTransaction()
        return try {
            writableDatabase.delete(ThemesTable.TABLE_NAME, null, null)
            writableDatabase.execSQL("CREATE TABLE metadata (k text, v text);")
            putMetadata(writableDatabase, METADATA_DEVICE_MODEL, Build.MODEL)
            putMetadata(writableDatabase, METADATA_VERSION_CODE, "93")
            putMetadata(writableDatabase, METADATA_VERSION_NAME, BuildConfig.VERSION_NAME)
            putMetadata(writableDatabase, "timestamp", System.currentTimeMillis().toString())
            writableDatabase.setTransactionSuccessful()
            writableDatabase.endTransaction()
            writableDatabase.beginTransaction()
            try {
                copyTablesForSync(sQLiteDatabase, writableDatabase)
                writableDatabase.setTransactionSuccessful()
                writableDatabase.endTransaction()
                databaseOpenHelper.close()
                databasePath
            } catch (th: Throwable) {
                writableDatabase.endTransaction()
                throw th
            }
        } catch (th2: Throwable) {
            writableDatabase.endTransaction()
            throw th2
        }
    }

    private fun putMetadata(sQLiteDatabase: SQLiteDatabase, str: String, str2: String) {
        val contentValues = ContentValues().apply {
            put("k", str)
            put("v", str2)
        }
        sQLiteDatabase.insert("metadata", null, contentValues)
    }

    private fun getMetadata(sQLiteDatabase: SQLiteDatabase, str: String): String? {
        sQLiteDatabase.rawQuery("SELECT v FROM metadata WHERE k=?", arrayOf(str)).use { cursor ->
            if (cursor.moveToNext()) {
                return cursor.getString(0)
            }
        }
        return null
    }

    private fun getMetadataInt(sQLiteDatabase: SQLiteDatabase, str: String, defaultValue: Int): Int {
        sQLiteDatabase.rawQuery("SELECT v FROM metadata WHERE k=?", arrayOf(str)).use { cursor ->
            return if (cursor.moveToNext()) {
                cursor.getString(0).toIntOrNull() ?: defaultValue
            } else {
                defaultValue
            }
        }
    }

    private fun addDeviceToDb(str: String, str2: String, j: Long, j2: Long, sQLiteDatabase: SQLiteDatabase) {
        val contentValues = ContentValues().apply {
            put("device_id", str)
            put(SyncDevicesTable.COLUMN_MODEL, str2)
            put("added_date", j)
            put(SyncDevicesTable.COLUMN_LAST_TIMESTAMP, j2)
        }
        sQLiteDatabase.insert(SyncDevicesTable.TABLE_NAME, null, contentValues)
    }

    private fun syncFromManifest(sQLiteDatabase: SQLiteDatabase, sQLiteDatabase2: SQLiteDatabase) {
        sQLiteDatabase.beginTransaction()
        try {
            val map = HashMap<String, LongSparseArray<Long>>()
            for (syncDataDefinition in DEFINITIONS) {
                val longSparseArray = LongSparseArray<Long>()
                syncDataDefinition.tableName?.let { map[it] = longSparseArray }
                syncDataDefinition(sQLiteDatabase, sQLiteDatabase2, syncDataDefinition, map, longSparseArray)
            }
            sQLiteDatabase.setTransactionSuccessful()
        } catch (e: Exception) {
            Log.e(TAG, "Sync with device failed", e)
        } finally {
            sQLiteDatabase.endTransaction()
        }
    }

    @JvmStatic
    fun syncFromManifestForTest(sQLiteDatabase: SQLiteDatabase, sQLiteDatabase2: SQLiteDatabase, vararg syncDataDefinitionArr: SyncDataDefinition) {
        sQLiteDatabase.beginTransaction()
        try {
            val map = HashMap<String, LongSparseArray<Long>>()
            for (syncDataDefinition in syncDataDefinitionArr) {
                val longSparseArray = LongSparseArray<Long>()
                syncDataDefinition.tableName?.let { map[it] = longSparseArray }
                syncDataDefinition(sQLiteDatabase, sQLiteDatabase2, syncDataDefinition, map, longSparseArray)
            }
            sQLiteDatabase.setTransactionSuccessful()
        } finally {
            sQLiteDatabase.endTransaction()
        }
    }

    @JvmStatic
    fun syncDataDefinition(
        sQLiteDatabase: SQLiteDatabase,
        sQLiteDatabase2: SQLiteDatabase,
        syncDataDefinition: SyncDataDefinition,
        map: MutableMap<String, LongSparseArray<Long>>,
        longSparseArray: LongSparseArray<Long>
    ) {
        val tableName = syncDataDefinition.tableName ?: return
        val cursorQuery = sQLiteDatabase2.query(tableName, null, null, null, null, null, null)
        val whereSyncId = "${syncDataDefinition.syncIdKey}=?"
        while (cursorQuery.moveToNext()) {
            val syncId = cursorQuery.getString(cursorQuery.getColumnIndexOrThrow(syncDataDefinition.syncIdKey))
            if (syncId == null) {
                Log.e(TAG, "Sync ID is null for row ${cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("_id"))} in table $tableName")
            } else {
                val strArr = arrayOf(syncId)
                val cursorQuery2 = sQLiteDatabase.query(tableName, null, whereSyncId, strArr, null, null, null, null)
                if (!cursorQuery2.moveToNext()) {
                    cursorQuery2.close()
                    if (!syncDataDefinition.modifyOnly && !wasRowDeleted(sQLiteDatabase, syncId)) {
                        addForeignRow(sQLiteDatabase, cursorQuery, syncDataDefinition, map, longSparseArray)
                    }
                } else {
                    val localRowId = cursorQuery2.getLong(cursorQuery2.getColumnIndexOrThrow("_id"))
                    val foreignRowId = cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("_id"))
                    longSparseArray.put(foreignRowId, localRowId)
                    val contentValues = ContentValues()
                    var mustDelete = false
                    for (col in syncDataDefinition.columns) {
                        if (col.customSyncMethod != null) {
                            col.customSyncMethod?.doSync(cursorQuery2, cursorQuery, contentValues, map, col)
                        } else if (!col.immutable && !contentValues.containsKey(col.key)) {
                            if (col.type == SyncDataDefinition.Column.TYPE_NORMAL) {
                                val tsKey = col.timestampKey ?: continue
                                val localTs = cursorQuery2.getLong(cursorQuery2.getColumnIndexOrThrow(tsKey))
                                val foreignTs = cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(tsKey))
                                if (foreignTs > localTs) {
                                    addColToContentValues(cursorQuery, contentValues, cursorQuery.getColumnIndex(col.key))
                                    contentValues.put(tsKey, foreignTs)
                                }
                            } else if (col.type == SyncDataDefinition.Column.TYPE_TIMESTAMP_HIGH) {
                                syncTimestamp(cursorQuery2, cursorQuery, contentValues, col.key, false)
                            } else if (col.type == SyncDataDefinition.Column.TYPE_TIMESTAMP_LOW) {
                                syncTimestamp(cursorQuery2, cursorQuery, contentValues, col.key, true)
                            } else if (col.type == SyncDataDefinition.Column.TYPE_LINKED_ID) {
                                val tsKey = col.timestampKey ?: continue
                                val localTs = cursorQuery2.getLong(cursorQuery2.getColumnIndexOrThrow(tsKey))
                                val foreignTs = cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(tsKey))
                                val linkedMap = map[col.table]
                                if (foreignTs > localTs) {
                                    val mappedForeignId = linkedMap?.get(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(col.key)))
                                    if (mappedForeignId == null) {
                                        mustDelete = true
                                        break
                                    } else {
                                        contentValues.put(col.key, mappedForeignId)
                                        contentValues.put(tsKey, foreignTs)
                                    }
                                }
                            }
                        }
                    }
                    if (mustDelete) {
                        cursorQuery2.close()
                        sQLiteDatabase.delete(tableName, whereSyncId, strArr)
                    } else {
                        if (contentValues.size() > 0) {
                            val idToUpdate = cursorQuery2.getInt(cursorQuery2.getColumnIndexOrThrow("_id"))
                            sQLiteDatabase.update(tableName, contentValues, "_id=?", arrayOf(idToUpdate.toString()))
                        }
                        cursorQuery2.close()
                    }
                }
            }
        }
        cursorQuery.close()

        if (syncDataDefinition.modifyOnly) {
            return
        }

        val cursorQuery3 = sQLiteDatabase2.query(
            SyncDeletionsTable.TABLE_NAME,
            arrayOf(SyncDeletionsTable.COLUMN_TABLE, SyncDeletionsTable.COLUMN_SYNC_ID, "device_id", "timestamp"),
            "table_name=?",
            arrayOf(tableName),
            null, null, null
        )
        while (cursorQuery3.moveToNext()) {
            val delTable = cursorQuery3.getString(0)
            val delSyncId = cursorQuery3.getString(1)
            val delDeviceId = cursorQuery3.getString(2)
            val delTimestamp = cursorQuery3.getLong(3)
            if (syncDataDefinition.fixedSyncIds != null && syncDataDefinition.fixedSyncIds?.contains(delSyncId) == true) {
                Log.d(TAG, "Deletion with fixed sync ID. Skipping...")
            } else {
                if (!wasRowDeleted(sQLiteDatabase, delSyncId)) {
                    val contentValues2 = ContentValues().apply {
                        put(SyncDeletionsTable.COLUMN_TABLE, tableName)
                        put(SyncDeletionsTable.COLUMN_SYNC_ID, delSyncId)
                        put("device_id", delDeviceId)
                        put("timestamp", delTimestamp)
                    }
                    sQLiteDatabase.insert(SyncDeletionsTable.TABLE_NAME, null, contentValues2)
                }
                if (doesRowExist(sQLiteDatabase, delTable, syncDataDefinition.syncIdKey, delSyncId)) {
                    sQLiteDatabase.delete(tableName, "${syncDataDefinition.syncIdKey}=?", arrayOf(delSyncId))
                }
            }
        }
        cursorQuery3.close()
    }

    private fun addForeignRow(
        sQLiteDatabase: SQLiteDatabase,
        cursor: Cursor,
        syncDataDefinition: SyncDataDefinition,
        map: Map<String, LongSparseArray<Long>>,
        longSparseArray: LongSparseArray<Long>
    ) {
        val tableName = syncDataDefinition.tableName ?: return
        val contentValues = ContentValues()
        addColToContentValues(cursor, contentValues, syncDataDefinition.syncIdKey)
        if (syncDataDefinition.timestampKey != null) {
            addColToContentValues(cursor, contentValues, syncDataDefinition.timestampKey!!)
        }
        for (column in syncDataDefinition.columns) {
            if (column.type == SyncDataDefinition.Column.TYPE_LINKED_ID) {
                val tableSparse = map[column.table]
                val foreignLinkedId = cursor.getLong(cursor.getColumnIndexOrThrow(column.key))
                val localLinkedId = tableSparse?.get(foreignLinkedId) ?: return
                contentValues.put(column.key, localLinkedId)
            } else {
                addColToContentValues(cursor, contentValues, column.key)
            }
            if (column.timestampKey != null) {
                addColToContentValues(cursor, contentValues, column.timestampKey!!)
            }
        }
        val jInsert = sQLiteDatabase.insert(tableName, null, contentValues)
        if (jInsert > -1) {
            longSparseArray.put(cursor.getLong(cursor.getColumnIndexOrThrow("_id")), jInsert)
        }
    }

    private fun syncTimestamp(cursor: Cursor, cursor2: Cursor, contentValues: ContentValues, str: String, lowerPreferred: Boolean) {
        val j = cursor.getLong(cursor.getColumnIndexOrThrow(str))
        val j2 = cursor2.getLong(cursor2.getColumnIndexOrThrow(str))
        if (!lowerPreferred && j2 > j) {
            contentValues.put(str, j2)
        } else if (lowerPreferred && j2 < j) {
            contentValues.put(str, j2)
        }
    }

    private fun wasRowDeleted(sQLiteDatabase: SQLiteDatabase, str: String): Boolean {
        sQLiteDatabase.query(SyncDeletionsTable.TABLE_NAME, null, "sync_id=?", arrayOf(str), null, null, null).use { cursor ->
            return cursor.moveToNext()
        }
    }

    private fun doesRowExist(sQLiteDatabase: SQLiteDatabase, str: String, str2: String, str3: String): Boolean {
        sQLiteDatabase.query(str, null, "$str2=?", arrayOf(str3), null, null, null).use { cursor ->
            return cursor.moveToNext()
        }
    }

    private fun copyTablesForSync(sQLiteDatabase: SQLiteDatabase, sQLiteDatabase2: SQLiteDatabase) {
        for (str in TABLES_TO_COPY) {
            copyTableForSync(sQLiteDatabase, sQLiteDatabase2, str)
        }
    }

    private fun addColToContentValues(cursor: Cursor, contentValues: ContentValues, i: Int) {
        val columnName = cursor.getColumnName(i)
        when (cursor.getType(i)) {
            Cursor.FIELD_TYPE_NULL -> contentValues.putNull(columnName)
            Cursor.FIELD_TYPE_INTEGER -> contentValues.put(columnName, cursor.getLong(i))
            Cursor.FIELD_TYPE_FLOAT -> contentValues.put(columnName, cursor.getDouble(i))
            Cursor.FIELD_TYPE_STRING -> contentValues.put(columnName, cursor.getString(i))
            Cursor.FIELD_TYPE_BLOB -> contentValues.put(columnName, cursor.getBlob(i))
        }
    }

    private fun addColToContentValues(cursor: Cursor, contentValues: ContentValues, str: String) {
        val columnIndexOrThrow = cursor.getColumnIndexOrThrow(str)
        when (cursor.getType(columnIndexOrThrow)) {
            Cursor.FIELD_TYPE_NULL -> contentValues.putNull(str)
            Cursor.FIELD_TYPE_INTEGER -> contentValues.put(str, cursor.getLong(columnIndexOrThrow))
            Cursor.FIELD_TYPE_FLOAT -> contentValues.put(str, cursor.getDouble(columnIndexOrThrow))
            Cursor.FIELD_TYPE_STRING -> contentValues.put(str, cursor.getString(columnIndexOrThrow))
            Cursor.FIELD_TYPE_BLOB -> contentValues.put(str, cursor.getBlob(columnIndexOrThrow))
        }
    }

    private fun copyTableForSync(sQLiteDatabase: SQLiteDatabase, sQLiteDatabase2: SQLiteDatabase, str: String) {
        sQLiteDatabase.query(str, null, null, null, null, null, null).use { cursorQuery ->
            val contentValues = ContentValues()
            while (cursorQuery.moveToNext()) {
                for (i in 0 until cursorQuery.columnCount) {
                    addColToContentValues(cursorQuery, contentValues, i)
                }
                sQLiteDatabase2.insert(str, null, contentValues)
                contentValues.clear()
            }
        }
    }

    @JvmStatic
    fun buildAndPush(context: Context) {
        synchronized(sPublicManifestLock) {
            if (buildPublicManifest(context, DatabaseProvider.getDatabase(context)) != null) {
                pushPublicManifest(context)
            }
        }
    }
}
