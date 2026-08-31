package id.my.rgmtrv.lithium_alt

import android.content.ContentValues
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.cursoradapter.widget.CursorAdapter
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
import id.my.rgmtrv.lithium_alt.db.CategoriesTable
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider
import id.my.rgmtrv.lithium_alt.db.SyncBaseColumns
import id.my.rgmtrv.lithium_alt.model.ProManager
import id.my.rgmtrv.lithium_alt.sync.SyncUtils
import id.my.rgmtrv.lithium_alt.util.AppExecutors
import id.my.rgmtrv.lithium_alt.util.DrawerAdapterHelper
import id.my.rgmtrv.lithium_alt.util.adapters.DrawerFooterAdapter
import id.my.rgmtrv.lithium_alt.util.adapters.MultiAdapter
import id.my.rgmtrv.lithium_alt.util.adapters.SingleActionAdapter
import id.my.rgmtrv.lithium_alt.util.adapters.SingleViewAdapter

class MainDrawerFragment : Fragment(), AdapterView.OnItemClickListener {
    private var mAdapter: MultiAdapter? = null
    private var mCategoriesAdapter: CategoriesAdapter? = null
    private var mDatabase: SQLiteDatabase? = null
    private var mFolderSection: MultiAdapter? = null
    private var mFoldersAdapter: FoldersAdapter? = null
    private var mFragment: Fragment? = null
    private var mInset = 0
    private var mListView: ListView? = null
    private var mListener: Listener? = null
    private var mMainAdapter: MainAdapter? = null
    private var mNewCategoryAction: SingleActionAdapter? = null
    private var mUpgradeAction: SingleActionAdapter? = null

    interface Listener {
        fun onDrawerItemClicked()
        fun switchToFragment(fragment: Fragment)
    }

    fun interface OnNewCategoryAddedListener {
        fun onNewCategoryAdded(j: Long)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_main_drawer, container, false)
        val listView = view.findViewById<ListView>(R.id.list)
        mListView = listView
        listView.onItemClickListener = this
        val context = requireContext()
        mDatabase = DatabaseProvider.getDatabase(context)
        mMainAdapter = MainAdapter()
        mCategoriesAdapter = CategoriesAdapter(context)
        mFoldersAdapter = FoldersAdapter(context)
        val multiAdapter = MultiAdapter()
        mAdapter = multiAdapter
        multiAdapter.addAdapter(object : SingleViewAdapter(context, R.layout.drawer_header) {
            override fun bindView(view: View) {
                super.bindView(view)
                view.setPadding(0, mInset, 0, 0)
                view.findViewById<TextView>(R.id.title).setText(
                    if (ProManager.isUnlocked(context)) R.string.app_name_pro else R.string.app_name
                )
            }
        })
        mAdapter!!.addAdapter(SingleViewAdapter(context, R.layout.drawer_content_spacing))
        mAdapter!!.addAdapter(mMainAdapter)
        mAdapter!!.addAdapter(SingleViewAdapter(context, R.layout.categories_list_header))
        mAdapter!!.addAdapter(mCategoriesAdapter)
        val singleActionAdapter = SingleActionAdapter(context, R.drawable.ic_create_category, R.string.categories_new)
        mNewCategoryAction = singleActionAdapter
        mAdapter!!.addAdapter(singleActionAdapter)
        val folderSectionAdapter = MultiAdapter()
        mFolderSection = folderSectionAdapter
        folderSectionAdapter.addAdapter(SingleViewAdapter(context, R.layout.folders_list_header))
        folderSectionAdapter.addAdapter(mFoldersAdapter)
        mAdapter!!.addAdapter(folderSectionAdapter)
        mAdapter!!.addAdapter(SingleViewAdapter(context, R.layout.drawer_divider))
        val upgradeActionAdapter = SingleActionAdapter(context, R.drawable.ic_drawer_upgrade, R.string.drawer_upgrade_title)
        mUpgradeAction = upgradeActionAdapter
        mAdapter!!.addAdapter(upgradeActionAdapter)
        mAdapter!!.addAdapter(DrawerFooterAdapter(context))
        mListView!!.adapter = mAdapter
        return view
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    fun refresh() {
        mCategoriesAdapter?.changeCursor(
            mDatabase?.query(CategoriesTable.TABLE_NAME, arrayOf("_id", "name"), null, null, null, null, null)
        )
        if (isAdded) {
            val ctx = context ?: return
            val foldersInDrawer = PreferenceManager.getDefaultSharedPreferences(ctx).getBoolean("folders_in_drawer", false)
            mAdapter?.setEnabled(mFolderSection, foldersInDrawer)
            if (foldersInDrawer) {
                mFoldersAdapter?.changeCursor(
                    mDatabase?.rawQuery("SELECT _id, folder FROM books WHERE hidden=0 GROUP BY folder", null)
                )
            }
            mAdapter?.setEnabled(mUpgradeAction, !ProManager.isUnlocked(ctx))
        }
        mAdapter?.notifyDataSetChanged()
    }

