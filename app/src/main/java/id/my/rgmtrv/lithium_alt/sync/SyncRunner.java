package id.my.rgmtrv.lithium_alt.sync;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteCantOpenDatabaseException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.os.Build;
import android.util.Log;
import android.util.LongSparseArray;
import id.my.rgmtrv.lithium_alt.BuildConfig;
import id.my.rgmtrv.lithium_alt.db.AnnotationsTable;
import id.my.rgmtrv.lithium_alt.db.BookCategoryLinksTable;
import id.my.rgmtrv.lithium_alt.db.BookmarksTable;
import id.my.rgmtrv.lithium_alt.db.BooksTable;
import id.my.rgmtrv.lithium_alt.db.CategoriesTable;
import id.my.rgmtrv.lithium_alt.db.DatabaseOpenHelper;
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider;
import id.my.rgmtrv.lithium_alt.db.SyncDeletionsTable;
import id.my.rgmtrv.lithium_alt.db.SyncDevicesTable;
import id.my.rgmtrv.lithium_alt.db.ThemesTable;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.api.client.googleapis.json.GoogleJsonResponseException;
import com.google.api.client.http.FileContent;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.FileList;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;

public class SyncRunner {
    private static final String DRIVE_SPACE = "appDataFolder";
    private static final String MANIFEST_MIME_TYPE = "application/x-lithium-manifest";
    private static final String METADATA_DEVICE_MODEL = "device_model";
    private static final String METADATA_MIN_VERSION = "min_version";
    private static final String METADATA_TIMESTAMP = "timestamp";
    private static final String METADATA_VERSION_CODE = "version_code";
    private static final String METADATA_VERSION_NAME = "version_name";
    private static final String PREF_DEVICE_FILE_ID = "device_file_id";
    private static final String PUBLIC_MANIFEST_NAME = "public_manifest.db";
    private static final String TAG = "SyncRunner";
    private static final String[] TABLES_TO_COPY = {SyncDeletionsTable.TABLE_NAME, BooksTable.TABLE_NAME, AnnotationsTable.TABLE_NAME, CategoriesTable.TABLE_NAME, BookCategoryLinksTable.TABLE_NAME, BookmarksTable.TABLE_NAME, ThemesTable.TABLE_NAME};
    public static final SyncDataDefinition[] DEFINITIONS = {BooksTable.SYNC_DEFINITION, AnnotationsTable.SYNC_DEFINITION, BookmarksTable.SYNC_DEFINITION, CategoriesTable.SYNC_DEFINITION, BookCategoryLinksTable.SYNC_DEFINITION, ThemesTable.SYNC_DEFINITION};
    private static final Object sPublicManifestLock = new Object();

    public static boolean sync(Context context, SQLiteDatabase sQLiteDatabase, boolean z) {
        SyncManager syncManager = SyncManager.getInstance(context);
        syncManager.startSyncing(false);
        try {
            return syncImpl(context, sQLiteDatabase, z);
        } finally {
            syncManager.endSyncing();
        }
    }

