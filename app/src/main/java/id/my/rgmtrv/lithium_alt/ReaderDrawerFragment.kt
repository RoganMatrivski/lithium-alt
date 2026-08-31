package id.my.rgmtrv.lithium_alt

import android.content.Context
import android.content.DialogInterface
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.BaseAdapter
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ListAdapter
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.view.ViewCompat
import androidx.cursoradapter.widget.CursorAdapter
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager.widget.PagerAdapter
import androidx.viewpager.widget.ViewPager
import com.google.android.material.tabs.TabLayout
import id.my.rgmtrv.lithium_alt.book.Book
import id.my.rgmtrv.lithium_alt.book.TocEntry
import id.my.rgmtrv.lithium_alt.db.AnnotationsTable
import id.my.rgmtrv.lithium_alt.db.BookmarksTable
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider
import id.my.rgmtrv.lithium_alt.model.BookmarkManager
import id.my.rgmtrv.lithium_alt.ui.TocListAdapter
import id.my.rgmtrv.lithium_alt.util.Utils
import java.text.SimpleDateFormat
import java.util.Date

class ReaderDrawerFragment : Fragment(), AdapterView.OnItemClickListener, TabLayout.OnTabSelectedListener, TocListAdapter.OnClickListener {
    private var mAnnotationsListAdapter: AnnotationsListAdapter? = null
    private var mAnnotationsListView: ListView? = null
    private var mAnnotationsTabContainer: View? = null
    private var mBook: Book? = null
    private var mBookId: Long = 0
    private var mBookmarksListAdapter: BookmarksListAdapter? = null
    private var mBookmarksListView: ListView? = null
    private var mBookmarksTabContainer: View? = null
    private var mCurrentEntry: TocEntry? = null
    private var mDatabase: SQLiteDatabase? = null
    private var mListener: Listener? = null
    private var mPager: ViewPager? = null
    private var mTocEmptyView: View? = null
    private var mTocListAdapter: TocListAdapter? = null
    private var mTocListView: RecyclerView? = null
    private var mTocTabContainer: View? = null

    interface Listener {
        fun onDrawerDeleteAnnotation(j: Long)
        fun onDrawerInvalidatedBookmark()
        fun onDrawerSelectedAnnotation(j: Long, str: String?, str2: String?)
        fun onDrawerSelectedBookmark(str: String?)
        fun onDrawerSelectedChapter(tocEntry: TocEntry)
    }

    override fun onTabReselected(tab: TabLayout.Tab?) {}
    override fun onTabUnselected(tab: TabLayout.Tab?) {}

