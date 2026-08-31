package id.my.rgmtrv.lithium_alt.backup

import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.BaseAdapter
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import androidx.preference.PreferenceManager
import id.my.rgmtrv.lithium_alt.App
import id.my.rgmtrv.lithium_alt.BaseActivity
import id.my.rgmtrv.lithium_alt.R
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider
import id.my.rgmtrv.lithium_alt.model.ProManager
import id.my.rgmtrv.lithium_alt.util.AsyncHelper
import id.my.rgmtrv.lithium_alt.util.adapters.MultiAdapter
import id.my.rgmtrv.lithium_alt.util.adapters.SingleViewAdapter
import java.io.File
import java.io.FileFilter
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale

class BackupsActivity : BaseActivity(), AdapterView.OnItemClickListener {

    private var mAdapter: MultiAdapter? = null
    private var mBackupFolder: File? = null
    private var mBackupsAdapter: BackupsAdapter? = null
    private var mCreateItem: SingleViewAdapter? = null
    private var mListView: ListView? = null
    private var mRestoreItem: SingleViewAdapter? = null
    private val mAsync = AsyncHelper()
    private var mBackups: List<BackupDetail> = Collections.emptyList()

    private fun getErrorMsgFromResult(result: Int): Int {
        return when (result) {
            1 -> R.string.backups_restore_err_too_new
            2 -> R.string.backups_restore_err_invalid
            else -> R.string.backups_restore_err_generic
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_backups)
        setDisplayUpButton(true)
        val multiAdapter = MultiAdapter()
        mAdapter = multiAdapter
        multiAdapter.addAdapter(SingleViewAdapter(this, R.layout.drawer_content_spacing))
        
        val createItem = object : SingleViewAdapter(this, R.layout.backups_create_item) {
            override fun isEnabled(position: Int): Boolean = true
        }
        mCreateItem = createItem
        multiAdapter.addAdapter(createItem)

        if (USE_SAF) {
            val restoreItem = object : SingleViewAdapter(this, R.layout.backups_restore_item) {
                override fun isEnabled(position: Int): Boolean = true
            }
            mRestoreItem = restoreItem
            multiAdapter.addAdapter(restoreItem)
        }
        if (SHOW_BACKUP_LIST) {
            @Suppress("DEPRECATION")
            mBackupFolder = File(Environment.getExternalStorageDirectory(), "LithiumBackups")
            refreshBackups()
            val backupsAdapter = BackupsAdapter()
            mBackupsAdapter = backupsAdapter
            multiAdapter.addAdapter(SingleViewAdapter(this, R.layout.backups_local_backups_header))
            multiAdapter.addAdapter(backupsAdapter)
        }
        multiAdapter.addAdapter(SingleViewAdapter(this, R.layout.backups_notice))
        multiAdapter.notifyDataSetChanged()
        val listView = findViewById<ListView>(R.id.list)
        mListView = listView
        listView.adapter = mAdapter
        listView.onItemClickListener = this

        val intent = intent
        val data = intent?.data
        if (intent != null && savedInstanceState == null && data != null) {
            showRestoreFromUriDialog(data)
        }
    }

    private fun refreshBackups() {
        if (SHOW_BACKUP_LIST) {
            val folder = mBackupFolder ?: return
            mAsync.run(GetBackupsTask(folder.absolutePath)) { obj ->
                @Suppress("UNCHECKED_CAST")
                val list = obj as? List<BackupDetail>
                if (list != null) {
                    mBackups = list
                    mAdapter?.notifyDataSetChanged()
                }
            }
        }
    }

