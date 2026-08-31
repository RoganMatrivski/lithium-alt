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

        val addClickListener = View.OnClickListener { launchFolderPicker() }
        mBtnAddFirst?.setOnClickListener(addClickListener)
        mFabAdd?.setOnClickListener(addClickListener)

        loadFolders()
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