    override fun onCreateView(layoutInflater: LayoutInflater, viewGroup: ViewGroup?, bundle: Bundle?): View? {
        val viewInflate = layoutInflater.inflate(R.layout.fragment_reader_drawer, viewGroup, false)
        val context = layoutInflater.context
        this.mDatabase = DatabaseProvider.getDatabase(context)
        ViewCompat.setElevation(viewInflate.findViewById(R.id.tabs_container), Utils.dpToPx(context, 1).toFloat())
        val tabLayout = viewInflate.findViewById<TabLayout>(R.id.tabs)
        tabLayout.addOnTabSelectedListener(this as TabLayout.OnTabSelectedListener)
        val viewPager = viewInflate.findViewById<ViewPager>(R.id.pager)
        this.mPager = viewPager
        viewPager.adapter = TabsAdapter()
        tabLayout.setupWithViewPager(this.mPager)
        tabLayout.removeAllTabs()
        tabLayout.addTab(tabLayout.newTab().setIcon(getTabIcon(context, R.drawable.ic_tab_contents)))
        tabLayout.addTab(tabLayout.newTab().setIcon(getTabIcon(context, R.drawable.ic_tab_annotations)))
        tabLayout.addTab(tabLayout.newTab().setIcon(getTabIcon(context, R.drawable.ic_tab_bookmarks)))
        val viewInflate2 = layoutInflater.inflate(R.layout.fragment_reader_drawer_contents, null as ViewGroup?, false)
        this.mTocTabContainer = viewInflate2
        val recyclerView = viewInflate2.findViewById<RecyclerView>(R.id.contents_list)
        this.mTocListView = recyclerView
        recyclerView.setHasFixedSize(true)
        this.mTocListView!!.layoutManager = LinearLayoutManager(context, RecyclerView.VERTICAL, false)
        this.mTocEmptyView = this.mTocTabContainer!!.findViewById(R.id.empty)
        val tocListAdapter = TocListAdapter(context, this)
        this.mTocListAdapter = tocListAdapter
        this.mTocListView!!.adapter = tocListAdapter
        val viewInflate3 = layoutInflater.inflate(R.layout.fragment_reader_drawer_annotations, null as ViewGroup?, false)
        this.mAnnotationsTabContainer = viewInflate3
        val listView = viewInflate3.findViewById<ListView>(R.id.annotations_list)
        this.mAnnotationsListView = listView
        listView.emptyView = this.mAnnotationsTabContainer!!.findViewById(R.id.empty)
        val annotationsListAdapter = AnnotationsListAdapter(layoutInflater.context, null)
        this.mAnnotationsListAdapter = annotationsListAdapter
        this.mAnnotationsListView!!.adapter = annotationsListAdapter as ListAdapter
        val viewInflate4 = layoutInflater.inflate(R.layout.fragment_reader_drawer_bookmarks, null as ViewGroup?, false)
        this.mBookmarksTabContainer = viewInflate4
        val listView2 = viewInflate4.findViewById<ListView>(R.id.bookmarks_list)
        this.mBookmarksListView = listView2
        listView2.emptyView = this.mBookmarksTabContainer!!.findViewById(R.id.empty)
        val bookmarksListAdapter = BookmarksListAdapter(layoutInflater.context, null)
        this.mBookmarksListAdapter = bookmarksListAdapter
        this.mBookmarksListView!!.adapter = bookmarksListAdapter as ListAdapter
        return viewInflate
    }

    private fun getTabIcon(context: Context, resId: Int): Drawable? {
        val drawable = ContextCompat.getDrawable(context, resId) ?: return null
        return DrawableCompat.wrap(drawable)
    }

    override fun onDestroy() {
        super.onDestroy()
        this.mAnnotationsListAdapter?.changeCursor(null)
        this.mBookmarksListAdapter?.changeCursor(null)
    }

    fun setBook(book: Book, bookId: Long) {
        this.mBook = book
        this.mBookId = bookId
        val tocEntries = book.tocEntries ?: emptyList()
        this.mTocListAdapter?.setEntries(tocEntries)
        this.mTocEmptyView?.visibility = if (tocEntries.isEmpty()) View.VISIBLE else View.GONE
        updateAnnotations()
        updateBookmarks()
    }

    fun setListener(listener: Listener?) {
        this.mListener = listener
    }

    fun updateAnnotations() {
        val db = this.mDatabase ?: return
        this.mAnnotationsListAdapter?.changeCursor(
            db.query(
                AnnotationsTable.TABLE_NAME,
                arrayOf("_id", "created_date", AnnotationsTable.COLUMN_TEXT, "section_title", AnnotationsTable.COLUMN_COLOR, "url", AnnotationsTable.COLUMN_RANGE, AnnotationsTable.COLUMN_NOTE),
                "book_id=?",
                arrayOf(this.mBookId.toString()),
                null,
                null,
                null
            )
        )
    }

    fun updateBookmarks() {
        val db = this.mDatabase ?: return
        this.mBookmarksListAdapter?.changeCursor(
            db.query(
                BookmarksTable.TABLE_NAME,
                arrayOf("_id", "section_title", "timestamp", BookmarksTable.COLUMN_PAGE, "position"),
                "book_id=?",
                arrayOf(this.mBookId.toString()),
                null,
                null,
                null
            )
        )
        this.mBookmarksListAdapter?.notifyDataSetChanged()
    }

    fun setSelectedChapter(tocEntry: TocEntry?) {
        if (tocEntry != this.mCurrentEntry) {
            this.mCurrentEntry = tocEntry
            this.mTocListAdapter?.setCurrentEntry(tocEntry)
            if (tocEntry != null) {
                this.mTocListView?.post {
                    val list = this.mTocListView ?: return@post
                    val adapter = this.mTocListAdapter ?: return@post
                    val linearLayoutManager = list.layoutManager as? LinearLayoutManager ?: return@post
                    val finalPosition = adapter.getFinalPosition(tocEntry)
                    if (finalPosition >= 0 && (finalPosition < linearLayoutManager.findFirstCompletelyVisibleItemPosition() || finalPosition > linearLayoutManager.findLastCompletelyVisibleItemPosition())) {
                        linearLayoutManager.scrollToPositionWithOffset(finalPosition, 0)
                    }
                }
            }
        }
    }

