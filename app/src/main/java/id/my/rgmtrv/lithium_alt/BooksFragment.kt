package id.my.rgmtrv.lithium_alt

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.ContentValues
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.content.SharedPreferences
import android.database.Cursor
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import android.media.MediaScannerConnection
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.util.Log
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.view.ActionMode
import androidx.core.view.ViewCompat
import androidx.core.widget.TextViewCompat
import androidx.fragment.app.Fragment
import androidx.interpolator.view.animation.FastOutLinearInInterpolator
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import id.my.rgmtrv.lithium_alt.db.BookCategoryLinksTable
import id.my.rgmtrv.lithium_alt.db.BooksTable
import id.my.rgmtrv.lithium_alt.db.CategoriesTable
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider
import id.my.rgmtrv.lithium_alt.db.SyncBaseColumns
import id.my.rgmtrv.lithium_alt.export.ExportDataDialog
import id.my.rgmtrv.lithium_alt.storage.CloudBookCacheManager
import id.my.rgmtrv.lithium_alt.sync.SyncUtils
import id.my.rgmtrv.lithium_alt.util.ActionModeMultiCallback
import id.my.rgmtrv.lithium_alt.util.AppExecutors
import id.my.rgmtrv.lithium_alt.util.FragmentComparison
import id.my.rgmtrv.lithium_alt.util.SearchableFragment
import id.my.rgmtrv.lithium_alt.util.Utils
import id.my.rgmtrv.lithium_alt.widget.AutoFitRecyclerView
import java.io.File
import java.util.ArrayList

class BooksFragment : Fragment(), BooksAdapter.OnItemClickListener, View.OnClickListener, SearchableFragment, FragmentComparison {
    private var mAdapter: BooksAdapter? = null
    private var mBookshelfView: AutoFitRecyclerView? = null
    private var mCategoryId: Long = 0
    private var mCategoryName: String? = null
    private var mContext: Context? = null
    private var mDatabase: SQLiteDatabase? = null
    private var mEmptyCategory = false
    private var mEmptyGotoAllButton: Button? = null
    private var mEmptyRefreshButton: Button? = null
    private var mEmptyView: ViewGroup? = null
    private var mFilter = 0
    private var mFolder: String? = null
    private var mLayoutMode = 0
    private var mNewCategoryBannerTitle: TextView? = null
    private var mNewCategoryBannerView: View? = null
    private var mNewCategoryDoneButton: Button? = null
    private var mOnBookPickedListener: OnBookPickedListener? = null
    private var mPrefs: SharedPreferences? = null
    private var mSearchEmptyTextView: TextView? = null
    private var mSearchQuery: String? = null
    private var mTitle: String? = null

    companion object {
        private const val EXPORT_DIALOG_TAG = "export_dialog"
        const val EXTRA_CATEGORY_ID = "categoryId"
        const val EXTRA_FOLDER = "folder"
        const val FILTER_CATEGORY = 1
        const val FILTER_FOLDER = 2
        const val FILTER_NONE = 0
        private const val PRELOAD_COVER_COUNT = 4
        private const val STATE_SELECTED_ITEM_IDS = "selected_item_ids"
        private const val TAG = "BooksFragment"

        @JvmStatic
        fun newInstance(): BooksFragment {
            return BooksFragment()
        }

        @JvmStatic
        fun newCategoryInstance(categoryId: Long): BooksFragment {
            val booksFragment = BooksFragment()
            val bundle = Bundle()
            bundle.putLong(EXTRA_CATEGORY_ID, categoryId)
            booksFragment.arguments = bundle
            return booksFragment
        }

        @JvmStatic
        fun newFolderInstance(folder: String?): BooksFragment {
            val booksFragment = BooksFragment()
            val bundle = Bundle()
            bundle.putString(EXTRA_FOLDER, folder)
            booksFragment.arguments = bundle
            return booksFragment
        }
    }

    fun interface OnBookPickedListener {
        fun onBookPicked(bookId: Long)
    }

    override fun onCreate(bundle: Bundle?) {
        super.onCreate(bundle)
        val contextRequireContext = requireContext()
        this.mContext = contextRequireContext
        this.mDatabase = DatabaseProvider.getDatabase(contextRequireContext)
        val arguments = arguments
        if (arguments != null) {
            if (arguments.containsKey(EXTRA_CATEGORY_ID)) {
                loadCategory(arguments.getLong(EXTRA_CATEGORY_ID))
                return
            } else if (arguments.containsKey(EXTRA_FOLDER)) {
                loadFolder(arguments.getString(EXTRA_FOLDER))
                return
            }
        }
        loadNone()
    }