    override fun onItemClick(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
        val projection = mAdapter?.getProjection(position) ?: return
        if (projection.adapter == mCreateItem) {
            if (USE_SAF) {
                @Suppress("DEPRECATION")
                startActivityForResult(
                    Intent(Intent.ACTION_CREATE_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("application/octet-stream")
                        .putExtra(Intent.EXTRA_TITLE, genBackupName()),
                    REQUEST_CREATE_BACKUP
                )
                return
            } else {
                val folder = mBackupFolder ?: return
                mAsync.run(
                    BackupTask(this, DatabaseProvider.getDatabase(this), File(folder, genBackupName()).absolutePath)
                ) {
                    refreshBackups()
                    mAdapter?.notifyDataSetChanged()
                }
                return
            }
        }
        if (projection.adapter == mRestoreItem && USE_SAF) {
            @Suppress("DEPRECATION")
            startActivityForResult(
                Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("application/octet-stream"),
                REQUEST_RESTORE_BACKUP
            )
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == REQUEST_CREATE_BACKUP && resultCode == RESULT_OK && data != null) {
            val uri = data.data ?: return
            mAsync.run(BackupTask(this, DatabaseProvider.getDatabase(this), uri)) {}
            return
        }
        if (requestCode == REQUEST_RESTORE_BACKUP && resultCode == RESULT_OK && data != null) {
            val uri = data.data ?: return
            showRestoreFromUriDialog(uri)
            return
        }
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
    }

    fun onBackupClicked(backupDetail: BackupDetail) {
        showRestoreDialog(backupDetail)
    }

    fun onBackupLongClicked(backupDetail: BackupDetail) {
        showDeleteDialog(backupDetail)
    }

    fun onBackupShare(backupDetail: BackupDetail) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_STREAM, FileProvider.getUriForFile(this@BackupsActivity, App.FILE_PROVIDER, File(backupDetail.path)))
            type = "application/octet-stream"
        }
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(Intent.createChooser(intent, getString(R.string.backups_share_title)))
        }
    }

    private fun showRestoreDialog(backupDetail: BackupDetail) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.backups_restore_dialog_title, backupDetail.name))
            .setMessage(R.string.backups_restore_dialog_message)
            .setPositiveButton(R.string.backups_restore_dialog_ok) { _, _ -> doRestore(backupDetail) }
            .setNegativeButton(R.string.backups_restore_dialog_cancel, null)
            .show()
    }

    private fun showDeleteDialog(backupDetail: BackupDetail) {
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.backups_delete_dialog_message, backupDetail.name))
            .setPositiveButton(R.string.backups_delete_dialog_ok) { _, _ -> doDelete(backupDetail) }
            .setNegativeButton(R.string.backups_delete_dialog_cancel, null)
            .show()
    }

    private fun doRestore(backupDetail: BackupDetail) {
        mAsync.run(
            RestoreTask(DatabaseProvider.getDatabase(this), backupDetail.path, ProManager.isUnlocked(this))
        ) { obj ->
            handleRestoreResult((obj as? Int) ?: 3)
        }
    }

    private fun resetSettingsAfterRestore() {
        PreferenceManager.getDefaultSharedPreferences(this).edit()
            .putInt("filter", 0)
            .putLong("current_theme", 0L)
            .apply()
    }

    private fun doDelete(backupDetail: BackupDetail) {
        mAsync.run(DeleteTask(backupDetail.path)) { obj ->
            if (obj as? Boolean == true) {
                refreshBackups()
            }
        }
    }

    private fun genBackupName(): String {
        return SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date()) + ".libak"
    }

    private fun showRestoreFromUriDialog(uri: Uri) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.backups_restore_unknown_dialog_title))
            .setMessage(R.string.backups_restore_dialog_message)
            .setPositiveButton(R.string.backups_restore_dialog_ok) { _, _ -> doRestoreFromUri(uri) }
            .setNegativeButton(R.string.backups_restore_dialog_cancel, null)
            .show()
    }

    private fun doRestoreFromUri(uri: Uri) {
        mAsync.run(
            RestoreFromUriTask(DatabaseProvider.getDatabase(this), uri, applicationContext, ProManager.isUnlocked(this))
        ) { obj ->
            handleRestoreResult((obj as? Int) ?: 3)
        }
    }

    fun handleRestoreResult(result: Int) {
        if (result == 0) {
            resetSettingsAfterRestore()
            BackupEvents.notifyBackupRestored()
            Toast.makeText(this, R.string.backups_restore_done, Toast.LENGTH_SHORT).show()
        } else {
            if (isFinishing) {
                return
            }
            AlertDialog.Builder(this)
                .setMessage(getErrorMsgFromResult(result))
                .setPositiveButton(R.string.backups_restore_err_dialog_ok, null)
                .show()
        }
    }

    private class BackupTask : AsyncHelper.Task<Boolean> {
        private val mContext: Context
        private val mDatabase: SQLiteDatabase
        private val mPath: String?
        private val mUri: Uri?

        constructor(context: Context, database: SQLiteDatabase, path: String) {
            mContext = context.applicationContext
            mDatabase = database
            mPath = path
            mUri = null
        }

        constructor(context: Context, database: SQLiteDatabase, uri: Uri) {
            mContext = context.applicationContext
            mDatabase = database
            mPath = null
            mUri = uri
        }

        override fun run(): Boolean {
            val path = mPath
            if (path != null) {
                return try {
                    FileOutputStream(path).use { fos ->
                        Backups.createBackup(mDatabase, fos)
                    }
                } catch (e: IOException) {
                    e.printStackTrace()
                    false
                }
            }
            val uri = mUri ?: return false
            return try {
                mContext.contentResolver.openOutputStream(uri, "w")?.use { os ->
                    Backups.createBackup(mDatabase, os)
                } ?: false
            } catch (e: IOException) {
                e.printStackTrace()
                false
            }
        }
    }

    private class RestoreTask(
        private val mDatabase: SQLiteDatabase,
        private val mPath: String,
        private val mIsPro: Boolean
    ) : AsyncHelper.Task<Int>() {
        override fun run(): Int {
            return Backups.restoreBackup(mPath, mDatabase, mIsPro)
        }
    }

    private class RestoreFromUriTask(
        private val mDatabase: SQLiteDatabase,
        private val mUri: Uri,
        private val mContext: Context,
        private val mIsPro: Boolean
    ) : AsyncHelper.Task<Int>() {

        override fun run(): Int {
            val filePath = saveUriToFile(mUri) ?: run {
                Log.e(TAG, "saveUriToFile failed.")
                return 3
            }
            return try {
                Backups.restoreBackup(filePath, mDatabase, mIsPro)
            } catch (e: Exception) {
                Log.e(TAG, "Exception restoring backup", e)
                3
            } finally {
                File(filePath).delete()
            }
        }

        private fun saveUriToFile(uri: Uri): String? {
            return try {
                val tempFile = File.createTempFile("temp_backup_", null, mContext.cacheDir)
                mContext.contentResolver.openInputStream(uri)?.use { inStream ->
                    FileOutputStream(tempFile).use { outStream ->
                        val buffer = ByteArray(4096)
                        var len: Int
                        while (inStream.read(buffer).also { len = it } != -1) {
                            outStream.write(buffer, 0, len)
                        }
                        tempFile.absolutePath
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save uri to file", e)
                null
            }
        }
    }

    internal class GetBackupsTask(private val mFolderPath: String) : AsyncHelper.Task<List<BackupDetail>>() {

        override fun run(): List<BackupDetail> {
            val file = File(mFolderPath)
            if (!file.exists() && !file.mkdirs()) {
                Log.e(TAG, "Failed to make folder")
                return Collections.emptyList()
            }
            val list = ArrayList<BackupDetail>()
            collectBackupsFromFolder(file, list)
            val extState = Environment.getExternalStorageState()
            if (Environment.MEDIA_MOUNTED == extState || Environment.MEDIA_MOUNTED_READ_ONLY == extState) {
                @Suppress("DEPRECATION")
                collectBackupsFromFolder(Environment.getExternalStorageDirectory(), list)
                @Suppress("DEPRECATION")
                collectBackupsFromFolder(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), list)
            }
            list.sortWith { b1, b2 -> -b1.name.compareTo(b2.name, ignoreCase = true) }
            return list
        }

        private fun collectBackupsFromFolder(folder: File, list: MutableList<BackupDetail>) {
            if (!folder.isDirectory) {
                Log.e(TAG, "$mFolderPath is not a folder")
                return
            }
            val files = folder.listFiles(FILENAME_FILTER) ?: return
            for (f in files) {
                val detail = BackupDetail().apply {
                    path = f.absolutePath
                    name = f.name
                }
                list.add(detail)
            }
        }

        companion object {
            private val FILENAME_FILTER = FileFilter { file -> file.name.endsWith(".libak") }
        }
    }

    private class DeleteTask(private val mPath: String) : AsyncHelper.Task<Boolean>() {
        override fun run(): Boolean {
            return File(mPath).delete()
        }
    }

    class BackupDetail {
        var name: String = ""
        var path: String = ""
    }

    inner class BackupsAdapter : BaseAdapter() {
        override fun getItem(position: Int): Any? = null
        override fun getItemId(position: Int): Long = 0L
        override fun getCount(): Int = mBackups.size

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val view = convertView ?: LayoutInflater.from(this@BackupsActivity).inflate(R.layout.backups_list_item, parent, false)
            val nameContainer = view.findViewById<View>(R.id.name_container)
            val nameView = view.findViewById<TextView>(R.id.name)
            val backupDetail = mBackups[position]
            nameView.text = backupDetail.name
            nameContainer.setOnClickListener { onBackupClicked(backupDetail) }
            nameContainer.setOnLongClickListener {
                onBackupLongClicked(backupDetail)
                true
            }
            view.findViewById<View>(R.id.share).setOnClickListener { onBackupShare(backupDetail) }
            return view
        }
    }

    companion object {
        private const val REQUEST_CREATE_BACKUP = 1
        private const val REQUEST_RESTORE_BACKUP = 2
        private val SHOW_BACKUP_LIST = Build.VERSION.SDK_INT < 30
        private const val TAG = "BackupsActivity"
        private val USE_SAF = Build.VERSION.SDK_INT >= 30
    }
}