    override fun onItemClick(adapterView: AdapterView<*>?, view: View?, position: Int, id: Long) {
        if (adapterView == this.mAnnotationsListView) {
            val cursor = this.mAnnotationsListAdapter?.cursor
            if (cursor != null && cursor.moveToPosition(position)) {
                this.mListener?.onDrawerSelectedAnnotation(id, cursor.getString(5), cursor.getString(6))
                return
            }
            return
        }
        if (adapterView == this.mBookmarksListView) {
            val cursor2 = this.mBookmarksListAdapter?.cursor
            if (cursor2 != null && cursor2.moveToPosition(position)) {
                this.mListener?.onDrawerSelectedBookmark(cursor2.getString(4))
            }
        }
    }

    override fun onTocEntryClick(tocEntry: TocEntry) {
        this.mListener?.onDrawerSelectedChapter(tocEntry)
    }

    fun setInset(top: Int, bottom: Int) {
        val view = view
        if (view != null) {
            view.findViewById<View>(R.id.tabs_container).setPadding(0, top, 0, 0)
            this.mTocListView?.setPadding(0, 0, 0, bottom)
            this.mAnnotationsListView?.setPadding(0, 0, 0, bottom)
            this.mBookmarksListView?.setPadding(0, 0, 0, bottom)
        }
    }

    override fun onTabSelected(tab: TabLayout.Tab?) {
        val viewPager = this.mPager
        if (viewPager != null && tab != null) {
            viewPager.currentItem = tab.position
        }
    }

    fun showBookmarkMenu(id: Long, view: View) {
        val act = activity ?: return
        val popupMenu = PopupMenu(act, view)
        popupMenu.inflate(R.menu.reader_drawer_bookmark_more)
        popupMenu.setOnMenuItemClickListener { menuItem: MenuItem ->
            if (menuItem.itemId != R.id.remove) {
                return@setOnMenuItemClickListener true
            }
            val db = mDatabase ?: return@setOnMenuItemClickListener true
            BookmarkManager(db).deleteBookmark(id)
            updateBookmarks()
            mListener?.onDrawerInvalidatedBookmark()
            true
        }
        popupMenu.show()
    }

    fun showAnnotationMenu(id: Long, view: View, note: String?) {
        val act = activity ?: return
        val popupMenu = PopupMenu(act, view)
        popupMenu.inflate(R.menu.reader_drawer_annotation_more)
        val menuItem = popupMenu.menu.findItem(R.id.notes)
        if (menuItem != null && note == null) {
            menuItem.isVisible = false
        }
        popupMenu.setOnMenuItemClickListener { item: MenuItem ->
            val itemId = item.itemId
            if (itemId == R.id.notes) {
                showAnnotationNotes(act, note)
                return@setOnMenuItemClickListener true
            }
            if (itemId != R.id.remove) {
                return@setOnMenuItemClickListener true
            }
            mListener?.onDrawerDeleteAnnotation(id)
            true
        }
        popupMenu.show()
    }

    private fun showAnnotationNotes(context: Context, notes: String?) {
        val viewInflate = LayoutInflater.from(context).inflate(R.layout.dialog_notes_view, null as ViewGroup?)
        viewInflate.findViewById<TextView>(R.id.notes).text = notes
        AlertDialog.Builder(context)
            .setView(viewInflate)
            .setPositiveButton(R.string.annotations_notes_dialog_ok, null as DialogInterface.OnClickListener?)
            .show()
    }