    override fun onCreateView(layoutInflater: LayoutInflater, viewGroup: ViewGroup?, bundle: Bundle?): View? {
        val viewInflate = layoutInflater.inflate(R.layout.fragment_books, viewGroup, false)
        this.mPrefs = PreferenceManager.getDefaultSharedPreferences(this.mContext!!)
        val viewGroup2 = viewInflate.findViewById<ViewGroup>(R.id.empty_container)
        this.mEmptyView = viewGroup2
        inflateEmptyView(layoutInflater, viewGroup2)
        this.mSearchEmptyTextView = viewInflate.findViewById(R.id.search_empty_text)
        val viewFindViewById = viewInflate.findViewById<View>(R.id.new_category_banner)
        this.mNewCategoryBannerView = viewFindViewById
        ViewCompat.setElevation(viewFindViewById, Utils.dpToPx(layoutInflater.context, 1).toFloat())
        this.mNewCategoryBannerTitle = viewInflate.findViewById(R.id.new_category_banner_title)
        val button = viewInflate.findViewById<Button>(R.id.new_category_banner_done)
        this.mNewCategoryDoneButton = button
        button.setOnClickListener {
            val adapter = this.mAdapter ?: return@setOnClickListener
            addToCategory(adapter.checkedItemIds, this.mCategoryId, false, null)
            refresh()
        }
        val autoFitRecyclerView = viewInflate.findViewById<AutoFitRecyclerView>(R.id.books)
        this.mBookshelfView = autoFitRecyclerView
        autoFitRecyclerView.setHasFixedSize(true)
        this.mBookshelfView!!.setSpanWidth(resources.getDimension(R.dimen.bookshelf_cover_width).toInt() + Utils.dpToPx(layoutInflater.context, 10))
        val booksAdapter = BooksAdapter((activity as AppCompatActivity?)!!, this, BooksMultiChoiceListener())
        this.mAdapter = booksAdapter
        this.mBookshelfView!!.adapter = booksAdapter
        if (bundle != null) {
            @Suppress("UNCHECKED_CAST")
            val arrayList = bundle.getSerializable(STATE_SELECTED_ITEM_IDS) as? ArrayList<Long>
            if (arrayList != null && arrayList.isNotEmpty()) {
                this.mAdapter!!.restoreSelectionState(arrayList)
            }
        }
        fetchLayoutModeFromPrefs()
        applyLayoutMode()
        runQuery(true)
        updateTitle()
        setHasOptionsMenu(true)
        activity?.invalidateOptionsMenu()
        return viewInflate
    }

    override fun onSaveInstanceState(bundle: Bundle) {
        super.onSaveInstanceState(bundle)
        val booksAdapter = this.mAdapter
        if (booksAdapter != null) {
            bundle.putSerializable(STATE_SELECTED_ITEM_IDS, ArrayList(booksAdapter.checkedItemIds))
        }
    }

    private fun inflateEmptyView(layoutInflater: LayoutInflater, viewGroup: ViewGroup) {
        val i = this.mFilter
        if (i == 0) {
            val button = layoutInflater.inflate(R.layout.empty_my_books, viewGroup).findViewById<Button>(R.id.empty_refresh)
            this.mEmptyRefreshButton = button
            button.setOnClickListener(this)
        } else if (i == 1) {
            val button2 = layoutInflater.inflate(R.layout.empty_category, viewGroup).findViewById<Button>(R.id.empty_goto_all)
            this.mEmptyGotoAllButton = button2
            button2.setOnClickListener(this)
        } else if (i == 2) {
            val button3 = layoutInflater.inflate(R.layout.empty_folder, viewGroup).findViewById<Button>(R.id.empty_goto_all)
            this.mEmptyGotoAllButton = button3
            button3.setOnClickListener(this)
        }
    }

    private fun fetchLayoutModeFromPrefs() {
        val string = this.mPrefs?.getString("booksLayout", "grid") ?: "grid"
        if (string == "grid") {
            this.mLayoutMode = 0
        } else if (string == "list") {
            this.mLayoutMode = 1
        }
    }

    private fun setLayoutMode(i: Int) {
        if (this.mLayoutMode != i) {
            this.mLayoutMode = i
            applyLayoutMode()
        }
    }

    private fun applyLayoutMode() {
        val bookshelf = this.mBookshelfView ?: return
        val adapter = this.mAdapter ?: return
        if (this.mLayoutMode == 0 && this.mSearchQuery == null) {
            bookshelf.layoutManager = GridLayoutManager(this.mContext, 1)
            adapter.setLayoutMode(0)
        } else {
            bookshelf.layoutManager = LinearLayoutManager(this.mContext, LinearLayoutManager.VERTICAL, false)
            adapter.setLayoutMode(1)
        }
    }