    private static boolean syncImpl(Context context, SQLiteDatabase sQLiteDatabase, boolean z) {
        GoogleSignInAccount lastSignedInAccount = GoogleSignIn.getLastSignedInAccount(context);
        if (lastSignedInAccount == null) {
            return false;
        }
        SyncManager syncManager = SyncManager.getInstance(context);
        boolean zShouldNextSyncForceRefresh = syncManager.shouldNextSyncForceRefresh();
        String deviceId = syncManager.getDeviceId();
        SharedPreferences preferences = syncManager.getPreferences();
        Drive driveBuildDriveService = SyncUtils.buildDriveService(context, lastSignedInAccount);
        try {
            FileList fileListExecute = driveBuildDriveService.files().list().setSpaces(DRIVE_SPACE).setFields("files(id,name,mimeType,createdTime,modifiedTime)").execute();
            HashSet<String> existingDevices = new HashSet<>();
            HashMap<String, Long> deviceTimestamps = new HashMap<>();
            Cursor cursorQuery = sQLiteDatabase.query(SyncDevicesTable.TABLE_NAME, new String[]{"device_id", SyncDevicesTable.COLUMN_LAST_TIMESTAMP}, null, null, null, null, null);
            while (cursorQuery.moveToNext()) {
                existingDevices.add(cursorQuery.getString(0));
                deviceTimestamps.put(cursorQuery.getString(0), cursorQuery.getLong(1));
            }
            cursorQuery.close();
            HashSet<String> remoteDevices = new HashSet<>();
            String myDeviceFileId = null;
            for (File file : fileListExecute.getFiles()) {
                if (MANIFEST_MIME_TYPE.equals(file.getMimeType())) {
                    String name = file.getName();
                    String id2 = file.getId();
                    remoteDevices.add(name);
                    if (deviceId.equals(name)) {
                        myDeviceFileId = id2;
                    } else {
                        String pathForDevice = getPathForDevice(context, name);
                        long value = file.getModifiedTime() != null ? file.getModifiedTime().getValue() : 0L;
                        boolean shouldDownload = true;
                        if (deviceTimestamps.containsKey(name) && value == deviceTimestamps.get(name).longValue()) {
                            if (!zShouldNextSyncForceRefresh) {
                                shouldDownload = false;
                            }
                        }
                        if (!shouldDownload || SyncUtils.download(driveBuildDriveService, id2, pathForDevice)) {
                            try {
                                SQLiteDatabase sQLiteDatabaseOpenDatabase = SQLiteDatabase.openDatabase(pathForDevice, null, SQLiteDatabase.OPEN_READONLY);
                                try {
                                    String metadata = getMetadata(sQLiteDatabaseOpenDatabase, METADATA_DEVICE_MODEL);
                                    int metadataInt = getMetadataInt(sQLiteDatabaseOpenDatabase, METADATA_MIN_VERSION, 0);
                                    if (93 < metadataInt) {
                                        Log.d(TAG, "App is too old to sync device (minVersion=" + metadataInt + ".)");
                                        sQLiteDatabaseOpenDatabase.close();
                                    } else {
                                        Log.d(TAG, "Syncing " + metadata);
                                        syncFromManifest(sQLiteDatabase, sQLiteDatabaseOpenDatabase);
                                        sQLiteDatabaseOpenDatabase.close();
                                        if (!existingDevices.contains(name)) {
                                            long createdTime = file.getCreatedTime() != null ? file.getCreatedTime().getValue() : 0L;
                                            addDeviceToDb(name, metadata, createdTime, value, sQLiteDatabase);
                                        } else {
                                            ContentValues contentValues = new ContentValues();
                                            contentValues.put(SyncDevicesTable.COLUMN_LAST_TIMESTAMP, Long.valueOf(value));
                                            sQLiteDatabase.update(SyncDevicesTable.TABLE_NAME, contentValues, "device_id=?", new String[]{name});
                                        }
                                    }
                                } catch (SQLiteException e) {
                                    Log.e(TAG, "Failed to read metadata.", e);
                                    sQLiteDatabaseOpenDatabase.close();
                                }
                            } catch (SQLiteCantOpenDatabaseException unused) {
                            }
                        }
                    }
                }
            }
            if (!existingDevices.contains(deviceId)) {
                addDeviceToDb(deviceId, Build.MODEL, System.currentTimeMillis(), 0L, sQLiteDatabase);
            }
            if (z) {
                synchronized (sPublicManifestLock) {
                    java.io.File fileBuildPublicManifest = buildPublicManifest(context, sQLiteDatabase);
                    if (fileBuildPublicManifest != null) {
                        FileContent fileContent = new FileContent(MANIFEST_MIME_TYPE, fileBuildPublicManifest);
                        if (myDeviceFileId != null) {
                            try {
                                driveBuildDriveService.files().update(myDeviceFileId, null, fileContent).execute();
                            } catch (IOException e2) {
                                Log.e(TAG, "Failed to update manifest", e2);
                            }
                        } else {
                            File file2 = new File();
                            file2.setName(deviceId);
                            file2.setParents(Collections.singletonList(DRIVE_SPACE));
                            String id = null;
                            try {
                                id = driveBuildDriveService.files().create(file2, fileContent).setFields("id").execute().getId();
                            } catch (IOException e3) {
                                Log.e(TAG, "Failed to create manifest", e3);
                            }
                            if (id != null) {
                                preferences.edit().putString(PREF_DEVICE_FILE_ID, id).apply();
                            }
                        }
                    }
                }
            }
            existingDevices.removeAll(remoteDevices);
            for (String str5 : existingDevices) {
                sQLiteDatabase.delete(SyncDevicesTable.TABLE_NAME, "device_id=?", new String[]{str5});
                java.io.File file3 = new java.io.File(getPathForDevice(context, str5));
                if (file3.exists() && !file3.delete()) {
                    Log.e(TAG, "Failed to delete " + file3.getAbsolutePath());
                }
            }
            return true;
        } catch (IOException e4) {
            Log.e(TAG, "Failed to get file list.", e4);
            return false;
        }
    }

