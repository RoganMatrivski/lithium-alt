package id.my.rgmtrv.lithium_alt

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import id.my.rgmtrv.lithium_alt.db.BooksTable
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider
import id.my.rgmtrv.lithium_alt.library.LibraryManager
import id.my.rgmtrv.lithium_alt.sync.SyncManager
import id.my.rgmtrv.lithium_alt.sync.SyncRunner
import id.my.rgmtrv.lithium_alt.util.AsyncHelper
import id.my.rgmtrv.lithium_alt.util.DialogUtils
import id.my.rgmtrv.lithium_alt.util.Utils
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream

class IntentLaunchActivity : BaseActivity() {

    private val mAsync = AsyncHelper()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            finish()
            return
        }
        val intent = intent
        if (intent == null || Intent.ACTION_VIEW != intent.action) {
            finish()
            return
        }
        val data = intent.data
        if (data == null) {
            finish()
            return
        }
        val filePath = getFilePathFromUri(data)
        if (filePath != null && startWithFilePath(filePath)) {
            finish()
            return
        }
        try {
            contentResolver.openInputStream(data).use { inputStream ->
                if (inputStream == null) {
                    finish()
                    Toast.makeText(this, R.string.intent_launch_cant_open_book_invalid_stream, Toast.LENGTH_SHORT).show()
                    return
                }
                val md5 = Utils.md5Hex(BufferedInputStream(inputStream))
                if (startWithHash(md5)) {
                    finish()
                } else {
                    scanAndStart(filePath, data, md5)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error handling intent uri", e)
            finish()
            Toast.makeText(this, R.string.intent_launch_cant_open_book_invalid_stream, Toast.LENGTH_SHORT).show()
        }
    }

    private fun scanAndStart(filePath: String?, uri: Uri, hash: String) {
        val progressDialog = DialogUtils.showProgressDialog(this, R.string.intent_launch_scanning)
        mAsync.run(AddToLibraryTask(this, filePath, uri, hash)) { obj ->
            try {
                progressDialog.dismiss()
            } catch (unused: IllegalArgumentException) {
            }
            val scanResult = obj as? LibraryManager.ScanResult
            if (scanResult != null && scanResult.exception == null) {
                startWithId(scanResult.id, false)
            } else {
                Toast.makeText(this, R.string.intent_launch_cant_open_book_load_failed, Toast.LENGTH_SHORT).show()
            }
            finish()
        }
    }

    private fun startWithFilePath(path: String): Boolean {
        val cursor = DatabaseProvider.getDatabase(this).query(
            BooksTable.TABLE_NAME,
            arrayOf("_id"),
            "file_path=?",
            arrayOf(path),
            null,
            null,
            null
        )
        val started = if (cursor.moveToFirst()) startWithId(cursor.getLong(0), true) else false
        cursor.close()
        return started
    }

    private fun startWithHash(hash: String): Boolean {
        val cursor = DatabaseProvider.getDatabase(this).query(
            BooksTable.TABLE_NAME,
            arrayOf("_id"),
            "hash=?",
            arrayOf(hash),
            null,
            null,
            null
        )
        val started = if (cursor.moveToFirst()) startWithId(cursor.getLong(0), true) else false
        cursor.close()
        return started
    }

    private fun startWithId(id: Long, verifyHidden: Boolean): Boolean {
        if (verifyHidden) {
            val database = DatabaseProvider.getDatabase(this)
            val cursor = database.query(
                BooksTable.TABLE_NAME,
                arrayOf("hidden"),
                "_id=?",
                arrayOf(id.toString()),
                null,
                null,
                null
            )
            if (cursor.moveToFirst()) {
                if (cursor.getInt(0) == 1) {
                    cursor.close()
                    if (database.delete(BooksTable.TABLE_NAME, "_id=?", arrayOf(id.toString())) == 1) {
                        return false
                    }
                    Log.e(TAG, "Failed to delete book entry to re-add.")
                    return true
                }
            }
            cursor.close()
        }
        startActivity(
            Intent(this, ReaderActivity::class.java)
                .setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra("book_id", id)
                .putExtra(ReaderActivity.EXTRA_LAUNCH_SOURCE, ReaderActivity.LAUNCH_SOURCE_INTENT)
        )
        return true
    }

    private fun getFilePathFromUri(uri: Uri): String? {
        if (SettingsHtmlActivity.EXTRA_FILE == uri.scheme) {
            return uri.path
        }
        if ("media" != uri.authority) {
            return null
        }
        var path: String? = null
        try {
            val cursor = contentResolver.query(uri, arrayOf("_data"), null, null, null)
            if (cursor != null) {
                if (cursor.moveToFirst() && cursor.columnCount > 0) {
                    path = cursor.getString(0)
                }
                cursor.close()
            }
        } catch (unused: SecurityException) {
        }
        return path
    }

    private class AddToLibraryTask(
        context: Context,
        private val mFilePath: String?,
        private val mUri: Uri?,
        private val mHash: String
    ) : AsyncHelper.Task<LibraryManager.ScanResult?>() {

        private val mContext: Context = context.applicationContext

        override fun run(): LibraryManager.ScanResult? {
            val database = DatabaseProvider.getDatabase(mContext)
            val libraryManager = LibraryManager(mContext, database)
            val filePath = mFilePath
            if (filePath != null) {
                return libraryManager.scanBook(filePath, 0, mHash, System.currentTimeMillis())
            }
            val uri = mUri ?: return null
            val savedFilePath = saveUriToFile(uri)
            if (savedFilePath == null) {
                Log.e(TAG, "Copy failed.")
                return null
            }
            val scanResult = libraryManager.scanBook(savedFilePath, 1, mHash, System.currentTimeMillis())
            if (scanResult.exception == null && SyncManager.getInstance(mContext).isEnabled) {
                SyncRunner.softSync(mContext, database)
            }
            return scanResult
        }

        private fun saveUriToFile(uri: Uri): String? {
            return try {
                val tempFile = File.createTempFile("copied_", ".epub", mContext.filesDir)
                mContext.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = bytearray(4096)
                        var len: Int
                        while (input.read(buffer).also { len = it } != -1) {
                            output.write(buffer, 0, len)
                        }
                        tempFile.absolutePath
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save uri to file", e)
                null
            }
        }

        private fun bytearray(size: Int): ByteArray = ByteArray(size)
    }

    companion object {
        private const val TAG = "IntentLaunchActivity"
    }
}
