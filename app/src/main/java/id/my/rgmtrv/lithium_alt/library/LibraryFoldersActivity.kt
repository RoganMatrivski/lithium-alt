package id.my.rgmtrv.lithium_alt.library

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import id.my.rgmtrv.lithium_alt.BaseActivity
import id.my.rgmtrv.lithium_alt.R
import id.my.rgmtrv.lithium_alt.storage.CloudStorageConfig
import id.my.rgmtrv.lithium_alt.storage.CloudStorageRepository
import id.my.rgmtrv.lithium_alt.storage.StorageSourceType
import id.my.rgmtrv.lithium_alt.storage.s3.S3StorageProvider
import id.my.rgmtrv.lithium_alt.util.AppExecutors

class LibraryFoldersActivity : BaseActivity() {

    private var mAdapter: LibraryFoldersAdapter? = null
    private var mBtnAddFirst: Button? = null
    private var mEmptyView: View? = null
    private var mFabAdd: FloatingActionButton? = null
    private var mRecyclerView: RecyclerView? = null

    private val mFolderPickerLauncher: ActivityResultLauncher<Intent> = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val treeUri = result.data?.data
            if (treeUri != null) {
                onFolderPicked(treeUri)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_library_folders)
        setTitle(R.string.pref_library_folder_title)
        setDisplayUpButton(true)

        val recyclerView = findViewById<RecyclerView>(R.id.recycler_view)
        mRecyclerView = recyclerView
        mEmptyView = findViewById(R.id.empty_view)
        mBtnAddFirst = findViewById(R.id.btn_add_first_folder)
        mFabAdd = findViewById(R.id.fab_add_folder)

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.addItemDecoration(DividerItemDecoration(this, DividerItemDecoration.VERTICAL))

        val adapter = LibraryFoldersAdapter { folder ->
            confirmDeleteFolder(folder)
        }
        mAdapter = adapter
        recyclerView.adapter = adapter

        val addClickListener = View.OnClickListener { showAddFolderTypeDialog() }
        mBtnAddFirst?.setOnClickListener(addClickListener)
        mFabAdd?.setOnClickListener(addClickListener)

