package id.my.rgmtrv.lithium_alt.library

import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Process
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.ContextCompat
import id.my.rgmtrv.lithium_alt.db.BooksTable
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider
import id.my.rgmtrv.lithium_alt.exceptions.BookLoadException
import id.my.rgmtrv.lithium_alt.storage.RemoteBookItem
import id.my.rgmtrv.lithium_alt.storage.StorageProviderFactory
import id.my.rgmtrv.lithium_alt.sync.SyncManager
import id.my.rgmtrv.lithium_alt.sync.SyncRunner
import id.my.rgmtrv.lithium_alt.util.Utils
import kotlinx.coroutines.runBlocking
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream
import java.io.Serializable
import java.util.ArrayList

class LibraryUpdate private constructor(
    private val mContext: Context,
    private val mListener: Listener,
    private val mForced: Boolean
) : Thread(TAG) {

    private var mCancelled: Boolean = false
    private var mGroupTime: Long = 0
    private val mHandler: Handler = Handler()
    private var mLibrary: LibraryManager? = null
    private var mResult: Result = Result()
    private var mScanFailureRetryMap: MutableMap<String, Boolean> = HashMap()
    private var mUseMediaStore: Boolean = !mForced

    interface Listener {
        fun onLibraryUpdateAddedBook()
        fun onLibraryUpdateDone(result: Result)
        fun onLibraryUpdateFoundBook()
    }

    override fun run() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
        val resultRunUpdate = runUpdate()
        mHandler.post {
            mListener.onLibraryUpdateDone(resultRunUpdate)
        }
        synchronized(sCurrentUpdateLock) {
            sCurrentUpdate = null
        }
    }

    private fun runUpdate(): Result {
        val configuredFolders = LibraryFolderRepository.getFolders(mContext)
        if (configuredFolders.isEmpty()) {
            if (Build.VERSION.SDK_INT < 30 && ContextCompat.checkSelfPermission(mContext, "android.permission.READ_EXTERNAL_STORAGE") != PackageManager.PERMISSION_GRANTED) {
                return Result()
            }
        }

        val database = DatabaseProvider.getDatabase(mContext)
        val startTime = System.currentTimeMillis()
        mGroupTime = startTime
        val libraryManager = LibraryManager(mContext, database)
        mLibrary = libraryManager
        val scanFailureRetryMap = libraryManager.scanFailureRetryMap
        mScanFailureRetryMap = scanFailureRetryMap
        val it = scanFailureRetryMap.keys.iterator()
        while (it.hasNext()) {
            val next = it.next()
            if (!exists(next)) {
                it.remove()
                mLibrary?.clearScanFailure(next)
            }
        }

        mResult = Result()

        if (configuredFolders.isNotEmpty()) {
            for (folder in configuredFolders) {
                if (mCancelled) break
                if (folder.isCloud) {
                    addBooksFromCloudFolder(folder, database)
                } else if (folder.isSaf) {
                    addBooksFromSafFolder(folder, database)
                } else {
                    val folderFile = File(folder.uriOrPath)
                    if (folderFile.exists() && folderFile.isDirectory) {
                        addBooksFromFolder(folderFile, folder.uriOrPath, database)
                    }
                }
            }
        } else {
            if (mUseMediaStore) {
                addBooksFromStore("external", database)
            }
            if (!mUseMediaStore) {
                val externalStorageState = Environment.getExternalStorageState()
                if (Environment.MEDIA_MOUNTED == externalStorageState || Environment.MEDIA_MOUNTED_READ_ONLY == externalStorageState) {
                    addBooksFromFolder(Environment.getExternalStorageDirectory(), Environment.getExternalStorageDirectory().absolutePath, database)
                } else {
                    Log.d(TAG, "External storage is not available.")
                }
            }
        }

        val projection = arrayOf("_id", "file_path", BooksTable.COLUMN_COVER, BooksTable.COLUMN_TITLE, BooksTable.COLUMN_HASH, "hidden", BooksTable.COLUMN_LIBRARY_VERSION)
        database.query(BooksTable.TABLE_NAME, projection, null, null, null, null, null).use { cursor ->
            while (cursor.moveToNext()) {
                if (mCancelled) {
                    Log.d(TAG, "Library update cancelled.")
                    return Result()
                }
                val j = cursor.getLong(0)
                val string = cursor.getString(1)
                val i2 = cursor.getInt(6)
                val bookExists = exists(string)
                if (!mForced || bookExists) {
                    if (i2 < 3 && bookExists) {
                        Log.d(TAG, "Upgrading book $j from library version $i2")
                        upgradeIfNecessary(database, i2, cursor)
                        val contentValues = ContentValues().apply {
                            put(BooksTable.COLUMN_LIBRARY_VERSION, 3)
                        }
                        database.update(BooksTable.TABLE_NAME, contentValues, "_id=?", arrayOf(j.toString()))
                    }
                } else {
                    Log.d(TAG, "Deleting $j due to forced refresh and missing book: $string")
                    database.delete(BooksTable.TABLE_NAME, "_id=?", arrayOf(j.toString()))
                    mResult.removedIds.add(j)
                }
            }
        }

        if ((mForced || mResult.successfulCount > 0) && SyncManager.getInstance(mContext).isEnabled) {
            SyncRunner.softSync(mContext, database)
        }

        val folderDescription = if (configuredFolders.isNotEmpty()) {
            "configured folders (${configuredFolders.size})"
        } else if (mUseMediaStore) {
            "media store"
        } else {
            "filesystem"
        }
        Log.d(TAG, "Library update from $folderDescription took ${System.currentTimeMillis() - startTime}ms, $mResult.")
        return mResult
    }

    private fun exists(str: String?): Boolean {
        if (str == null) return false
        if (str.startsWith("content://")) {
            return try {
                mContext.contentResolver.query(
                    Uri.parse(str),
                    arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID),
                    null, null, null
                )?.use { it.moveToFirst() } ?: false
            } catch (e: Exception) {
                false
            }
        }
        if (str.startsWith("s3://") || str.startsWith("webdav://")) {
            return try {
                val provider = StorageProviderFactory.getProvider(mContext, str)
                runBlocking { provider.exists(str) }
            } catch (e: Exception) {
                true
            }
        }
        return File(str).exists()
    }

    private fun upgradeIfNecessary(sQLiteDatabase: SQLiteDatabase, i: Int, cursor: Cursor) {
        val j = cursor.getLong(0)
        val string = cursor.getString(1)
        val string2 = cursor.getString(2)
        var string3 = cursor.getString(4)
        if (i < 1) {
            if (string3 == null) {
                Log.d(TAG, "Computing missing hash for book '" + cursor.getString(3) + "'")
                string3 = getBookHash(string)
                if (string3 != null) {
                    val contentValues = ContentValues().apply {
                        put(BooksTable.COLUMN_HASH, string3)
                    }
                    sQLiteDatabase.update(BooksTable.TABLE_NAME, contentValues, "_id=?", arrayOf(j.toString()))
                }
            }
            if (string2 != null) {
                if (!File(string2).exists()) {
                    Log.d(TAG, "Missing cover for book '" + cursor.getString(3) + "', regenerating...")
                    if (string3 != null) {
                        mLibrary?.updateBookCover(string, string3)
                    }
                } else {
                    val absolutePath = mContext.cacheDir.absolutePath
                    if (string2.startsWith(absolutePath)) {
                        val strSubstring = string2.substring(absolutePath.length + 1)
                        val file = File(string2)
                        val file2 = File(mContext.filesDir, strSubstring)
                        if (Utils.copyFile(file, file2)) {
                            val contentValues2 = ContentValues().apply {
                                put(BooksTable.COLUMN_COVER, file2.absolutePath)
                            }
                            sQLiteDatabase.update(BooksTable.TABLE_NAME, contentValues2, "_id=?", arrayOf(j.toString()))
                            file.delete()
                        } else {
                            Log.e(TAG, "Failed to copy " + file.absolutePath + " to " + file2.absolutePath)
                        }
                    }
                }
            }
        }
        if (i >= 3 || string2 != null) {
            return
        }
        if (string3 != null) {
            mLibrary?.updateBookCover(string, string3)
        }
    }

    fun cancel() {
        mCancelled = true
    }

    private fun addBooksFromStore(str: String, sQLiteDatabase: SQLiteDatabase) {
        val uri = MediaStore.Files.getContentUri(str)
        val cursor = mContext.contentResolver.query(
            uri,
            arrayOf("_data"),
            "_data LIKE ?",
            arrayOf("%.epub"),
            null
        )
        if (cursor == null) {
            Log.e(TAG, "Media store query returned null. Reverting to filesystem.")
            mUseMediaStore = false
            return
        }
        cursor.use { c ->
            while (c.moveToNext()) {
                if (mCancelled) {
                    return
                }
                val string = c.getString(0)
                val file = File(string)
                if (file.exists() && !file.isDirectory) {
                    val folder = file.parent
                    addBookIfMissing(string, folder, sQLiteDatabase)
                }
            }
        }
    }

    private fun addBooksFromFolder(file: File, rootFolder: String, sQLiteDatabase: SQLiteDatabase) {
        val fileArrListFiles = file.listFiles() ?: return
        for (file2 in fileArrListFiles) {
            if (mCancelled) {
                return
            }
            if (file2.canRead()) {
                val absolutePath = file2.absolutePath
                if (file2.isDirectory) {
                    addBooksFromFolder(file2, rootFolder, sQLiteDatabase)
                } else if (absolutePath.lowercase().endsWith(".epub")) {
                    addBookIfMissing(absolutePath, rootFolder, sQLiteDatabase)
                }
            }
        }
    }

    private fun addBooksFromSafFolder(folder: LibraryFolder, database: SQLiteDatabase) {
        try {
            val treeUri = Uri.parse(folder.uriOrPath)
            SafTreeScanner.scanTree(mContext, treeUri) { document ->
                if (mCancelled) {
                    false
                } else {
                    addBookIfMissing(document.uri.toString(), folder.uriOrPath, database)
                    true
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed scanning SAF folder: " + folder.displayName, e)
        }
    }

    private fun addBooksFromCloudFolder(folder: LibraryFolder, database: SQLiteDatabase) {
        try {
            val provider = StorageProviderFactory.getProvider(mContext, folder.uriOrPath)
            val items: List<RemoteBookItem> = runBlocking { provider.listBooks(folder.uriOrPath) }
            for (item in items) {
                if (mCancelled) break
                addBookIfMissing(item.uriOrPath, folder.uriOrPath, database, item.eTagOrHash)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed scanning Cloud folder: " + folder.displayName, e)
        }
    }

    private fun addBookIfMissing(str: String, folder: String?, sQLiteDatabase: SQLiteDatabase, precomputedHash: String? = null) {
        val isRetry: Boolean
        if (hasFilePathBeenAdded(str, sQLiteDatabase)) {
            return
        }
        if (!mScanFailureRetryMap.containsKey(str) || mForced) {
            isRetry = false
        } else {
            if (mScanFailureRetryMap[str] != true) {
                return
            }
            Log.d(TAG, "Silently retrying $str.")
            isRetry = true
        }
        val bookHash = precomputedHash ?: getBookHash(str)
        if (bookHash == null) {
            Log.e(TAG, "Hash failed for path: $str")
            return
        }
        sQLiteDatabase.query(
            BooksTable.TABLE_NAME,
            arrayOf("_id", BooksTable.COLUMN_COPIED, "file_path"),
            "hash=?",
            arrayOf(bookHash),
            null, null, null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                val j = cursor.getLong(0)
                val isCopied = cursor.getInt(1) > 0
                val string = cursor.getString(2)
                val exists = exists(string)
                if (isCopied || !exists) {
                    val contentValues = ContentValues().apply {
                        put("file_path", str)
                        put("folder", folder ?: if (str.contains("/")) str.substring(0, str.lastIndexOf("/")) else str)
                        if (isCopied) {
                            put(BooksTable.COLUMN_COPIED, false)
                        }
                    }
                    sQLiteDatabase.update(BooksTable.TABLE_NAME, contentValues, "_id=?", arrayOf(j.toString()))
                    if (isCopied && !string.startsWith("content://") && !string.startsWith("s3://") && !string.startsWith("webdav://")) {
                        val file = File(string)
                        if (!file.delete()) {
                            Log.e(TAG, "Failed to delete copied book $string")
                        }
                    }
                    return
                }
            }
        }

        if (!isRetry) {
            mHandler.post { mListener.onLibraryUpdateFoundBook() }
        }
        if (addBookFromFile(str, folder, bookHash)) {
            mHandler.post { mListener.onLibraryUpdateAddedBook() }
            mResult.successfulCount++
        } else {
            mResult.failedCount++
        }
    }

    private fun hasFilePathBeenAdded(str: String, sQLiteDatabase: SQLiteDatabase): Boolean {
        sQLiteDatabase.query(
            BooksTable.TABLE_NAME,
            arrayOf("_id"),
            "file_path=?",
            arrayOf(str),
            null, null, null
        ).use { cursor ->
            return cursor.count > 0
        }
    }

    @Throws(IOException::class)
    private fun openStream(str: String): InputStream? {
        if (str.startsWith("s3://") || str.startsWith("webdav://")) {
            val provider = StorageProviderFactory.getProvider(mContext, str)
            return runBlocking { provider.openInputStream(str) }
        }
        if (str.startsWith("content://")) {
            return mContext.contentResolver.openInputStream(Uri.parse(str))
        }
        return FileInputStream(str)
    }

    private fun getBookHash(str: String): String? {
        if (str.startsWith("s3://") || str.startsWith("webdav://")) {
            return try {
                val provider = StorageProviderFactory.getProvider(mContext, str)
                runBlocking { provider.getBookHash(str) }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to get cloud book hash for: $str", e)
                null
            }
        }
        return try {
            openStream(str)?.use { inStream ->
                Utils.md5Hex(BufferedInputStream(inStream))
            }
        } catch (e: IOException) {
            Log.e(TAG, "Failed to compute MD5 hash for: $str", e)
            null
        }
    }

    private fun addBookFromFile(str: String, folder: String?, hash: String): Boolean {
        return try {
            val scanResult = mLibrary?.scanBook(str, folder, 0, hash, mGroupTime)
            if (scanResult?.exception == null) {
                true
            } else {
                mResult.failedBooks.add(FailedBook(str, scanResult.exception))
                false
            }
        } catch (e: RuntimeException) {
            mLibrary?.reportScanFailed(str)
            throw e
        }
    }

    class Result : Serializable {
        @JvmField var failedCount: Int = 0
        @JvmField var successfulCount: Int = 0
        @JvmField var removedIds: MutableList<Long> = ArrayList()
        @JvmField var failedBooks: MutableList<FailedBook> = ArrayList()

        override fun toString(): String {
            return "$successfulCount added, $failedCount failed"
        }
    }

    class FailedBook(
        @JvmField val filename: String,
        @JvmField val exception: BookLoadException?
    ) : Serializable

    companion object {
        private const val TAG = "LibraryUpdate"
        private var sCurrentUpdate: LibraryUpdate? = null
        private val sCurrentUpdateLock = Any()

        @JvmStatic
        fun run(context: Context, listener: Listener, forced: Boolean): LibraryUpdate {
            val libraryUpdate = LibraryUpdate(context, listener, forced)
            synchronized(sCurrentUpdateLock) {
                sCurrentUpdate = libraryUpdate
            }
            libraryUpdate.start()
            return libraryUpdate
        }

        @JvmStatic
        fun cancelCurrentUpdate() {
            synchronized(sCurrentUpdateLock) {
                sCurrentUpdate?.cancel()
            }
        }
    }
}