    override fun onDestroy() {
        super.onDestroy()
        mCategoriesAdapter?.changeCursor(null)
    }

    fun setListener(listener: Listener?) {
        mListener = listener
    }

    override fun onItemClick(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
        val adapter = mAdapter ?: return
        val projection = adapter.getProjection(position)
        if (projection.adapter == mMainAdapter) {
            mListener?.switchToFragment(BooksFragment())
        } else if (projection.adapter == mCategoriesAdapter) {
            mListener?.switchToFragment(BooksFragment.newCategoryInstance(id))
        } else if (projection.adapter == mNewCategoryAction) {
            showNewCategoryDialog { j2 ->
                if (isAdded) {
                    mListener?.switchToFragment(BooksFragment.newCategoryInstance(j2))
                }
            }
        } else {
            val baseAdapter = projection.adapter
            val folderSection = mFolderSection
            if (baseAdapter == folderSection && folderSection != null) {
                val projection2 = folderSection.getProjection(projection.index)
                val baseAdapter2 = projection2.adapter
                val foldersAdapter = mFoldersAdapter
                if (baseAdapter2 == foldersAdapter && foldersAdapter != null) {
                    val folderAtIndex = foldersAdapter.getFolderAtIndex(projection2.index)
                    if (folderAtIndex != null) {
                        mListener?.switchToFragment(BooksFragment.newFolderInstance(folderAtIndex))
                    }
                }
            } else if (projection.adapter is DrawerFooterAdapter) {
                val baseActivity = activity as? BaseActivity
                if (baseActivity != null) {
                    val index = projection.index
                    if (index == 0) {
                        startActivity(Intent(baseActivity, SettingsActivity::class.java))
                    } else if (index == 1) {
                        baseActivity.showFeedbackDialog()
                    }
                }
            } else if (projection.adapter == mUpgradeAction) {
                startActivity(ProManager.getUpgradeIntent("drawer"))
            }
        }
        mListener?.onDrawerItemClicked()
    }

    fun setCurrentFragment(fragment: Fragment?) {
        mFragment = fragment
        mAdapter?.notifyDataSetChanged()
    }

    fun setInset(inset: Int) {
        mInset = inset
    }

    fun showNewCategoryDialog(listener: OnNewCategoryAddedListener?) {
        val act = activity ?: return
        val view = (act.getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater).inflate(R.layout.dialog_category_name, null)
        val editText = view.findViewById<EditText>(R.id.name)
        val alertDialog = AlertDialog.Builder(act)
            .setTitle(R.string.new_category_dialog_title)
            .setNegativeButton(R.string.new_category_dialog_cancel, null as DialogInterface.OnClickListener?)
            .setPositiveButton(R.string.new_category_dialog_ok) { _, _ ->
                val str = editText.text.toString().trim()
                if (!TextUtils.isEmpty(str)) {
                    insertNewCategory(str, listener)
                }
            }
            .setView(view)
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
        alertDialog.getButton(DialogInterface.BUTTON_POSITIVE)?.isEnabled = false
    }

