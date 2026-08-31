package id.my.rgmtrv.lithium_alt.export

import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.util.Log
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import id.my.rgmtrv.lithium_alt.App
import id.my.rgmtrv.lithium_alt.R
import id.my.rgmtrv.lithium_alt.db.AnnotationsTable
import id.my.rgmtrv.lithium_alt.db.BookmarksTable
import id.my.rgmtrv.lithium_alt.util.AppExecutors
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStreamWriter
import java.lang.ref.WeakReference

class ExportDataTask(
    context: Context,
    private val mFormatter: ExportDataFormatter,
    private val mBookId: Long,
    private val mBookTitle: String,
    private val mDb: SQLiteDatabase,
    private val mHighlights: Boolean,
    private val mBookmarks: Boolean
) {
    private val mContext: Context = context.applicationContext
    private val mContextToLaunch: WeakReference<Context> = WeakReference(context)

    fun execute() {
        AppExecutors.getInstance().diskIO().execute {
            val result = doInBackground()
            AppExecutors.getInstance().mainThread().execute {
                onPostExecute(result)
            }
        }
    }

    fun doInBackground(): Result {
        var cursor: Cursor? = null
        var bookmarksCursor: Cursor? = null
        try {
            if (mHighlights) {
                cursor = mDb.query(
                    AnnotationsTable.TABLE_NAME,
                    null,
                    "book_id=?",
                    arrayOf(mBookId.toString()),
                    null, null, null
                )
                val textIdx = cursor.getColumnIndexOrThrow(AnnotationsTable.COLUMN_TEXT)
                while (cursor.moveToNext()) {
                    if (cursor.getString(textIdx) == null) {
                        return Result(RES_ERR_ANNOTATIONS_NEED_UPGRADE)
                    }
                }
                cursor.moveToPosition(-1)
            }
            if (mBookmarks) {
                bookmarksCursor = mDb.query(
                    BookmarksTable.TABLE_NAME,
                    null,
                    "book_id=?",
                    arrayOf(mBookId.toString()),
                    null, null, null
                )
            }
            val exportDir = File(mContext.filesDir, "export")
            if (!exportDir.exists() && !exportDir.mkdirs()) {
                Log.e(TAG, "Failed to make export folder")
                return Result(RES_ERR_OTHER)
            }
            val exportFile = File(exportDir, "$mBookTitle.${mFormatter.fileExtension}")
            return try {
                FileOutputStream(exportFile.absolutePath).use { fos ->
                    OutputStreamWriter(fos).use { writer ->
                        mFormatter.format(mContext, mBookTitle, cursor, bookmarksCursor, writer)
                        Result(FileProvider.getUriForFile(mContext, App.FILE_PROVIDER, exportFile))
                    }
                }
            } catch (e: IOException) {
                Log.e(TAG, "Error formatting/writing export file", e)
                Result(RES_ERR_OTHER)
            }
        } finally {
            cursor?.close()
            bookmarksCursor?.close()
        }
    }

    fun onPostExecute(result: Result) {
        val context = mContextToLaunch.get() ?: return
        if (result.uri == null) {
            val msgRes = if (result.error == RES_ERR_ANNOTATIONS_NEED_UPGRADE) {
                R.string.export_failed_annotations_need_upgrade
            } else {
                R.string.export_failed_unknown
            }
            AlertDialog.Builder(context)
                .setMessage(msgRes)
                .setPositiveButton(R.string.export_failed_ok, null as DialogInterface.OnClickListener?)
                .show()
            return
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mFormatter.mimeType
            putExtra(Intent.EXTRA_STREAM, result.uri)
        }
        context.startActivity(intent)
    }

    class Result {
        @JvmField var error: Int = 0
        @JvmField var uri: Uri? = null

        constructor(uri: Uri?) {
            this.uri = uri
        }

        constructor(error: Int) {
            this.error = error
        }
    }

    companion object {
        const val RES_OK = 0
        const val RES_ERR_ANNOTATIONS_NEED_UPGRADE = 1
        const val RES_ERR_OTHER = 2
        private const val TAG = "ExportDataTask"
    }
}
