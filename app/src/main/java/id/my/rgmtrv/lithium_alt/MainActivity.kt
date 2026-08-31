package id.my.rgmtrv.lithium_alt

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.AdapterView
import android.widget.ListAdapter
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.view.ActionMode
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import androidx.preference.PreferenceManager
import com.google.android.material.snackbar.Snackbar
import id.my.rgmtrv.lithium_alt.backup.BackupEvents
import id.my.rgmtrv.lithium_alt.db.BookCategoryLinksTable
import id.my.rgmtrv.lithium_alt.db.BooksTable
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider
import id.my.rgmtrv.lithium_alt.library.LibraryUpdate
import id.my.rgmtrv.lithium_alt.library.LibraryUpdateControllerFragment
import id.my.rgmtrv.lithium_alt.library.LibraryUpdateReportDialog
import id.my.rgmtrv.lithium_alt.model.SearchHistoryManager
import id.my.rgmtrv.lithium_alt.sync.SyncListener
import id.my.rgmtrv.lithium_alt.sync.SyncManager
import id.my.rgmtrv.lithium_alt.ui.RecentSearchesAdapter
import id.my.rgmtrv.lithium_alt.util.AnimationUtils
import id.my.rgmtrv.lithium_alt.util.AsyncHelper
import id.my.rgmtrv.lithium_alt.util.FragmentComparison
import id.my.rgmtrv.lithium_alt.util.SearchableFragment
import id.my.rgmtrv.lithium_alt.util.ThemeUtils
import id.my.rgmtrv.lithium_alt.util.Utils
import id.my.rgmtrv.lithium_alt.widget.ScrimInsetsFrameLayout
import id.my.rgmtrv.lithium_alt.widget.SearchBarView
import java.util.Collections
import kotlin.math.hypot
import kotlin.math.roundToInt

class MainActivity : BaseActivity(), MainDrawerFragment.Listener, SearchBarView.SearchBarListener, LibraryUpdate.Listener, AdapterView.OnItemClickListener, BackupEvents.Observer, SyncListener {
    private var mBackupWasRestored = false
    private var mContentView: View? = null
    private var mCreateShortcut = false
    private var mDrawer: MainDrawerFragment? = null
    private var mDrawerLayout: DrawerLayout? = null
    private var mFragment: Fragment? = null
    private var mHandler: Handler? = null
    private var mNoticeShown = false
    private var mPrefs: SharedPreferences? = null
    private var mRecentSearchesAdapter: RecentSearchesAdapter? = null
    private var mRecentSearchesListView: ListView? = null
    private var mRefreshSnackbar: Snackbar? = null
    private var mSearchBarView: SearchBarView? = null
    private var mSearchHistoryManager: SearchHistoryManager? = null
    private var mSearchQuery: String? = null
    private var mSearchShown = false
    private var mSearchSubmitted = false
    private var mUpdateControllerFragment: LibraryUpdateControllerFragment? = null
    private val mHideNoticeRunnable = Runnable { hideNotice() }
    private val mAsync = AsyncHelper()

    companion object {
        private const val FRAGMENT_UPDATE_CONTROLLER = "update_controller"
        private const val REQUEST_SEARCH_VOICE = 0
        private const val TAG = "MainActivity"
    }

    override fun onSyncStarted() {}