    public static void softSync(Context context, SQLiteDatabase sQLiteDatabase) {
        SyncManager syncManager = SyncManager.getInstance(context);
        syncManager.startSyncing(true);
        try {
            softSyncImpl(context, sQLiteDatabase, syncManager);
        } finally {
            syncManager.endSyncing();
        }
    }

    private static void softSyncImpl(Context context, SQLiteDatabase sQLiteDatabase, SyncManager syncManager) {
        Cursor cursorQuery = sQLiteDatabase.query(SyncDevicesTable.TABLE_NAME, new String[]{"device_id", SyncDevicesTable.COLUMN_LAST_TIMESTAMP}, null, null, null, null, null);
        String deviceId = syncManager.getDeviceId();
        while (cursorQuery.moveToNext()) {
            String string = cursorQuery.getString(0);
            if (!deviceId.equals(string)) {
                try {
                    SQLiteDatabase sQLiteDatabaseOpenDatabase = SQLiteDatabase.openDatabase(getPathForDevice(context, string), null, 1);
                    try {
                        if (93 < getMetadataInt(sQLiteDatabaseOpenDatabase, METADATA_MIN_VERSION, 0)) {
                            sQLiteDatabaseOpenDatabase.close();
                        } else {
                            syncFromManifest(sQLiteDatabase, sQLiteDatabaseOpenDatabase);
                            sQLiteDatabaseOpenDatabase.close();
                        }
                    } catch (SQLiteException e) {
                        Log.e(TAG, "Failed to read metadata.", e);
                        sQLiteDatabaseOpenDatabase.close();
                    }
                } catch (SQLiteCantOpenDatabaseException unused) {
                }
            }
        }
        cursorQuery.close();
    }

    private static String getPathForDevice(Context context, String str) {
        return new java.io.File(context.getFilesDir(), "sync_" + str + ".db").getAbsolutePath();
    }

    
    
    
    
    private static void pushPublicManifest(Context context) {
        GoogleSignInAccount lastSignedInAccount = GoogleSignIn.getLastSignedInAccount(context);
        if (lastSignedInAccount == null) {
            return;
        }
        SyncManager syncManager = SyncManager.getInstance(context);
        SharedPreferences preferences = syncManager.getPreferences();
        String fileId = preferences.getString(PREF_DEVICE_FILE_ID, null);
        java.io.File databasePath = context.getDatabasePath(PUBLIC_MANIFEST_NAME);
        if (!databasePath.exists()) {
            Log.e(TAG, "Can't push, local file doesn't exist.");
            return;
        }
        Drive driveBuildDriveService = SyncUtils.buildDriveService(context, lastSignedInAccount);
        FileContent fileContent = new FileContent(MANIFEST_MIME_TYPE, databasePath);
        if (fileId != null) {
            try {
                driveBuildDriveService.files().update(fileId, null, fileContent).execute();
            } catch (IOException e) {
                Log.e(TAG, "Failed to update manifest", e);
                if ((e instanceof GoogleJsonResponseException) && ((GoogleJsonResponseException) e).getDetails().getCode() == 404) {
                    fileId = null;
                }
            }
        }
        if (fileId == null) {
            File file2 = new File();
            file2.setName(syncManager.getDeviceId());
            file2.setParents(Collections.singletonList(DRIVE_SPACE));
            try {
                fileId = driveBuildDriveService.files().create(file2, fileContent).setFields("id").execute().getId();
                if (fileId != null) {
                    preferences.edit().putString(PREF_DEVICE_FILE_ID, fileId).apply();
                }
            } catch (IOException e2) {
                Log.e(TAG, "Failed to create manifest", e2);
            }
        }
    }