        loadFolders()
    }

    private fun showAddFolderTypeDialog() {
        val options = arrayOf(
            "Local Folder (Device / SD Card)",
            "Amazon S3 / S3-Compatible Storage"
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.pref_library_folder_title)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> launchFolderPicker()
                    1 -> showAddS3StorageDialog()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showAddS3StorageDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_add_s3_storage, null)
        val inputName = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.input_name)
        val inputEndpoint = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.input_endpoint)
        val inputRegion = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.input_region)
        val inputBucket = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.input_bucket)
        val inputPrefix = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.input_prefix)
        val inputAccessKey = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.input_access_key)
        val inputSecretKey = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.input_secret_key)
        val checkPathStyle = view.findViewById<android.widget.CheckBox>(R.id.check_path_style)
        val btnTest = view.findViewById<Button>(R.id.btn_test_connection)
        val textStatus = view.findViewById<android.widget.TextView>(R.id.text_test_status)

        fun createTempConfig(): CloudStorageConfig {
            return CloudStorageConfig(
                name = inputName.text?.toString()?.trim().orEmpty().ifEmpty { "Amazon S3" },
                type = StorageSourceType.S3,
                endpoint = inputEndpoint.text?.toString()?.trim().orEmpty(),
                region = inputRegion.text?.toString()?.trim().orEmpty().ifEmpty { "us-east-1" },
                bucket = inputBucket.text?.toString()?.trim().orEmpty(),
                prefix = inputPrefix.text?.toString()?.trim().orEmpty(),
                accessKey = inputAccessKey.text?.toString()?.trim().orEmpty(),
                secretKey = inputSecretKey.text?.toString()?.trim().orEmpty(),
                pathStyle = checkPathStyle.isChecked
            )
        }

        btnTest.setOnClickListener {
            val config = createTempConfig()
            if (config.bucket.isEmpty()) {
                textStatus.text = "Please enter a bucket name."
                textStatus.setTextColor(0xFFFF4444.toInt())
                textStatus.visibility = View.VISIBLE
                return@setOnClickListener
            }
            textStatus.text = "Testing..."
            textStatus.setTextColor(0xFF757575.toInt())
            textStatus.visibility = View.VISIBLE

            AppExecutors.getInstance().diskIO().execute {
                val provider = S3StorageProvider(config)
                val testResult = kotlinx.coroutines.runBlocking { provider.testConnection() }
                AppExecutors.getInstance().mainThread().execute {
                    if (testResult.isSuccess) {
                        textStatus.text = "Connected successfully!"
                        textStatus.setTextColor(0xFF4CAF50.toInt())
                    } else {
                        val errorMsg = testResult.exceptionOrNull()?.message ?: "Connection failed"
                        textStatus.text = "Failed: $errorMsg"
                        textStatus.setTextColor(0xFFFF4444.toInt())
                    }
                }
            }
        }

        AlertDialog.Builder(this)
            .setTitle("Add S3 Cloud Storage")
            .setView(view)
            .setPositiveButton("Save & Scan") { _, _ ->
                val config = createTempConfig()
                if (config.bucket.isEmpty()) {
                    Toast.makeText(this, "Bucket name cannot be empty", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                AppExecutors.getInstance().diskIO().execute {
                    val savedConfig = CloudStorageRepository.saveConfig(this@LibraryFoldersActivity, config)
                    LibraryFolderRepository.addCloudFolder(this@LibraryFoldersActivity, savedConfig)
                    triggerLibraryUpdate()
                    loadFolders()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun loadFolders() {
        AppExecutors.getInstance().diskIO().execute {
            val folders = LibraryFolderRepository.getFolders(this@LibraryFoldersActivity)
            AppExecutors.getInstance().mainThread().execute {
                updateUi(folders)
            }
        }
    }

    private fun updateUi(folders: List<LibraryFolder>) {
        mAdapter?.setFolders(folders)
        if (folders.isEmpty()) {
            mRecyclerView?.visibility = View.GONE
            mEmptyView?.visibility = View.VISIBLE
        } else {
            mRecyclerView?.visibility = View.VISIBLE
            mEmptyView?.visibility = View.GONE
        }
    }

    private fun launchFolderPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
            )
        }
        try {
            mFolderPickerLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to open folder picker", Toast.LENGTH_SHORT).show()
        }
    }

    private fun onFolderPicked(treeUri: Uri) {
        AppExecutors.getInstance().diskIO().execute {
            LibraryFolderRepository.addFolder(this@LibraryFoldersActivity, treeUri)
            triggerLibraryUpdate()
            loadFolders()
        }
    }

    private fun confirmDeleteFolder(folder: LibraryFolder) {
        AlertDialog.Builder(this)
            .setTitle(R.string.pref_library_folder_title)
            .setMessage(getString(R.string.pref_library_folder_remove_confirm, folder.displayName))
            .setPositiveButton(R.string.action_books_delete) { _, _ -> deleteFolder(folder) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun deleteFolder(folder: LibraryFolder) {
        AppExecutors.getInstance().diskIO().execute {
            if (folder.isCloud && folder.uriOrPath.startsWith("s3://")) {
                try {
                    val afterScheme = folder.uriOrPath.removePrefix("s3://")
                    val slash = afterScheme.indexOf('/')
                    val idStr = if (slash >= 0) afterScheme.substring(0, slash) else afterScheme
                    val configId = idStr.toLongOrNull()
                    if (configId != null) {
                        CloudStorageRepository.deleteConfig(this@LibraryFoldersActivity, configId)
                    }
                } catch (e: Exception) {
                    // ignore
                }
            }
            LibraryFolderRepository.removeFolder(this@LibraryFoldersActivity, folder)
            triggerLibraryUpdate()
            loadFolders()
        }
    }

    private fun triggerLibraryUpdate() {
        LibraryUpdate.run(applicationContext, object : LibraryUpdate.Listener {
            override fun onLibraryUpdateAddedBook() {}
            override fun onLibraryUpdateDone(result: LibraryUpdate.Result) {}
            override fun onLibraryUpdateFoundBook() {}
        }, true)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