    fun runQuery(z: Boolean) {
        val prefs = this.mPrefs ?: return
        val db = this.mDatabase ?: return
        val adapter = this.mAdapter ?: return
        val sort = prefs.getString("bookSort", "last_read")
        var orderBy: String = when (sort) {
            "added_date" -> "added_date DESC, title ASC"
            "author" -> "creator ASC"
            "title" -> "title ASC"
            else -> "COALESCE(NULLIF(last_open_date, 0), group_added_date) DESC, added_date ASC"
        }
        var selection = "hidden=0"
        var selectionArgs = arrayOf<String>()

        if (this.mFilter == 1) {
            val strConcatenateWhere = DatabaseUtils.concatenateWhere("hidden=0", "_id IN (SELECT book_id FROM book_category_links WHERE category_id = ?)")
            val strArrAppendSelectionArgs = DatabaseUtils.appendSelectionArgs(selectionArgs, arrayOf(this.mCategoryId.toString()))
            val cursorQuery = db.query(BooksTable.TABLE_NAME, null, strConcatenateWhere, strArrAppendSelectionArgs, null, null, orderBy)
            val z4 = this.mEmptyCategory
            this.mEmptyCategory = !cursorQuery.moveToFirst()
            cursorQuery.close()
            if (z4 && !this.mEmptyCategory) {
                hideNewCategoryBanner()
                adapter.setFreeformMultiSelect(false)
            } else if (!z4 && this.mEmptyCategory) {
                this.mNewCategoryBannerView?.visibility = View.VISIBLE
                this.mNewCategoryBannerTitle?.setText(R.string.new_category_banner_title)
                this.mNewCategoryDoneButton?.isEnabled = false
                adapter.setFreeformMultiSelect(true)
            }
        }

        var zCheckEmpty = true
        val query = this.mSearchQuery
        if (query != null) {
            if (query.isEmpty()) {
                selection = DatabaseUtils.concatenateWhere(selection, " 0")
                zCheckEmpty = false
            } else {
                selection = DatabaseUtils.concatenateWhere(selection, "title LIKE ? OR creator LIKE ?")
                val searchParam = "%$query%"
                selectionArgs = DatabaseUtils.appendSelectionArgs(selectionArgs, arrayOf(searchParam, searchParam))
                orderBy = "title ASC"
            }
        } else if (this.mFilter == 1 && !this.mEmptyCategory) {
            selection = DatabaseUtils.concatenateWhere(selection, "_id IN (SELECT book_id FROM book_category_links WHERE category_id = ?)")
            selectionArgs = DatabaseUtils.appendSelectionArgs(selectionArgs, arrayOf(this.mCategoryId.toString()))
        } else if (this.mFilter == 2) {
            selection = DatabaseUtils.concatenateWhere(selection, "folder=?")
            selectionArgs = DatabaseUtils.appendSelectionArgs(selectionArgs, arrayOf(this.mFolder ?: ""))
        }

        val cursorQuery2 = db.query(BooksTable.TABLE_NAME, null, selection, selectionArgs, null, null, orderBy)
        adapter.swapCursor(cursorQuery2)
        adapter.setSearchQuery(this.mSearchQuery)
        if (!z) {
            adapter.notifyDataSetChanged()
        }
        val zEmpty = cursorQuery2.count == 0 && zCheckEmpty
        this.mBookshelfView?.visibility = if (zEmpty) View.INVISIBLE else View.VISIBLE
        this.mEmptyView?.visibility = if (this.mSearchQuery == null && zEmpty) View.VISIBLE else View.GONE
        this.mSearchEmptyTextView?.visibility = if (this.mSearchQuery != null && zEmpty) View.VISIBLE else View.GONE
    }

    private fun loadNone() {
        this.mTitle = getString(R.string.my_books)
    }

    fun loadCategory(j: Long) {
        val db = this.mDatabase ?: return
        val cursorQuery = db.query(CategoriesTable.TABLE_NAME, arrayOf("name"), "_id=?", arrayOf(j.toString()), null, null, null)
        if (!cursorQuery.moveToFirst()) {
            Log.d(TAG, "Category $j doesn't exist.")
            cursorQuery.close()
            (activity as? MainActivity)?.onFragmentInvalid()
            return
        }
        this.mFilter = 1
        this.mCategoryId = j
        val string = cursorQuery.getString(0)
        this.mCategoryName = string
        this.mTitle = string
        cursorQuery.close()
    }

    private fun loadFolder(str: String?) {
        this.mFilter = 2
        this.mFolder = str
        if (str != null) {
            this.mTitle = str.substring(str.lastIndexOf("/") + 1)
        }
    }

    fun updateTitle() {
        if (this.mOnBookPickedListener == null) {
            activity?.title = this.mTitle
        } else {
            activity?.setTitle(R.string.shortcut_select_book_title)
        }
    }