    private static java.io.File buildPublicManifest(Context context, SQLiteDatabase sQLiteDatabase) {
        java.io.File databasePath = context.getDatabasePath(PUBLIC_MANIFEST_NAME);
        if (databasePath.exists() && !databasePath.delete()) {
            Log.e(TAG, "Failed to delete public manifest.");
            return null;
        }
        DatabaseOpenHelper databaseOpenHelper = new DatabaseOpenHelper(context, PUBLIC_MANIFEST_NAME);
        SQLiteDatabase writableDatabase = databaseOpenHelper.getWritableDatabase();
        writableDatabase.beginTransaction();
        try {
            writableDatabase.delete(ThemesTable.TABLE_NAME, null, null);
            writableDatabase.execSQL("CREATE TABLE metadata (k text, v text);");
            putMetadata(writableDatabase, METADATA_DEVICE_MODEL, Build.MODEL);
            putMetadata(writableDatabase, METADATA_VERSION_CODE, Integer.toString(93));
            putMetadata(writableDatabase, METADATA_VERSION_NAME, BuildConfig.VERSION_NAME);
            putMetadata(writableDatabase, "timestamp", Long.toString(System.currentTimeMillis()));
            writableDatabase.setTransactionSuccessful();
            writableDatabase.endTransaction();
            writableDatabase.beginTransaction();
            try {
                copyTablesForSync(sQLiteDatabase, writableDatabase);
                writableDatabase.setTransactionSuccessful();
                writableDatabase.endTransaction();
                databaseOpenHelper.close();
                return databasePath;
            } catch (Throwable th) {
                writableDatabase.endTransaction();
                throw th;
            }
        } catch (Throwable th2) {
            writableDatabase.endTransaction();
            throw th2;
        }
    }

    private static void putMetadata(SQLiteDatabase sQLiteDatabase, String str, String str2) {
        ContentValues contentValues = new ContentValues();
        contentValues.put("k", str);
        contentValues.put("v", str2);
        sQLiteDatabase.insert("metadata", null, contentValues);
    }

    private static String getMetadata(SQLiteDatabase sQLiteDatabase, String str) {
        Cursor cursorRawQuery = sQLiteDatabase.rawQuery("SELECT v FROM metadata WHERE k=?", new String[]{str});
        try {
            if (cursorRawQuery.moveToNext()) {
                return cursorRawQuery.getString(0);
            }
            return null;
        } finally {
            cursorRawQuery.close();
        }
    }

    private static int getMetadataInt(SQLiteDatabase sQLiteDatabase, String str, int i) {
        Cursor cursorRawQuery = sQLiteDatabase.rawQuery("SELECT v FROM metadata WHERE k=?", new String[]{str});
        try {
            return cursorRawQuery.moveToNext() ? Integer.parseInt(cursorRawQuery.getString(0)) : i;
        } finally {
            cursorRawQuery.close();
        }
    }

    private static void addDeviceToDb(String str, String str2, long j, long j2, SQLiteDatabase sQLiteDatabase) {
        ContentValues contentValues = new ContentValues();
        contentValues.put("device_id", str);
        contentValues.put(SyncDevicesTable.COLUMN_MODEL, str2);
        contentValues.put("added_date", Long.valueOf(j));
        contentValues.put(SyncDevicesTable.COLUMN_LAST_TIMESTAMP, Long.valueOf(j2));
        sQLiteDatabase.insert(SyncDevicesTable.TABLE_NAME, null, contentValues);
    }

    private static void syncFromManifest(SQLiteDatabase sQLiteDatabase, SQLiteDatabase sQLiteDatabase2) {
        sQLiteDatabase.beginTransaction();
        try {
            try {
                HashMap map = new HashMap();
                for (SyncDataDefinition syncDataDefinition : DEFINITIONS) {
                    LongSparseArray longSparseArray = new LongSparseArray();
                    map.put(syncDataDefinition.tableName, longSparseArray);
                    syncDataDefinition(sQLiteDatabase, sQLiteDatabase2, syncDataDefinition, map, longSparseArray);
                }
                sQLiteDatabase.setTransactionSuccessful();
            } catch (Exception e) {
                Log.e(TAG, "Sync with device failed", e);
            }
        } finally {
            sQLiteDatabase.endTransaction();
        }
    }