    inner class AnnotationsListAdapter(context: Context, cursor: Cursor?) : CursorAdapter(context, cursor, 0) {
        override fun newView(context: Context, cursor: Cursor, viewGroup: ViewGroup): View {
            return LayoutInflater.from(context).inflate(R.layout.annotations_list_item, viewGroup, false)
        }

        override fun bindView(view: View, context: Context, cursor: Cursor) {
            val textView = view.findViewById<TextView>(R.id.title)
            val textView2 = view.findViewById<TextView>(R.id.desc)
            val imageButton = view.findViewById<ImageButton>(R.id.menu)
            val viewNotesContainer = view.findViewById<View>(R.id.notes_container)
            val textView3 = view.findViewById<TextView>(R.id.notes)
            val position = cursor.position
            val j = cursor.getLong(0)
            val string = cursor.getString(2)
            var string2 = cursor.getString(3)
            val i = cursor.getInt(4)
            val string3 = cursor.getString(7)
            if (string2 == null) {
                string2 = this@ReaderDrawerFragment.mBook?.title
            }
            textView.text = string2
            textView2.text = string ?: this@ReaderDrawerFragment.getString(R.string.annotations_text_unavailable)
            val imageView = view.findViewById<ImageView>(R.id.color_block)
            val i2 = (-16777216) or i
            val gradientDrawable = ContextCompat.getDrawable(context, R.drawable.annotation_color)!!.mutate() as GradientDrawable
            gradientDrawable.setColor(i2)
            gradientDrawable.setStroke(Utils.dpToPx(context, 1), ColorUtils.compositeColors(ContextCompat.getColor(context, R.color.color_circle_stroke_overlay), i2))
            imageView.setImageDrawable(gradientDrawable)
            viewNotesContainer.visibility = if (string3 != null) View.VISIBLE else View.GONE
            textView3.text = string3
            imageButton.setOnClickListener { view2: View ->
                this@ReaderDrawerFragment.showAnnotationMenu(j, view2, string3)
            }
            view.setOnClickListener { view2: View ->
                this@ReaderDrawerFragment.onItemClick(this@ReaderDrawerFragment.mAnnotationsListView, view2, position, j)
            }
        }
    }

    inner class BookmarksListAdapter(context: Context, cursor: Cursor?) : CursorAdapter(context, cursor, 0) {
        override fun newView(context: Context, cursor: Cursor, viewGroup: ViewGroup): View {
            return LayoutInflater.from(context).inflate(R.layout.bookmarks_list_item, viewGroup, false)
        }

        override fun bindView(view: View, context: Context, cursor: Cursor) {
            val textView = view.findViewById<TextView>(R.id.title)
            val textView2 = view.findViewById<TextView>(R.id.desc)
            val imageButton = view.findViewById<ImageButton>(R.id.menu)
            val position = cursor.position
            val j = cursor.getLong(0)
            val string = cursor.getString(1)
            val str = SimpleDateFormat.getDateInstance(1).format(Date(cursor.getLong(2)))
            val i = cursor.getInt(3) + 1
            textView.text = string
            if (i != -1) {
                textView2.text = context.getString(R.string.bookmark_detail_line, i, str)
            } else {
                textView2.text = str
            }
            imageButton.setOnClickListener { view2: View ->
                this@ReaderDrawerFragment.showBookmarkMenu(j, view2)
            }
            view.setOnClickListener { view2: View ->
                this@ReaderDrawerFragment.onItemClick(this@ReaderDrawerFragment.mBookmarksListView, view2, position, j)
            }
        }
    }

    private inner class TabsAdapter : PagerAdapter() {
        override fun getCount(): Int = 3

        override fun isViewFromObject(view: View, obj: Any): Boolean = view === obj

        override fun instantiateItem(viewGroup: ViewGroup, position: Int): Any {
            val baseAdapter: BaseAdapter?
            val view: View?
            if (position == 0) {
                view = this@ReaderDrawerFragment.mTocTabContainer
                baseAdapter = null
            } else if (position == 1) {
                view = this@ReaderDrawerFragment.mAnnotationsTabContainer
                baseAdapter = this@ReaderDrawerFragment.mAnnotationsListAdapter
            } else if (position != 2) {
                view = null
                baseAdapter = null
            } else {
                view = this@ReaderDrawerFragment.mBookmarksTabContainer
                baseAdapter = this@ReaderDrawerFragment.mBookmarksListAdapter
            }
            if (view != null) {
                viewGroup.addView(view)
            }
            baseAdapter?.notifyDataSetChanged()
            return view ?: Any()
        }

        override fun destroyItem(viewGroup: ViewGroup, position: Int, obj: Any) {
            if (obj is View) {
                viewGroup.removeView(obj)
            }
        }
    }
}