    private fun hideNewCategoryBanner() {
        val banner = this.mNewCategoryBannerView ?: return
        banner.measure(0, 0)
        val valueAnimatorOfInt = ValueAnimator.ofInt(banner.measuredHeight, 0)
        valueAnimatorOfInt.addUpdateListener { valueAnimator ->
            val layoutParams = banner.layoutParams
            layoutParams.height = (valueAnimator.animatedValue as Int)
            banner.layoutParams = layoutParams
        }
        valueAnimatorOfInt.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animator: Animator) {
                val layoutParams = banner.layoutParams
                layoutParams.height = ViewGroup.LayoutParams.WRAP_CONTENT
                banner.layoutParams = layoutParams
                banner.visibility = View.GONE
                banner.translationX = 0.0f
            }
        })
        valueAnimatorOfInt.duration = 180L
        valueAnimatorOfInt.interpolator = FastOutLinearInInterpolator()
        valueAnimatorOfInt.start()
    }

    fun getFilter(): Int {
        val arguments = arguments ?: return 0
        if (arguments.containsKey(EXTRA_CATEGORY_ID)) {
            return 1
        }
        return if (arguments.containsKey(EXTRA_FOLDER)) 2 else 0
    }

    override fun onDestroyView() {
        super.onDestroyView()
        this.mAdapter?.swapCursor(null)
        this.mBookshelfView?.adapter = null
    }

    override fun onCreateOptionsMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.books, menu)
        super.onCreateOptionsMenu(menu, menuInflater)
    }

    override fun onPrepareOptionsMenu(menu: Menu) {
        val string = this.mPrefs?.getString("bookSort", "last_read") ?: "last_read"
        if (BooksTable.COLUMN_TITLE == string) {
            menu.findItem(R.id.sort_title)?.isChecked = true
        }
        if ("author" == string) {
            menu.findItem(R.id.sort_author)?.isChecked = true
        }
        if ("added_date" == string) {
            menu.findItem(R.id.sort_added_date)?.isChecked = true
        }
        if ("last_read" == string) {
            menu.findItem(R.id.sort_last_read)?.isChecked = true
        }
        val string2 = this.mPrefs?.getString("booksLayout", "grid") ?: "grid"
        if ("grid" == string2) {
            menu.findItem(R.id.layout_grid)?.isChecked = true
        }
        if ("list" == string2) {
            menu.findItem(R.id.layout_list)?.isChecked = true
        }
        menu.setGroupVisible(R.id.group_category_actions, this.mFilter == 1)
        menu.findItem(R.id.select_all)?.isVisible = (this.mAdapter?.itemCount ?: 0) > 0
    }

    override fun onOptionsItemSelected(menuItem: MenuItem): Boolean {
        val itemId = menuItem.getItemId()
        if (itemId == R.id.delete_category) {
            showDeleteCategoryDialog()
        } else if (itemId == R.id.layout_grid) {
            this.mPrefs?.edit()?.putString("booksLayout", "grid")?.apply()
            menuItem.isChecked = true
            setLayoutMode(0)
        } else if (itemId == R.id.layout_list) {
            this.mPrefs?.edit()?.putString("booksLayout", "list")?.apply()
            menuItem.isChecked = true
            setLayoutMode(1)
        } else if (itemId == R.id.rename_category) {
            showRenameCategoryDialog()
        } else if (itemId == R.id.select_all) {
            this.mAdapter?.selectAll()
        } else if (itemId == R.id.sort_added_date) {
            this.mPrefs?.edit()?.putString("bookSort", "added_date")?.apply()
            menuItem.isChecked = true
            runQuery(false)
        } else if (itemId == R.id.sort_author) {
            this.mPrefs?.edit()?.putString("bookSort", "author")?.apply()
            menuItem.isChecked = true
            runQuery(false)
        } else if (itemId == R.id.sort_last_read) {
            this.mPrefs?.edit()?.putString("bookSort", "last_read")?.apply()
            menuItem.isChecked = true
            runQuery(false)
        } else if (itemId == R.id.sort_title) {
            this.mPrefs?.edit()?.putString("bookSort", BooksTable.COLUMN_TITLE)?.apply()
            menuItem.isChecked = true
            runQuery(false)
        }
        return super.onOptionsItemSelected(menuItem)
    }

    override fun onItemClick(view: View, id: Long) {
        if (this.mEmptyCategory) {
            return
        }
        val onBookPickedListener = this.mOnBookPickedListener
        if (onBookPickedListener != null) {
            onBookPickedListener.onBookPicked(id)
            return
        }
        if (this.mSearchQuery != null) {
            (activity as? MainActivity)?.onFragmentSubmitSearch()
        }
        val context = this.mContext ?: return

        AppExecutors.getInstance().diskIO().execute {
            val db = DatabaseProvider.getDatabase(context)
            var filePath: String? = null
            var hash: String? = null
            var title: String = ""
            val cursor = db.query(
                BooksTable.TABLE_NAME,
                arrayOf("file_path", BooksTable.COLUMN_HASH, BooksTable.COLUMN_TITLE),
                "_id=?",
                arrayOf(id.toString()),
                null, null, null
            )
            cursor.use {
                if (it.moveToFirst()) {
                    filePath = it.getString(0)
                    hash = it.getString(1)
                    title = it.getString(2) ?: ""
                }
            }

            val isCloud = filePath?.startsWith("s3://") == true || filePath?.startsWith("webdav://") == true
            if (isCloud && hash != null && !CloudBookCacheManager.isCached(context, hash!!)) {
                AppExecutors.getInstance().mainThread().execute {
                    showDownloadDialogAndOpen(id, title, filePath!!, hash!!)
                }
            } else {
                AppExecutors.getInstance().mainThread().execute {
                    context.startActivity(Intent(context, ReaderActivity::class.java).putExtra("book_id", id))
                }
            }
        }
    }

    private fun showDownloadDialogAndOpen(bookId: Long, title: String, filePath: String, hash: String) {
        val context = this.mContext ?: return
        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_cloud_book_download, null)
        val textTitle = dialogView.findViewById<TextView>(R.id.text_download_title)
        val progressBar = dialogView.findViewById<ProgressBar>(R.id.progress_download)
        val textStatus = dialogView.findViewById<TextView>(R.id.text_download_status)

        textTitle.text = if (title.isNotEmpty()) "Downloading \"$title\"..." else "Downloading book..."

        val dialog = AlertDialog.Builder(context)
            .setView(dialogView)
            .setCancelable(false)
            .setNegativeButton(android.R.string.cancel, null)
            .create()

        dialog.show()

        val job = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            try {
                CloudBookCacheManager.ensureCached(
                    context, filePath, hash
                ) { bytesRead: Long, totalBytes: Long ->
                    if (totalBytes > 0L) {
                        val progress = ((bytesRead * 100L) / totalBytes).toInt()
                        AppExecutors.getInstance().mainThread().execute {
                            progressBar.isIndeterminate = false
                            progressBar.progress = progress
                            textStatus.text = "${bytesRead / 1024} KB / ${totalBytes / 1024} KB ($progress%)"
                        }
                    }
                }
                AppExecutors.getInstance().mainThread().execute {
                    dialog.dismiss()
                    context.startActivity(Intent(context, ReaderActivity::class.java).putExtra("book_id", bookId))
                }
            } catch (e: Exception) {
                AppExecutors.getInstance().mainThread().execute {
                    dialog.dismiss()
                    Toast.makeText(context, "Failed to download book: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }

        dialog.getButton(DialogInterface.BUTTON_NEGATIVE).setOnClickListener {
            job.cancel()
            dialog.dismiss()
        }
    }

    fun showDeleteBooksDialog(list: List<Long>) {
        if (isAdded) {
            val context = this.mContext ?: return
            val viewInflate = LayoutInflater.from(context).inflate(R.layout.dialog_delete_book, null as ViewGroup?)
            val checkBox = viewInflate.findViewById<CheckBox>(R.id.delete_file)
            val onClickListener = DialogInterface.OnClickListener { _, which ->
                if (which == DialogInterface.BUTTON_POSITIVE) {
                    deleteBooks(list, checkBox.isChecked)
                }
            }
            val builder = AlertDialog.Builder(context)
                .setNegativeButton(R.string.book_delete_dialog_cancel, onClickListener)
                .setPositiveButton(R.string.book_delete_dialog_ok, onClickListener)
                .setView(viewInflate)

            if (list.size == 1) {
                AppExecutors.getInstance().diskIO().execute {
                    val cursorQuery = this.mDatabase?.query(BooksTable.TABLE_NAME, arrayOf(BooksTable.COLUMN_TITLE), "_id=?", arrayOf(list[0].toString()), null, null, null, null)
                    var string: String? = null
                    if (cursorQuery != null) {
                        string = if (cursorQuery.moveToFirst()) cursorQuery.getString(0) else null
                        cursorQuery.close()
                    }
                    val title = string
                    AppExecutors.getInstance().mainThread().execute {
                        if (isAdded) {
                            builder.setTitle(getString(R.string.book_delete_dialog_title_one, title))
                            builder.show()
                        }
                    }
                }
            } else {
                builder.setTitle(resources.getQuantityString(R.plurals.book_delete_dialog_title_multi, list.size, list.size))
                builder.show()
            }
        }
    }

    private fun deleteBooks(list: List<Long>, deleteFileOnDisk: Boolean) {
        val db = this.mDatabase ?: return
        val context = this.mContext ?: return
        var shouldDeleteFile = deleteFileOnDisk
        for (bookId in list) {
            val cursorQuery = db.query(BooksTable.TABLE_NAME, arrayOf("file_path", BooksTable.COLUMN_COVER), "_id=?", arrayOf(bookId.toString()), null, null, null, null)
            if (cursorQuery.moveToFirst()) {
                val filePath = cursorQuery.getString(0)
                val coverPath = cursorQuery.getString(1)
                if (coverPath != null) {
                    val file = File(coverPath)
                    if (file.exists() && !file.delete()) {
                        Log.e(TAG, "Failed to delete cover: $coverPath")
                    }
                }
                val bookFile = File(filePath)
                if (shouldDeleteFile && bookFile.exists()) {
                    if (bookFile.delete()) {
                        MediaScannerConnection.scanFile(context, arrayOf(filePath), null, null)
                    } else {
                        shouldDeleteFile = false
                    }
                }
                if (shouldDeleteFile) {
                    db.delete(BooksTable.TABLE_NAME, "_id=?", arrayOf(bookId.toString()))
                } else {
                    val contentValues = ContentValues().apply {
                        put("hidden", true)
                    }
                    db.update(BooksTable.TABLE_NAME, contentValues, "_id=?", arrayOf(bookId.toString()))
                }
            }
            cursorQuery.close()
        }
        runQuery(false)
        val mainActivity = activity as? MainActivity
        if (mainActivity != null) {
            mainActivity.refreshDrawer()
            App.disableShortcutsForBooks(mainActivity, list)
            App.refreshAppShortcuts(mainActivity)
        }
        val bookshelf = this.mBookshelfView
        if (bookshelf != null) {
            Snackbar.make(bookshelf, resources.getQuantityString(R.plurals.book_deleted, list.size, list.size), Snackbar.LENGTH_SHORT).show()
        }
    }

    fun showAddToCategoryDialog(list: List<Long>, actionMode: ActionMode?) {
        AppExecutors.getInstance().diskIO().execute {
            val cursor = this.mDatabase?.query(CategoriesTable.TABLE_NAME, arrayOf("_id", "name"), null, null, null, null, null)
            AppExecutors.getInstance().mainThread().execute {
                if (isAdded && cursor != null) {
                    val context = requireContext()
                    val alertDialog = AlertDialog.Builder(context)
                        .setTitle(R.string.book_add_to_category_dialog_title)
                        .setSingleChoiceItems(CategoryListAdapter(context, cursor), -1, null as DialogInterface.OnClickListener?)
                        .setNegativeButton(R.string.book_add_to_category_dialog_cancel, null as DialogInterface.OnClickListener?)
                        .create()

                    val listView = alertDialog.listView
                    listView.setOnItemClickListener { _, _, _, categoryId ->
                        alertDialog.dismiss()
                        addToCategory(list, categoryId, true, actionMode)
                    }
                    alertDialog.show()
                } else {
                    cursor?.close()
                }
            }
        }
    }

    fun addToCategory(list: List<Long>, categoryId: Long, showSnackbar: Boolean, actionMode: ActionMode?) {
        if (!isAdded) return
        val db = this.mDatabase ?: return
        if (categoryId == -2L) {
            (activity as? MainActivity)?.getDrawerFragment()?.showNewCategoryDialog { j2: Long ->
                addToCategory(list, j2, showSnackbar, actionMode)
            }
            return
        }
        actionMode?.finish()
        val cursorQuery = db.query(CategoriesTable.TABLE_NAME, arrayOf("_id", "name"), "_id=?", arrayOf(categoryId.toString()), null, null, null)
        if (!cursorQuery.moveToFirst()) {
            cursorQuery.close()
            return
        }
        val categoryName = cursorQuery.getString(1)
        cursorQuery.close()

        for (bookId in list) {
            val contentValues = ContentValues().apply {
                put("book_id", bookId)
                put(BookCategoryLinksTable.COLUMN_CATEGORY_ID, categoryId)
                put(SyncBaseColumns._SYNC_ID, SyncUtils.newSyncId())
            }
            db.insert(BookCategoryLinksTable.TABLE_NAME, null, contentValues)
        }
        SyncUtils.notifyDataTouched(requireContext())
        if (showSnackbar) {
            val bookshelf = this.mBookshelfView
            if (bookshelf != null) {
                Snackbar.make(bookshelf, resources.getQuantityString(R.plurals.book_add_to_category_done, list.size, list.size, categoryName), Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    fun showRemoveFromCategoryDialog(list: List<Long>) {
        if (isAdded) {
            val categoryId = this.mCategoryId
            val context = this.mContext ?: return
            AlertDialog.Builder(context)
                .setMessage(resources.getQuantityString(R.plurals.book_remove_from_category_dialog_message, list.size, list.size, this.mCategoryName))
                .setNegativeButton(R.string.book_remove_from_category_dialog_cancel, null as DialogInterface.OnClickListener?)
                .setPositiveButton(R.string.book_remove_from_category_dialog_ok) { _, _ ->
                    removeFromCategory(list, categoryId)
                }
                .show()
        }
    }

    private fun removeFromCategory(list: List<Long>, categoryId: Long) {
        val db = this.mDatabase ?: return
        for (bookId in list) {
            SyncUtils.deleteAndMark(db, BookCategoryLinksTable.TABLE_NAME, "book_id=? AND category_id=?", arrayOf(bookId.toString(), categoryId.toString()))
        }
        runQuery(false)
        SyncUtils.notifyDataTouched(requireContext())
    }

    private fun showRenameCategoryDialog() {
        val context = this.mContext ?: return
        val viewInflate = LayoutInflater.from(context).inflate(R.layout.dialog_category_name, null as ViewGroup?)
        val editText = viewInflate.findViewById<EditText>(R.id.name)
        val categoryId = this.mCategoryId
        editText.setText(this.mCategoryName)
        editText.selectAll()
        val alertDialog = AlertDialog.Builder(context)
            .setTitle(R.string.rename_category_dialog_title)
            .setNegativeButton(R.string.rename_category_dialog_cancel, null as DialogInterface.OnClickListener?)
            .setPositiveButton(R.string.rename_category_dialog_ok) { _, _ ->
                val strTrim = editText.text.toString().trim()
                if (!TextUtils.isEmpty(strTrim)) {
                    renameCategory(categoryId, strTrim)
                }
            }
            .setView(viewInflate)
            .create()

        alertDialog.window?.setSoftInputMode(4)
        editText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                alertDialog.getButton(DialogInterface.BUTTON_POSITIVE)?.isEnabled = !editText.text.toString().trim().isEmpty()
            }
        })
        editText.setOnEditorActionListener { _, _, _ ->
            alertDialog.getButton(DialogInterface.BUTTON_POSITIVE)?.callOnClick()
            true
        }
        alertDialog.show()
    }

    private fun renameCategory(categoryId: Long, newName: String) {
        AppExecutors.getInstance().diskIO().execute {
            val contentValues = ContentValues().apply {
                put("name", newName)
                put("modified_date", System.currentTimeMillis())
            }
            this.mDatabase?.update(CategoriesTable.TABLE_NAME, contentValues, "_id=?", arrayOf(categoryId.toString()))
            AppExecutors.getInstance().mainThread().execute {
                if (isAdded) {
                    loadCategory(categoryId)
                    updateTitle()
                    val mainActivity = activity as? MainActivity
                    mainActivity?.refreshDrawer()
                    SyncUtils.notifyDataTouched(requireContext())
                }
            }
        }
    }

    private fun showDeleteCategoryDialog() {
        val categoryId = this.mCategoryId
        val context = this.mContext ?: return
        AlertDialog.Builder(context)
            .setMessage(getString(R.string.delete_category_dialog_message, this.mCategoryName))
            .setNegativeButton(R.string.delete_category_dialog_cancel, null as DialogInterface.OnClickListener?)
            .setPositiveButton(R.string.delete_category_dialog_ok) { _, _ ->
                deleteCategory(categoryId)
            }
            .show()
    }

    private fun deleteCategory(categoryId: Long) {
        AppExecutors.getInstance().diskIO().execute {
            val db = this.mDatabase
            if (db != null) {
                SyncUtils.deleteAndMark(db, CategoriesTable.TABLE_NAME, "_id=?", arrayOf(categoryId.toString()))
            }
            AppExecutors.getInstance().mainThread().execute {
                if (isAdded) {
                    val mainActivity = activity as? MainActivity
                    if (mainActivity != null) {
                        mainActivity.onFragmentInvalid()
                        mainActivity.onFragmentInvalidatedDrawer()
                    }
                    SyncUtils.notifyDataTouched(requireContext())
                }
            }
        }
    }

    fun showExportDialog(bookId: Long) {
        ExportDataDialog.newInstance(bookId).show(childFragmentManager, EXPORT_DIALOG_TAG)
    }

    override fun onClick(view: View) {
        if (view == this.mEmptyGotoAllButton) {
            (activity as? MainActivity)?.onFragmentRedirect(newInstance())
        } else if (view == this.mEmptyRefreshButton) {
            (activity as? MainActivity)?.onFragmentForceRefresh()
        }
    }

    fun refresh() {
        if (view == null) {
            return
        }
        runQuery(false)
    }

    override fun onSearchQueryChanged(str: String?) {
        val str2 = this.mSearchQuery
        val z = str2 == null && str != null
        val z2 = str2 != null && str == null
        this.mSearchQuery = str
        if (z || z2) {
            applyLayoutMode()
        }
        runQuery(false)
    }

    override fun equalsFragment(fragment: Fragment?): Boolean {
        if (fragment !is BooksFragment) {
            return false
        }
        val arguments = fragment.arguments
        val arguments2 = this.arguments
        if (arguments2 == null || arguments == null) {
            return arguments2 === arguments
        }
        return fragment.getFilter() == getFilter() &&
                arguments.getLong(EXTRA_CATEGORY_ID) == arguments2.getLong(EXTRA_CATEGORY_ID) &&
                TextUtils.equals(arguments.getString(EXTRA_FOLDER), arguments2.getString(EXTRA_FOLDER))
    }

    fun enablePickMode(onBookPickedListener: OnBookPickedListener?) {
        this.mOnBookPickedListener = onBookPickedListener
    }

    fun selectAll() {
        this.mAdapter?.selectAll()
    }

    private inner class BooksMultiChoiceListener : ActionModeMultiCallback {
        override fun onCheckedItemsChanged(actionMode: ActionMode) {
            val size = this@BooksFragment.mAdapter?.checkedItemIds?.size ?: 0
            if (size == 0) {
                return
            }
            actionMode.title = size.toString()
        }

        override fun onCreateActionMode(actionMode: ActionMode, menu: Menu): Boolean {
            this@BooksFragment.activity?.menuInflater?.inflate(R.menu.main_book_selection, menu)
            return true
        }

        override fun onPrepareActionMode(actionMode: ActionMode, menu: Menu): Boolean {
            menu.findItem(R.id.remove_from_category)?.isVisible = this@BooksFragment.mFilter == 1
            menu.findItem(R.id.export)?.isVisible = (this@BooksFragment.mAdapter?.checkedItemIds?.size ?: 0) == 1
            return true
        }

        override fun onActionItemClicked(actionMode: ActionMode, menuItem: MenuItem): Boolean {
            val checkedItemIds = this@BooksFragment.mAdapter?.checkedItemIds ?: return true
            if (checkedItemIds.isEmpty()) {
                return true
            }
            val itemId = menuItem.getItemId()
            if (itemId == R.id.add_to_category) {
                this@BooksFragment.showAddToCategoryDialog(checkedItemIds, actionMode)
                return true
            } else if (itemId == R.id.delete) {
                this@BooksFragment.showDeleteBooksDialog(checkedItemIds)
                return true
            } else if (itemId == R.id.export) {
                this@BooksFragment.showExportDialog(checkedItemIds.first())
                return true
            } else if (itemId == R.id.remove_from_category) {
                this@BooksFragment.showRemoveFromCategoryDialog(checkedItemIds)
                return true
            } else if (itemId == R.id.select_all) {
                this@BooksFragment.mAdapter?.selectAll()
                return true
            } else {
                return false
            }
        }

        override fun onDestroyActionMode(actionMode: ActionMode) {
            this@BooksFragment.mAdapter?.endMultiSelect()
        }
    }

    private class CategoryListAdapter(private val mContext: Context, cursor: Cursor) : BaseAdapter() {
        private val mCategories = ArrayList<Category>()

        init {
            while (cursor.moveToNext()) {
                val category = Category()
                category.id = cursor.getLong(0)
                category.name = cursor.getString(1)
                this.mCategories.add(category)
            }
            cursor.close()
        }

        override fun getItem(position: Int): Any? = null

        override fun getCount(): Int = this.mCategories.size + 1

        override fun getItemId(position: Int): Long {
            if (position < this.mCategories.size) {
                return this.mCategories[position].id
            }
            return -2L
        }

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: LayoutInflater.from(this.mContext).inflate(R.layout.dialog_add_to_category_item, parent, false)
            val textView = view as TextView
            if (position == this.mCategories.size) {
                TextViewCompat.setCompoundDrawablesRelativeWithIntrinsicBounds(textView, R.drawable.ic_add_black, 0, 0, 0)
                textView.setText(R.string.book_add_to_category_dialog_new_category)
            } else {
                TextViewCompat.setCompoundDrawablesRelativeWithIntrinsicBounds(textView, R.drawable.ic_label, 0, 0, 0)
                textView.text = this.mCategories[position].name
            }
            return view
        }

        private class Category {
            var id: Long = 0
            var name: String? = null
        }
    }
}
