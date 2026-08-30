package id.my.rgmtrv.lithium_alt.library;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.util.Log;
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider;
import id.my.rgmtrv.lithium_alt.db.LibraryFoldersTable;
import java.util.ArrayList;
import java.util.List;

public class LibraryFolderRepository {
    private static final String TAG = "LibraryFolderRepo";

    public static List<LibraryFolder> getFolders(Context context) {
        List<LibraryFolder> folders = new ArrayList<>();
        SQLiteDatabase db = DatabaseProvider.getDatabase(context);
        try (Cursor cursor = db.query(LibraryFoldersTable.TABLE_NAME, new String[]{"_id", LibraryFoldersTable.COLUMN_FOLDER}, null, null, null, null, "_id ASC")) {
            while (cursor.moveToNext()) {
                long id = cursor.getLong(0);
                String folderStr = cursor.getString(1);
                LibraryFolder folder = LibraryFolder.fromDatabase(id, folderStr, context);
                if (folder != null) {
                    folders.add(folder);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to get library folders", e);
        }
        return folders;
    }

    public static LibraryFolder addFolder(Context context, Uri treeUri) {
        if (treeUri == null) return null;

        try {
            int flags = Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
            context.getContentResolver().takePersistableUriPermission(treeUri, flags);
        } catch (SecurityException e) {
            Log.w(TAG, "Failed to take persistable URI permission for " + treeUri, e);
        }

        String uriString = treeUri.toString();
        SQLiteDatabase db = DatabaseProvider.getDatabase(context);

        try (Cursor cursor = db.query(LibraryFoldersTable.TABLE_NAME, new String[]{"_id"}, "folder=?", new String[]{uriString}, null, null, null)) {
            if (cursor.moveToFirst()) {
                return LibraryFolder.fromDatabase(cursor.getLong(0), uriString, context);
            }
        }

        ContentValues cv = new ContentValues();
        cv.put(LibraryFoldersTable.COLUMN_FOLDER, uriString);
        long id = db.insert(LibraryFoldersTable.TABLE_NAME, null, cv);
        return LibraryFolder.fromDatabase(id, uriString, context);
    }

    public static LibraryFolder addLegacyFolder(Context context, String path) {
        if (path == null || path.trim().isEmpty()) return null;
        String cleanPath = path.trim();
        SQLiteDatabase db = DatabaseProvider.getDatabase(context);

        try (Cursor cursor = db.query(LibraryFoldersTable.TABLE_NAME, new String[]{"_id"}, "folder=?", new String[]{cleanPath}, null, null, null)) {
            if (cursor.moveToFirst()) {
                return LibraryFolder.fromDatabase(cursor.getLong(0), cleanPath, context);
            }
        }

        ContentValues cv = new ContentValues();
        cv.put(LibraryFoldersTable.COLUMN_FOLDER, cleanPath);
        long id = db.insert(LibraryFoldersTable.TABLE_NAME, null, cv);
        return LibraryFolder.fromDatabase(id, cleanPath, context);
    }

    public static void removeFolder(Context context, LibraryFolder folder) {
        if (folder == null) return;
        SQLiteDatabase db = DatabaseProvider.getDatabase(context);
        db.delete(LibraryFoldersTable.TABLE_NAME, "_id=?", new String[]{String.valueOf(folder.getId())});

        if (folder.isSaf()) {
            try {
                Uri uri = Uri.parse(folder.getUriOrPath());
                int flags = Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
                context.getContentResolver().releasePersistableUriPermission(uri, flags);
            } catch (Exception e) {
                Log.w(TAG, "Failed to release persistable URI permission for " + folder.getUriOrPath(), e);
            }
        }
    }

    public static void removeAllFolders(Context context) {
        List<LibraryFolder> folders = getFolders(context);
        for (LibraryFolder folder : folders) {
            removeFolder(context, folder);
        }
    }
}