    private fun insertNewCategory(name: String, listener: OnNewCategoryAddedListener?) {
        val applicationContext = requireContext().applicationContext
        AppExecutors.getInstance().diskIO().execute {
            val contentValues = ContentValues().apply {
                put("name", name)
                put("created_date", System.currentTimeMillis())
                put(SyncBaseColumns._SYNC_ID, SyncUtils.newSyncId())
            }
            val newId = mDatabase?.insert(CategoriesTable.TABLE_NAME, null, contentValues) ?: -1L
            AppExecutors.getInstance().mainThread().execute {
                SyncUtils.notifyDataTouched(applicationContext)
                refresh()
                listener?.onNewCategoryAdded(newId)
            }
        }
    }

    private inner class CategoriesAdapter(context: Context) : CursorAdapter(context, null as Cursor?, 0) {
        override fun newView(context: Context, cursor: Cursor, parent: ViewGroup): View {
            return DrawerAdapterHelper.inflateView(context, parent)
        }

        override fun bindView(view: View, context: Context, cursor: Cursor) {
            var selected = false
            val id = cursor.getLong(0)
            val name = cursor.getString(1)
            val booksFragment = mFragment as? BooksFragment
            if (booksFragment != null && booksFragment.getFilter() == 1 && booksFragment.arguments?.getLong(BooksFragment.EXTRA_CATEGORY_ID) == id) {
                selected = true
            }
            DrawerAdapterHelper.bindView(context, view, R.drawable.ic_drawer_label, name, selected)
        }
    }

    private inner class MainAdapter : BaseAdapter() {
        override fun getCount(): Int = 1
        override fun getItem(position: Int): Any? = null
        override fun getItemId(position: Int): Long = 0L

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val ctx = parent.context
            val view = convertView ?: DrawerAdapterHelper.inflateView(ctx, parent)
            val booksFragment = mFragment as? BooksFragment
            DrawerAdapterHelper.bindView(
                ctx,
                view,
                R.drawable.ic_drawer_book,
                getString(R.string.my_books),
                booksFragment != null && booksFragment.getFilter() == 0
            )
            return view
        }
    }

    private inner class FoldersAdapter(context: Context) : CursorAdapter(context, null as Cursor?, 0) {
        override fun newView(context: Context, cursor: Cursor, parent: ViewGroup): View {
            return DrawerAdapterHelper.inflateView(context, parent)
        }

        override fun bindView(view: View, context: Context, cursor: Cursor) {
            val folderStr = cursor.getString(1)
            val displayName: String = if (folderStr != null && folderStr.startsWith("content://")) {
                try {
                    val treeUri = Uri.parse(folderStr)
                    val docId = DocumentsContract.getTreeDocumentId(treeUri)
                    val colon = docId.indexOf(':')
                    if (colon >= 0) docId.substring(colon + 1) else docId
                } catch (e: Exception) {
                    folderStr
                }
            } else if (folderStr != null) {
                val lastSlash = folderStr.lastIndexOf("/")
                if (lastSlash >= 0) folderStr.substring(lastSlash + 1) else folderStr
            } else {
                ""
            }
            val booksFragment = mFragment as? BooksFragment
            val isSelected = booksFragment != null && booksFragment.getFilter() == 2 && folderStr != null && folderStr == booksFragment.arguments?.getString("folder")
            DrawerAdapterHelper.bindView(context, view, R.drawable.ic_drawer_folder, displayName, isSelected)
        }

        fun getFolderAtIndex(position: Int): String? {
            val cur = cursor
            if (cur != null && cur.moveToPosition(position)) {
                return cur.getString(1)
            }
            return null
        }
    }
}