    public static void syncFromManifestForTest(SQLiteDatabase sQLiteDatabase, SQLiteDatabase sQLiteDatabase2, SyncDataDefinition... syncDataDefinitionArr) {
        sQLiteDatabase.beginTransaction();
        try {
            HashMap map = new HashMap();
            for (SyncDataDefinition syncDataDefinition : syncDataDefinitionArr) {
                LongSparseArray longSparseArray = new LongSparseArray();
                map.put(syncDataDefinition.tableName, longSparseArray);
                syncDataDefinition(sQLiteDatabase, sQLiteDatabase2, syncDataDefinition, map, longSparseArray);
            }
            sQLiteDatabase.setTransactionSuccessful();
        } finally {
            sQLiteDatabase.endTransaction();
        }
    }

    public static void syncDataDefinition(SQLiteDatabase sQLiteDatabase, SQLiteDatabase sQLiteDatabase2, SyncDataDefinition syncDataDefinition, Map<String, LongSparseArray<Long>> map, LongSparseArray<Long> longSparseArray) {
        int i;
        char c;
        boolean z;
        Cursor cursorQuery = sQLiteDatabase2.query(syncDataDefinition.tableName, null, null, null, null, null, null);
        StringBuilder sb = new StringBuilder();
        sb.append(syncDataDefinition.syncIdKey);
        String str = "=?";
        sb.append("=?");
        String string = sb.toString();
        while (cursorQuery.moveToNext()) {
            String string2 = cursorQuery.getString(cursorQuery.getColumnIndexOrThrow(syncDataDefinition.syncIdKey));
            if (string2 == null) {
                Log.e(TAG, "Sync ID is null for row " + cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("_id")) + " in table " + syncDataDefinition.tableName);
            } else {
                String[] strArr = {string2};
                String str2 = str;
                int i2 = 3;
                Cursor cursorQuery2 = sQLiteDatabase.query(syncDataDefinition.tableName, null, string, strArr, null, null, null, null);
                if (!cursorQuery2.moveToNext()) {
                    cursorQuery2.close();
                    if (!syncDataDefinition.modifyOnly && !wasRowDeleted(sQLiteDatabase, string2)) {
                        addForeignRow(sQLiteDatabase, cursorQuery, syncDataDefinition, map, longSparseArray);
                    }
                } else {
                    longSparseArray.put(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("_id")), Long.valueOf(cursorQuery2.getLong(cursorQuery2.getColumnIndexOrThrow("_id"))));
                    ContentValues contentValues = new ContentValues();
                    Iterator<SyncDataDefinition.Column> it = syncDataDefinition.columns.iterator();
                    while (true) {
                        if (!it.hasNext()) {
                            i = 1;
                            c = 0;
                            z = false;
                            break;
                        }
                        SyncDataDefinition.Column next = it.next();
                        if (next.customSyncMethod != null) {
                            next.customSyncMethod.doSync(cursorQuery2, cursorQuery, contentValues, map, next);
                        } else if (!next.immutable && !contentValues.containsKey(next.key)) {
                            if (next.type == 0) {
                                long j = cursorQuery2.getLong(cursorQuery2.getColumnIndexOrThrow(next.timestampKey));
                                long j2 = cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(next.timestampKey));
                                if (j2 > j) {
                                    addColToContentValues(cursorQuery, contentValues, cursorQuery.getColumnIndex(next.key));
                                    contentValues.put(next.timestampKey, Long.valueOf(j2));
                                }
                            } else {
                                i = 1;
                                if (next.type == 1) {
                                    syncTimestamp(cursorQuery2, cursorQuery, contentValues, next.key, false);
                                } else {
                                    c = 0;
                                    if (next.type == 2) {
                                        syncTimestamp(cursorQuery2, cursorQuery, contentValues, next.key, true);
                                    } else if (next.type == i2) {
                                        long j3 = cursorQuery2.getLong(cursorQuery2.getColumnIndexOrThrow(next.timestampKey));
                                        long j4 = cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(next.timestampKey));
                                        LongSparseArray<Long> longSparseArray2 = map.get(next.table);
                                        if (j4 > j3) {
                                            Long l = longSparseArray2.get(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(next.key)));
                                            if (l == null) {
                                                z = true;
                                                break;
                                            } else {
                                                contentValues.put(next.key, l);
                                                contentValues.put(next.timestampKey, Long.valueOf(j4));
                                            }
                                        }
                                    }
                                }
                                i2 = 3;
                            }
                            i2 = 3;
                        }
                    }
                    if (z) {
                        cursorQuery2.close();
                        sQLiteDatabase.delete(syncDataDefinition.tableName, string, strArr);
                    } else {
                        if (contentValues.size() > 0) {
                            long j5 = cursorQuery2.getInt(cursorQuery2.getColumnIndexOrThrow("_id"));
                            String str3 = syncDataDefinition.tableName;
                            String[] strArr2 = new String[i];
                            strArr2[c] = String.valueOf(j5);
                            sQLiteDatabase.update(str3, contentValues, "_id=?", strArr2);
                        }
                        cursorQuery2.close();
                    }
                }
                str = str2;
            }
        }
        String str4 = str;
        int i3 = 2;
        cursorQuery.close();
        if (syncDataDefinition.modifyOnly) {
            return;
        }
        Cursor cursorQuery3 = sQLiteDatabase2.query(SyncDeletionsTable.TABLE_NAME, new String[]{SyncDeletionsTable.COLUMN_TABLE, SyncDeletionsTable.COLUMN_SYNC_ID, "device_id", "timestamp"}, "table_name=?", new String[]{syncDataDefinition.tableName}, null, null, null);
        while (cursorQuery3.moveToNext()) {
            String string3 = cursorQuery3.getString(0);
            String string4 = cursorQuery3.getString(1);
            String string5 = cursorQuery3.getString(i3);
            long j6 = cursorQuery3.getLong(3);
            if (syncDataDefinition.fixedSyncIds != null && syncDataDefinition.fixedSyncIds.contains(string4)) {
                Log.d(TAG, "Deletion with fixed sync ID. Skipping...");
            } else {
                if (!wasRowDeleted(sQLiteDatabase, string4)) {
                    ContentValues contentValues2 = new ContentValues();
                    contentValues2.put(SyncDeletionsTable.COLUMN_TABLE, syncDataDefinition.tableName);
                    contentValues2.put(SyncDeletionsTable.COLUMN_SYNC_ID, string4);
                    contentValues2.put("device_id", string5);
                    contentValues2.put("timestamp", Long.valueOf(j6));
                    sQLiteDatabase.insert(SyncDeletionsTable.TABLE_NAME, null, contentValues2);
                }
                if (doesRowExist(sQLiteDatabase, string3, syncDataDefinition.syncIdKey, string4)) {
                    sQLiteDatabase.delete(syncDataDefinition.tableName, syncDataDefinition.syncIdKey + str4, new String[]{string4});
                }
                i3 = 2;
            }
        }
        cursorQuery3.close();
    }

    private static void addForeignRow(SQLiteDatabase sQLiteDatabase, Cursor cursor, SyncDataDefinition syncDataDefinition, Map<String, LongSparseArray<Long>> map, LongSparseArray<Long> longSparseArray) {
        ContentValues contentValues = new ContentValues();
        addColToContentValues(cursor, contentValues, syncDataDefinition.syncIdKey);
        if (syncDataDefinition.timestampKey != null) {
            addColToContentValues(cursor, contentValues, syncDataDefinition.timestampKey);
        }
        for (SyncDataDefinition.Column column : syncDataDefinition.columns) {
            if (column.type == 3) {
                Long l = map.get(column.table).get(cursor.getLong(cursor.getColumnIndexOrThrow(column.key)));
                if (l == null) {
                    return;
                } else {
                    contentValues.put(column.key, l);
                }
            } else {
                addColToContentValues(cursor, contentValues, column.key);
            }
            if (column.timestampKey != null) {
                addColToContentValues(cursor, contentValues, column.timestampKey);
            }
        }
        long jInsert = sQLiteDatabase.insert(syncDataDefinition.tableName, null, contentValues);
        if (jInsert > -1) {
            longSparseArray.put(cursor.getLong(cursor.getColumnIndexOrThrow("_id")), Long.valueOf(jInsert));
        }
    }

    private static void syncTimestamp(Cursor cursor, Cursor cursor2, ContentValues contentValues, String str, boolean z) {
        long j = cursor.getLong(cursor.getColumnIndexOrThrow(str));
        long j2 = cursor2.getLong(cursor2.getColumnIndexOrThrow(str));
        if (!z && j2 > j) {
            contentValues.put(str, Long.valueOf(j2));
        } else {
            if (!z || j2 >= j) {
                return;
            }
            contentValues.put(str, Long.valueOf(j2));
        }
    }

    private static boolean wasRowDeleted(SQLiteDatabase sQLiteDatabase, String str) {
        Cursor cursorQuery = sQLiteDatabase.query(SyncDeletionsTable.TABLE_NAME, null, "sync_id=?", new String[]{str}, null, null, null);
        try {
            return cursorQuery.moveToNext();
        } finally {
            cursorQuery.close();
        }
    }

    private static boolean doesRowExist(SQLiteDatabase sQLiteDatabase, String str, String str2, String str3) {
        Cursor cursorQuery = sQLiteDatabase.query(str, null, str2 + "=?", new String[]{str3}, null, null, null);
        try {
            return cursorQuery.moveToNext();
        } finally {
            cursorQuery.close();
        }
    }

    private static void copyTablesForSync(SQLiteDatabase sQLiteDatabase, SQLiteDatabase sQLiteDatabase2) {
        for (String str : TABLES_TO_COPY) {
            copyTableForSync(sQLiteDatabase, sQLiteDatabase2, str);
        }
    }

    private static void addColToContentValues(Cursor cursor, ContentValues contentValues, int i) {
        String columnName = cursor.getColumnName(i);
        int type = cursor.getType(i);
        if (type == 0) {
            contentValues.putNull(columnName);
            return;
        }
        if (type == 1) {
            contentValues.put(columnName, Long.valueOf(cursor.getLong(i)));
            return;
        }
        if (type == 2) {
            contentValues.put(columnName, Double.valueOf(cursor.getDouble(i)));
        } else if (type == 3) {
            contentValues.put(columnName, cursor.getString(i));
        } else {
            if (type != 4) {
                return;
            }
            contentValues.put(columnName, cursor.getBlob(i));
        }
    }

    private static void addColToContentValues(Cursor cursor, ContentValues contentValues, String str) {
        int columnIndexOrThrow = cursor.getColumnIndexOrThrow(str);
        int type = cursor.getType(columnIndexOrThrow);
        if (type == 0) {
            contentValues.putNull(str);
            return;
        }
        if (type == 1) {
            contentValues.put(str, Long.valueOf(cursor.getLong(columnIndexOrThrow)));
            return;
        }
        if (type == 2) {
            contentValues.put(str, Double.valueOf(cursor.getDouble(columnIndexOrThrow)));
        } else if (type == 3) {
            contentValues.put(str, cursor.getString(columnIndexOrThrow));
        } else {
            if (type != 4) {
                return;
            }
            contentValues.put(str, cursor.getBlob(columnIndexOrThrow));
        }
    }

    private static void copyTableForSync(SQLiteDatabase sQLiteDatabase, SQLiteDatabase sQLiteDatabase2, String str) {
        Cursor cursorQuery = sQLiteDatabase.query(str, null, null, null, null, null, null);
        ContentValues contentValues = new ContentValues();
        while (cursorQuery.moveToNext()) {
            for (int i = 0; i < cursorQuery.getColumnCount(); i++) {
                addColToContentValues(cursorQuery, contentValues, i);
            }
            sQLiteDatabase2.insert(str, null, contentValues);
            contentValues.clear();
        }
        cursorQuery.close();
    }

    public static void buildAndPush(Context context) {
        synchronized (sPublicManifestLock) {
            if (buildPublicManifest(context, DatabaseProvider.getDatabase(context)) != null) {
                pushPublicManifest(context);
            }
        }
    }
}