    override fun onCreate(bundle: Bundle?) {
        setTheme(R.style.Theme_Lithium_WithStatusBar)
        super.onCreate(bundle)
        setToolbarHasElevation(false)
        setContentView(R.layout.activity_main)
        setNoWindowBackground()
        setDisplayUpButton(true)
        toolbar?.setNavigationIcon(R.drawable.ic_action_hamburger)
        ViewCompat.setElevation(findViewById(R.id.toolbar_container), Utils.dpToPx(this, 4).toFloat())
        this.mPrefs = PreferenceManager.getDefaultSharedPreferences(this)
        val intent = intent
        this.mCreateShortcut = intent != null && "android.intent.action.CREATE_SHORTCUT" == intent.action
        val drawerLayout = findViewById<DrawerLayout>(R.id.drawer_layout)
        this.mDrawerLayout = drawerLayout
        drawerLayout.setStatusBarBackgroundColor(ContextCompat.getColor(this, R.color.app_primary_dark))
        val mainDrawerFragment = supportFragmentManager.findFragmentById(R.id.drawer) as MainDrawerFragment
        this.mDrawer = mainDrawerFragment
        mainDrawerFragment.setListener(this)
        findViewById<ScrimInsetsFrameLayout>(R.id.drawer_scrim).setOnInsetsCallback { rect: Rect ->
            this.mDrawer?.setInset(rect.top)
        }
        this.mContentView = findViewById(R.id.content)
        val searchBarView = findViewById<SearchBarView>(R.id.search_bar)
        this.mSearchBarView = searchBarView
        searchBarView.visibility = View.GONE
        this.mSearchBarView!!.setListener(this)
        this.mSearchBarView!!.addExtraMenuResource(R.menu.main_search, Toolbar.OnMenuItemClickListener { menuItem: MenuItem ->
            if (menuItem.itemId != R.id.select_all) {
                return@OnMenuItemClickListener false
            }
            searchSelectAll()
            true
        })
        val listView = findViewById<ListView>(R.id.recent_searches)
        this.mRecentSearchesListView = listView
        listView.onItemClickListener = this
        val recentSearchesAdapter = RecentSearchesAdapter(this)
        this.mRecentSearchesAdapter = recentSearchesAdapter
        this.mRecentSearchesListView!!.adapter = recentSearchesAdapter as ListAdapter
        this.mSearchHistoryManager = SearchHistoryManager(DatabaseProvider.getDatabase(this), "main")
        val supportFragmentManager = supportFragmentManager
        supportFragmentManager.addOnBackStackChangedListener {
            this.mFragment = getSupportFragmentManager().findFragmentById(R.id.content)
            updateFragmentInfo()
        }
        var libraryUpdateControllerFragment = supportFragmentManager.findFragmentByTag(FRAGMENT_UPDATE_CONTROLLER) as? LibraryUpdateControllerFragment
        this.mUpdateControllerFragment = libraryUpdateControllerFragment
        if (libraryUpdateControllerFragment == null) {
            val newFragment = LibraryUpdateControllerFragment()
            this.mUpdateControllerFragment = newFragment
            supportFragmentManager.beginTransaction().add(newFragment, FRAGMENT_UPDATE_CONTROLLER).commitNow()
        }
        this.mHandler = Handler()
        if (bundle == null) {
            val i = this.mPrefs!!.getInt("filter", 0)
            if (i == 0) {
                switchToFragment(BooksFragment.newInstance(), false)
            } else if (i == 1) {
                switchToFragment(BooksFragment.newCategoryInstance(this.mPrefs!!.getLong(BookCategoryLinksTable.COLUMN_CATEGORY_ID, -1L)), false)
            } else if (i == 2) {
                switchToFragment(BooksFragment.newFolderInstance(this.mPrefs!!.getString("folder", null)), false)
            }
        } else {
            this.mFragment = getSupportFragmentManager().findFragmentById(R.id.content)
            updateFragmentInfo()
        }
        if (this.mPrefs!!.getBoolean("open_last_book", false) && bundle == null && !this.mCreateShortcut) {
            val cursorQuery = DatabaseProvider.getDatabase(this).query(BooksTable.TABLE_NAME, arrayOf("_id"), null, null, null, null, "last_open_date DESC", "1")
            if (cursorQuery.moveToFirst()) {
                startActivity(Intent(this, ReaderActivity::class.java).putExtra("book_id", cursorQuery.getLong(0)))
            }
            cursorQuery.close()
        }
        BackupEvents.addObserver(this)
    }

