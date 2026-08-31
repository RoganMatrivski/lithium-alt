package id.my.rgmtrv.lithium_alt.sync

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.common.util.IOUtils
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import id.my.rgmtrv.lithium_alt.db.SyncBaseColumns
import id.my.rgmtrv.lithium_alt.db.SyncDeletionsTable
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.util.Collections
import java.util.UUID

object SyncUtils {
    private const val DRIVE_USER_AGENT = "Lithium"
    private val SYNC_ID_PROJECTION = arrayOf(SyncBaseColumns._SYNC_ID)
    private const val TAG = "SyncUtils"

    @JvmStatic
    fun newSyncId(): String {
        return UUID.randomUUID().toString()
    }

    @JvmStatic
    fun markDeletion(sQLiteDatabase: SQLiteDatabase, str: String?, str2: String?) {
        if (str2 == null) {
            return
        }
        val contentValues = ContentValues().apply {
            put(SyncDeletionsTable.COLUMN_TABLE, str)
            put(SyncDeletionsTable.COLUMN_SYNC_ID, str2)
            put("timestamp", System.currentTimeMillis())
        }
        sQLiteDatabase.insert(SyncDeletionsTable.TABLE_NAME, null, contentValues)
    }

    @JvmStatic
    fun deleteAndMark(sQLiteDatabase: SQLiteDatabase, str: String, str2: String?, strArr: Array<String>?): Int {
        sQLiteDatabase.beginTransaction()
        return try {
            sQLiteDatabase.query(str, SYNC_ID_PROJECTION, str2, strArr, null, null, null).use { cursor ->
                while (cursor.moveToNext()) {
                    markDeletion(sQLiteDatabase, str, cursor.getString(0))
                }
            }
            val iDelete = sQLiteDatabase.delete(str, str2, strArr)
            sQLiteDatabase.setTransactionSuccessful()
            iDelete
        } finally {
            sQLiteDatabase.endTransaction()
        }
    }

    @JvmStatic
    fun notifyDataTouched(context: Context) {
        SyncManager.getInstance(context).notifyDataTouched()
    }

    @JvmStatic
    internal fun buildDriveService(context: Context, googleSignInAccount: GoogleSignInAccount): Drive {
        val googleAccountCredential = GoogleAccountCredential.usingOAuth2(
            context,
            Collections.singleton("https://www.googleapis.com/auth/drive.appdata")
        )
        googleAccountCredential.selectedAccount = googleSignInAccount.account
        return Drive.Builder(NetHttpTransport(), GsonFactory(), googleAccountCredential)
            .setApplicationName(DRIVE_USER_AGENT)
            .build()
    }

    @JvmStatic
    internal fun download(drive: Drive, str: String, str2: String): Boolean {
        return try {
            val get = drive.files().get(str)
            try {
                val fileOutputStream = FileOutputStream(str2)
                try {
                    get.executeMediaAndDownloadTo(fileOutputStream)
                    IOUtils.closeQuietly(fileOutputStream)
                    true
                } catch (e: IOException) {
                    IOUtils.closeQuietly(fileOutputStream)
                    e.printStackTrace()
                    false
                }
            } catch (e2: FileNotFoundException) {
                e2.printStackTrace()
                false
            }
        } catch (e3: IOException) {
            e3.printStackTrace()
            false
        }
    }
}
