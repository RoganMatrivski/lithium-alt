package id.my.rgmtrv.lithium_alt.library

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider
import id.my.rgmtrv.lithium_alt.db.LibraryFoldersTable
import id.my.rgmtrv.lithium_alt.storage.CloudStorageConfig

object LibraryFolderRepository {
    private const val TAG = "LibraryFolderRepo"

    @JvmStatic
    fun getFolders(context: Context): List<LibraryFolder> {
        val folders = mutableListOf<LibraryFolder>()
        val db = DatabaseProvider.getDatabase(context)
        try {
            db.query(
                LibraryFoldersTable.TABLE_NAME,
                arrayOf("_id", LibraryFoldersTable.COLUMN_FOLDER),
                null,
                null,
                null,
                null,
                "_id ASC"
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    val folderStr = cursor.getString(1)
                    val folder = LibraryFolder.fromDatabase(id, folderStr, context)
                    if (folder != null) {
                        folders.add(folder)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get library folders", e)
        }
        return folders
    }

    @JvmStatic
    fun addFolder(context: Context, treeUri: Uri?): LibraryFolder? {
        if (treeUri == null) return null

        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(treeUri, flags)
        } catch (e: SecurityException) {
            Log.w(TAG, "Failed to take persistable URI permission for $treeUri", e)
        }

        val uriString = treeUri.toString()
        val db = DatabaseProvider.getDatabase(context)

        db.query(
            LibraryFoldersTable.TABLE_NAME,
            arrayOf("_id"),
            "folder=?",
            arrayOf(uriString),
            null,
            null,
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return LibraryFolder.fromDatabase(cursor.getLong(0), uriString, context)
            }
        }

        val cv = ContentValues().apply {
            put(LibraryFoldersTable.COLUMN_FOLDER, uriString)
        }
        val id = db.insert(LibraryFoldersTable.TABLE_NAME, null, cv)
        return LibraryFolder.fromDatabase(id, uriString, context)
    }

    @JvmStatic
    fun addLegacyFolder(context: Context, path: String?): LibraryFolder? {
        if (path == null || path.trim().isEmpty()) return null
        val cleanPath = path.trim()
        val db = DatabaseProvider.getDatabase(context)

        db.query(
            LibraryFoldersTable.TABLE_NAME,
            arrayOf("_id"),
            "folder=?",
            arrayOf(cleanPath),
            null,
            null,
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return LibraryFolder.fromDatabase(cursor.getLong(0), cleanPath, context)
            }
        }

        val cv = ContentValues().apply {
            put(LibraryFoldersTable.COLUMN_FOLDER, cleanPath)
        }
        val id = db.insert(LibraryFoldersTable.TABLE_NAME, null, cv)
        return LibraryFolder.fromDatabase(id, cleanPath, context)
    }

    @JvmStatic
    fun addCloudFolder(context: Context, config: CloudStorageConfig): LibraryFolder? {
        val uriString = config.rootUri
        val db = DatabaseProvider.getDatabase(context)

        db.query(
            LibraryFoldersTable.TABLE_NAME,
            arrayOf("_id"),
            "folder=?",
            arrayOf(uriString),
            null,
            null,
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return LibraryFolder.fromDatabase(cursor.getLong(0), uriString, context)
            }
        }

        val cv = ContentValues().apply {
            put(LibraryFoldersTable.COLUMN_FOLDER, uriString)
        }
        val id = db.insert(LibraryFoldersTable.TABLE_NAME, null, cv)
        return LibraryFolder.fromDatabase(id, uriString, context)
    }

    @JvmStatic
    fun removeFolder(context: Context, folder: LibraryFolder?) {
        if (folder == null) return
        val db = DatabaseProvider.getDatabase(context)
        db.delete(
            LibraryFoldersTable.TABLE_NAME,
            "_id=?",
            arrayOf(folder.id.toString())
        )

        if (folder.isSaf) {
            try {
                val uri = Uri.parse(folder.uriOrPath)
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.releasePersistableUriPermission(uri, flags)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to release persistable URI permission for ${folder.uriOrPath}", e)
            }
        }
    }

    @JvmStatic
    fun removeAllFolders(context: Context) {
        val folders = getFolders(context)
        for (folder in folders) {
            removeFolder(context, folder)
        }
    }
}