    private fun searchSelectAll() {
        val fragment = this.mFragment
        if (fragment is BooksFragment) {
            fragment.selectAll()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        BackupEvents.removeObserver(this)
    }

    override fun onResume() {
        super.onResume()
        if (this.mBackupWasRestored) {
            this.mBackupWasRestored = false
            switchToFragment(BooksFragment.newInstance())
        }
        val updateController = this.mUpdateControllerFragment
        if (updateController != null && !updateController.isActiveOrHasResult) {
            this.mHandler?.postDelayed({ refreshBooks(false) }, 250L)
        } else if (updateController != null) {
            val result = updateController.result
            if (result != null) {
                showNotice()
                onLibraryUpdateDone(result)
                updateController.clear()
            } else if (updateController.isForced) {
                showNotice()
            } else if (updateController.hasFound) {
                onLibraryUpdateFoundBook()
            }
        }
        SyncManager.getInstance(this).maybeSyncAfterStart(this)
    }

    fun switchToFragment(fragment: Fragment, addToBackStack: Boolean) {
        this.mFragment = fragment
        if (this.mCreateShortcut && fragment is BooksFragment) {
            fragment.enablePickMode { j -> createShortcutForBook(j) }
        }
        val fragmentTransactionReplace = supportFragmentManager.beginTransaction().replace(R.id.content, fragment)
        if (addToBackStack) {
            fragmentTransactionReplace.addToBackStack("Entry")
        }
        fragmentTransactionReplace.commit()
        updateFragmentInfo()
    }

    private fun updateFragmentInfo() {
        invalidateOptionsMenu()
        this.mDrawer?.setCurrentFragment(this.mFragment)
        val fragment = this.mFragment
        if (fragment is BooksFragment) {
            val arguments = fragment.arguments
            val editorEdit = this.mPrefs?.edit() ?: return
            editorEdit.putInt("filter", fragment.getFilter())
            if (arguments != null) {
                if (fragment.getFilter() == 1) {
                    editorEdit.putLong(BookCategoryLinksTable.COLUMN_CATEGORY_ID, arguments.getLong(BooksFragment.EXTRA_CATEGORY_ID))
                } else if (fragment.getFilter() == 2) {
                    editorEdit.putString("folder", arguments.getString("folder"))
                }
            }
            editorEdit.apply()
        }
    }

    fun refreshBooks(force: Boolean) {
        if (force && !this.mNoticeShown) {
            showNotice()
        }
        this.mUpdateControllerFragment?.startUpdate(force)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        val menuItem = menu.findItem(R.id.search)
        val fragment = this.mFragment
        menuItem?.isVisible = fragment is SearchableFragment
        return true
    }

    override fun onOptionsItemSelected(menuItem: MenuItem): Boolean {
        val itemId = menuItem.itemId
        if (itemId == android.R.id.home) {
            this.mDrawerLayout?.openDrawer(GravityCompat.START)
            return true
        }
        if (itemId == R.id.refresh) {
            refreshBooks(true)
            return true
        }
        if (itemId == R.id.search) {
            showSearchBar()
            return true
        }
        return super.onOptionsItemSelected(menuItem)
    }

    override fun onSaveInstanceState(bundle: Bundle) {
        super.onSaveInstanceState(bundle)
        bundle.putBoolean("searchShown", this.mSearchShown)
    }

    override fun onRestoreInstanceState(bundle: Bundle) {
        if (bundle.getBoolean("searchShown")) {
            this.mSearchShown = true
            this.mSearchBarView?.visibility = View.VISIBLE
            this.mDrawerLayout?.setStatusBarBackgroundColor(ContextCompat.getColor(this, R.color.search_status_bar_color))
        }
        super.onRestoreInstanceState(bundle)
    }

    private fun showSearchBar() {
        if (this.mSearchShown) {
            return
        }
        val fastOutSlowInInterpolator = FastOutSlowInInterpolator()
        val viewFindViewById = findViewById<View>(R.id.search)
        val searchBar = this.mSearchBarView ?: return
        if (viewFindViewById != null) {
            val viewFindViewById2 = findViewById<View>(R.id.toolbar_container)
            val iArr = IntArray(2)
            viewFindViewById.getLocationInWindow(iArr)
            val width = iArr[0] + (viewFindViewById.width / 2)
            val height = viewFindViewById2.height / 2
            val animatorCreateCircularReveal = AnimationUtils.createCircularReveal(searchBar, width, height, 0.0f, hypot(width.toDouble(), (viewFindViewById2.height - height).toDouble()).toFloat())
            animatorCreateCircularReveal.interpolator = fastOutSlowInInterpolator
            animatorCreateCircularReveal.duration = 275L
            animatorCreateCircularReveal.start()
        }
        searchBar.visibility = View.VISIBLE
        this.mSearchShown = true
        searchBar.activate()
        showRecentSearches()
        if (Build.VERSION.SDK_INT >= 21) {
            val drawer = this.mDrawerLayout
            if (drawer != null) {
                val objectAnimatorOfArgb = ObjectAnimator.ofArgb(drawer, "statusBarBackgroundColor", ContextCompat.getColor(this, R.color.app_primary_dark), ContextCompat.getColor(this, R.color.search_status_bar_color))
                objectAnimatorOfArgb.interpolator = fastOutSlowInInterpolator
                objectAnimatorOfArgb.duration = 275L
                objectAnimatorOfArgb.start()
            }
        }
        if (Build.VERSION.SDK_INT < 23 || ThemeUtils.isInDarkMode(this)) {
            return
        }
        searchBar.systemUiVisibility = 8192
    }

    private fun hideSearchBar() {
        if (this.mSearchShown) {
            val fastOutSlowInInterpolator = FastOutSlowInInterpolator()
            val viewFindViewById = findViewById<View>(R.id.search)
            val searchBar = this.mSearchBarView
            if (viewFindViewById != null && searchBar != null) {
                val viewFindViewById2 = findViewById<View>(R.id.toolbar_container)
                val iArr = IntArray(2)
                viewFindViewById.getLocationInWindow(iArr)
                val width = iArr[0] + (viewFindViewById.width / 2)
                val height = viewFindViewById2.height / 2
                val animatorCreateCircularReveal = AnimationUtils.createCircularReveal(searchBar, width, height, hypot(width.toDouble(), (viewFindViewById2.height - height).toDouble()).toFloat(), 0.0f)
                animatorCreateCircularReveal.interpolator = fastOutSlowInInterpolator
                animatorCreateCircularReveal.duration = 275L
                animatorCreateCircularReveal.addListener(AnimationUtils.goneAfter(searchBar))
                animatorCreateCircularReveal.start()
            } else {
                searchBar?.visibility = View.GONE
            }
            this.mSearchShown = false
            val lifecycleOwner = this.mFragment
            if (lifecycleOwner is SearchableFragment) {
                lifecycleOwner.onSearchQueryChanged(null)
            }
            searchBar?.deactivate()
            hideRecentSearches()
            if (Build.VERSION.SDK_INT >= 21) {
                val drawer = this.mDrawerLayout
                if (drawer != null) {
                    val objectAnimatorOfArgb = ObjectAnimator.ofArgb(drawer, "statusBarBackgroundColor", ContextCompat.getColor(this, R.color.search_status_bar_color), ContextCompat.getColor(this, R.color.app_primary_dark))
                    objectAnimatorOfArgb.interpolator = fastOutSlowInInterpolator
                    objectAnimatorOfArgb.duration = 275L
                    objectAnimatorOfArgb.start()
                }
            }
            if (Build.VERSION.SDK_INT < 23 || ThemeUtils.isInDarkMode(this)) {
                return
            }
            searchBar?.systemUiVisibility = 0
        }
    }

    private fun showRecentSearches() {
        val list = this.mRecentSearchesListView ?: return
        val historyManager = this.mSearchHistoryManager ?: return
        list.animate().cancel()
        list.visibility = View.VISIBLE
        list.alpha = 0.0f
        list.animate().alpha(1.0f).setDuration(200L).setListener(null).start()
        this.mRecentSearchesAdapter?.setQueries(historyManager.queries)
    }

    private fun hideRecentSearches() {
        val list = this.mRecentSearchesListView ?: return
        list.animate().alpha(0.0f).setDuration(200L).setListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animator: Animator) {
                list.visibility = View.GONE
            }
        }).start()
    }

    override fun onDrawerItemClicked() {
        this.mDrawerLayout?.closeDrawer(GravityCompat.START)
    }

    override fun switchToFragment(fragment: Fragment) {
        val current = this.mFragment
        if (current != null && fragment.javaClass == current.javaClass) {
            if (fragment !is FragmentComparison || fragment.equalsFragment(current)) {
                return
            }
        }
        switchToFragment(fragment, true)
    }

    private fun showNotice() {
        val content = this.mContentView ?: return
        val snackbarMake = Snackbar.make(content, R.string.library_updating, Snackbar.LENGTH_INDEFINITE)
        this.mRefreshSnackbar = snackbarMake
        snackbarMake.show()
        this.mNoticeShown = true
        this.mHandler?.removeCallbacks(this.mHideNoticeRunnable)
    }

    fun hideNotice() {
        this.mRefreshSnackbar?.dismiss()
        this.mNoticeShown = false
    }

    override fun onBackPressed() {
        val drawer = this.mDrawerLayout
        if (drawer != null && drawer.isDrawerOpen(GravityCompat.START)) {
            drawer.closeDrawer(GravityCompat.START)
        } else if (this.mSearchShown) {
            hideSearchBar()
        } else {
            if (supportFragmentManager.popBackStackImmediate(null as String?, 1)) {
                return
            }
            super.onBackPressed()
        }
    }

    override fun onSearchBack() {
        hideSearchBar()
    }

    override fun onSearchQueryChanged(query: String) {
        if (this.mSearchShown) {
            val lifecycleOwner = this.mFragment
            if (lifecycleOwner is SearchableFragment) {
                lifecycleOwner.onSearchQueryChanged(query)
            }
            this.mSearchSubmitted = false
            this.mSearchQuery = query
            if (query.isEmpty()) {
                showRecentSearches()
            } else {
                hideRecentSearches()
            }
        }
    }

    override fun onSearchVoiceClicked() {
        val intent = Intent("android.speech.action.RECOGNIZE_SPEECH")
        if (intent.resolveActivity(packageManager) == null) {
            Toast.makeText(this, R.string.no_voice_input_app, Toast.LENGTH_SHORT).show()
        } else {
            intent.putExtra("android.speech.extra.LANGUAGE_MODEL", "free_form")
            startActivityForResult(intent, REQUEST_SEARCH_VOICE)
        }
    }

    override fun onSearchSubmitted(str: String) {
        if (this.mSearchSubmitted) {
            return
        }
        this.mSearchSubmitted = true
        this.mSearchHistoryManager?.submitQuery(str)
    }

    override fun onSearchClearHistoryClicked() {
        if (this.mSearchHistoryManager?.clearHistory() == true) {
            this.mRecentSearchesAdapter?.setQueries(Collections.emptyList())
            this.mRecentSearchesAdapter?.notifyDataSetChanged()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, intent: Intent?) {
        super.onActivityResult(requestCode, resultCode, intent)
        if (requestCode != REQUEST_SEARCH_VOICE || resultCode != RESULT_OK) return
        val stringArrayListExtra = intent?.getStringArrayListExtra("android.speech.extra.RESULTS")
        if (!stringArrayListExtra.isNullOrEmpty()) {
            this.mSearchBarView?.setQueryAndSubmit(stringArrayListExtra[0])
        }
    }

    private fun refreshBooksList() {
        val fragment = this.mFragment
        if (fragment is BooksFragment) {
            fragment.refresh()
        }
    }

    fun refreshDrawer() {
        this.mDrawer?.refresh()
    }

    fun getDrawerFragment(): MainDrawerFragment? {
        return this.mDrawer
    }

    override fun onSupportActionModeStarted(actionMode: ActionMode) {
        super.onSupportActionModeStarted(actionMode)
        this.mDrawerLayout?.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED)
        if (!this.mSearchShown || Build.VERSION.SDK_INT < 23 || ThemeUtils.isInDarkMode(this)) {
            return
        }
        this.mSearchBarView?.systemUiVisibility = 0
    }

    override fun onSupportActionModeFinished(actionMode: ActionMode) {
        super.onSupportActionModeFinished(actionMode)
        this.mDrawerLayout?.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED)
        if (!this.mSearchShown || Build.VERSION.SDK_INT < 23 || ThemeUtils.isInDarkMode(this)) {
            return
        }
        this.mSearchBarView?.systemUiVisibility = 8192
    }

    fun createShortcutForBook(bookId: Long) {
        this.mAsync.run(PrepareBookShortcutDetailsTask(this, bookId, Utils.dpToPx(this, 48))) { obj ->
            val bookShortcutDetails = obj as BookShortcutDetails
            if (!bookShortcutDetails.success) {
                Log.e(TAG, "Shortcut not added.")
                return@run
            }
            val intentPutExtra = Intent(this, ReaderActivity::class.java)
                .setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .setAction(Intent.ACTION_VIEW)
                .putExtra("book_id", bookId)
                .putExtra(ReaderActivity.EXTRA_LAUNCH_SOURCE, ReaderActivity.LAUNCH_SOURCE_WIDGET_SHORTCUT)
            val builder = ShortcutInfoCompat.Builder(this, "book_$bookId")
            builder.setLongLabel(bookShortcutDetails.title ?: "")
            builder.setShortLabel(bookShortcutDetails.title ?: "")
            if (bookShortcutDetails.cover != null) {
                builder.setIcon(IconCompat.createWithBitmap(bookShortcutDetails.cover!!))
            } else {
                builder.setIcon(IconCompat.createWithResource(this, R.drawable.ic_app_shortcut_no_cover))
            }
            builder.setIntent(intentPutExtra)
            setResult(RESULT_OK, ShortcutManagerCompat.createShortcutResultIntent(this, builder.build()))
            finish()
        }
    }

    fun onFragmentInvalid() {
        this.mHandler?.post { internalOnFragmentInvalid() }
    }

    fun internalOnFragmentInvalid() {
        val fragmentNewInstance = BooksFragment.newInstance()
        supportFragmentManager.popBackStackImmediate(null as String?, 1)
        switchToFragment(fragmentNewInstance, false)
    }

    fun onFragmentInvalidatedDrawer() {
        this.mDrawer?.refresh()
    }

    fun onFragmentRedirect(fragment: Fragment) {
        switchToFragment(fragment)
    }

    fun onFragmentForceRefresh() {
        refreshBooks(true)
    }

    fun onFragmentSubmitSearch() {
        if (this.mSearchSubmitted) {
            return
        }
        this.mSearchSubmitted = true
        val query = this.mSearchQuery
        if (query != null) {
            this.mSearchHistoryManager?.submitQuery(query)
        }
    }

    override fun onLibraryUpdateFoundBook() {
        if (this.mNoticeShown) {
            return
        }
        showNotice()
    }

    override fun onLibraryUpdateAddedBook() {
        if (!this.mNoticeShown) {
            showNotice()
        }
        refreshBooksList()
        refreshDrawer()
    }

    override fun onLibraryUpdateDone(result: LibraryUpdate.Result) {
        val snackbar = this.mRefreshSnackbar
        if (snackbar != null && this.mNoticeShown) {
            if (!snackbar.isShown) {
                showNotice()
            }
            if (result.failedCount == 0) {
                if (result.successfulCount > 0) {
                    this.mRefreshSnackbar?.setText(resources.getQuantityString(R.plurals.library_updated_new, result.successfulCount, result.successfulCount))
                } else {
                    this.mRefreshSnackbar?.setText(R.string.library_updated_none)
                }
            } else {
                this.mRefreshSnackbar?.setText(R.string.library_update_failed)
                this.mRefreshSnackbar?.setAction(R.string.library_update_failed_details) {
                    LibraryUpdateReportDialog.newInstance(result).show(supportFragmentManager, "library_update_report")
                }
            }
        }
        refreshBooksList()
        refreshDrawer()
        if (result.removedIds.isNotEmpty()) {
            App.disableShortcutsForBooks(this, result.removedIds)
            App.refreshAppShortcuts(this)
        }
        if (this.mNoticeShown) {
            this.mHandler?.postDelayed(this.mHideNoticeRunnable, 2000L)
        }
    }

    override fun onItemClick(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
        if (parent == this.mRecentSearchesListView) {
            val adapter = this.mRecentSearchesAdapter ?: return
            this.mSearchBarView?.setQueryAndSubmit(adapter.getQuery(position))
        }
    }

    override fun onBackupRestoreEvent() {
        this.mBackupWasRestored = true
    }

    override fun onSyncCompleted() {
        refreshBooksList()
    }

    private class PrepareBookShortcutDetailsTask(
        private val mContext: Context,
        private val mBookId: Long,
        private val mSize: Int
    ) : AsyncHelper.Task<BookShortcutDetails>() {
        override fun run(): BookShortcutDetails {
            var iRound: Int
            var iRound2: Int
            val bookShortcutDetails = BookShortcutDetails()
            val cursorQuery = DatabaseProvider.getDatabase(this.mContext).query(
                BooksTable.TABLE_NAME,
                arrayOf(BooksTable.COLUMN_TITLE, BooksTable.COLUMN_COVER),
                "_id=?",
                arrayOf(this.mBookId.toString()),
                null,
                null,
                null
            )
            bookShortcutDetails.success = false
            if (cursorQuery.moveToNext()) {
                bookShortcutDetails.title = cursorQuery.getString(0)
                val string = cursorQuery.getString(1)
                if (string != null) {
                    var cover = BitmapFactory.decodeFile(string)
                    if (cover != null) {
                        val width = cover.width
                        val height = cover.height
                        if (width > height) {
                            val f = height.toFloat() / width.toFloat()
                            iRound2 = this.mSize
                            iRound = (iRound2.toFloat() * f).roundToInt()
                        } else {
                            val f2 = width.toFloat() / height.toFloat()
                            iRound = this.mSize
                            iRound2 = (iRound.toFloat() * f2).roundToInt()
                        }
                        cover = Bitmap.createScaledBitmap(cover, iRound2, iRound, false)
                        bookShortcutDetails.cover = cover
                    }
                }
                bookShortcutDetails.success = true
            }
            cursorQuery.close()
            return bookShortcutDetails
        }
    }

    internal class BookShortcutDetails {
        var cover: Bitmap? = null
        var success = false
        var title: String? = null
    }
}
