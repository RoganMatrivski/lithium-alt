package id.my.rgmtrv.lithium_alt

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.app.ActivityManager
import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.util.Log
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.ViewParent
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.AdapterView
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListAdapter
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.RelativeLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.interpolator.view.animation.FastOutLinearInInterpolator
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import androidx.interpolator.view.animation.LinearOutSlowInInterpolator
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import id.my.rgmtrv.lithium_alt.annotations.AnnotationController
import id.my.rgmtrv.lithium_alt.annotations.SelectionToolbarView
import id.my.rgmtrv.lithium_alt.backup.BackupEvents
import id.my.rgmtrv.lithium_alt.book.Book
import id.my.rgmtrv.lithium_alt.book.EPubBook
import id.my.rgmtrv.lithium_alt.book.SearchProvider
import id.my.rgmtrv.lithium_alt.book.SearchResult
import id.my.rgmtrv.lithium_alt.book.TocEntry
import id.my.rgmtrv.lithium_alt.content.BookView
import id.my.rgmtrv.lithium_alt.content.EPubBookView
import id.my.rgmtrv.lithium_alt.content.FootNoteWebView
import id.my.rgmtrv.lithium_alt.db.BooksTable
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider
import id.my.rgmtrv.lithium_alt.exceptions.BookLoadException
import id.my.rgmtrv.lithium_alt.exceptions.BookNotFoundException
import id.my.rgmtrv.lithium_alt.fonts.Font
import id.my.rgmtrv.lithium_alt.fonts.Fonts
import id.my.rgmtrv.lithium_alt.model.BookmarkManager
import id.my.rgmtrv.lithium_alt.model.SearchHistoryManager
import id.my.rgmtrv.lithium_alt.sync.SyncUtils
import id.my.rgmtrv.lithium_alt.themes.AppThemeManager
import id.my.rgmtrv.lithium_alt.themes.Theme
import id.my.rgmtrv.lithium_alt.themes.ThemeManager
import id.my.rgmtrv.lithium_alt.ui.RecentSearchesAdapter
import id.my.rgmtrv.lithium_alt.util.AnimationUtils
import id.my.rgmtrv.lithium_alt.util.AsyncHelper
import id.my.rgmtrv.lithium_alt.util.HtmlCompat
import id.my.rgmtrv.lithium_alt.util.ThemeUtils
import id.my.rgmtrv.lithium_alt.util.Utils
import id.my.rgmtrv.lithium_alt.widget.DisplayCutoutFrameLayout
import id.my.rgmtrv.lithium_alt.widget.ScrimInsetsFrameLayout
import id.my.rgmtrv.lithium_alt.widget.SearchBarView
import id.my.rgmtrv.lithium_alt.widget.SystemBarsFrame
import java.io.Serializable
import java.util.Collections
import java.util.Stack
import kotlin.math.hypot

class ReaderActivity : BaseActivity(), View.OnClickListener, ReaderDrawerFragment.Listener, SeekBar.OnSeekBarChangeListener, View.OnSystemUiVisibilityChangeListener, SearchBarView.SearchBarListener, ReaderSearchResultsAdapter.OnClickListener, AdapterView.OnItemClickListener, BackupEvents.Observer, SearchProvider.Callbacks {
    private var mAnnotationController: AnnotationController? = null
    private var mBackStack: Stack<BackStackEntry> = Stack()
    private var mBackupWasRestored = false
    private var mBook: Book? = null
    private var mBookColor = 0
    private var mBookContainerView: DisplayCutoutFrameLayout? = null
    private var mBookId: Long = 0
    private var mBookTitle: String? = null
    private var mBookView: BookView? = null
    private var mBookmarkHere = false
    private var mBookmarkManager: BookmarkManager? = null
    private var mBookmarkStatusUpdatePending = false
    private var mChapterNameView: TextView? = null
    private var mChromeLocked = false
    private var mChromeVisible = false
    private var mDisableDrawerGesture = false
    private var mDisplaySettingsFragment: DisplaySettingsFragment? = null
    private var mDisplaySettingsView: View? = null
    private var mDisplaySettingsVisible = false
    private var mDrawer: ReaderDrawerFragment? = null
    private var mDrawerLayout: DrawerLayout? = null
    private var mFootNotePopupView: View? = null
    private var mFootNoteTitle: TextView? = null
    private var mFootNoteTitleDefaultSize = 0f
    private var mFootNoteWebView: FootNoteWebView? = null
    private var mFootNoteWebViewContainer: LinearLayout? = null
    private var mHandler: Handler? = null
    private var mIsLoading = false
    private var mLastPageChangeRepeat: Long = 0
    private var mLoadStartTime: Long = 0
    private var mLoadingView: ProgressBar? = null
    private var mNavBarView: LinearLayout? = null
    private var mOverlay: View? = null
    private var mOverlayVisible = false
    private var mPageNumberView: TextView? = null
    private var mPageSeekView: SeekBar? = null
    private var mPaperPageNumberView: TextView? = null
    private var mPendingDisplaySettingsFragmentUpdate: Runnable? = null
    private var mPhotoLaunching = false
    private var mPositionTouched = false
    private var mPrefs: SharedPreferences? = null
    private var mRecentSearchesAdapter: RecentSearchesAdapter? = null
    private var mRecentSearchesListView: ListView? = null
    private var mSearchBarView: SearchBarView? = null
    private var mSearchHistoryManager: SearchHistoryManager? = null
    private var mSearchProvider: SearchProvider? = null
    private var mSearchResultsView: RecyclerView? = null
    private var mSearchUiView: View? = null
    private var mSearchUiVisible = false
    private var mSeekBackEntry: BackStackEntry? = null
    private var mSelectionToolbarView: SelectionToolbarView? = null
    private var mShowcasedImageView: ImageView? = null
    private var mStatusBarColor = 0
    private var mTheme: Theme? = null
    private var mThemeManager: ThemeManager? = null
    private var mTocEntry: TocEntry? = null
    private var mToolbarContainer: SystemBarsFrame? = null
    private var mUseBookWidePages = false
    private var mUserTrackingPage = false
    private var mFullscreenEnabled = true

    private val mPreloadNextFootNoteRunnable = Runnable { preloadNextFootNoteView() }
    private val mHideChromeRunnable = Runnable { setChromeVisible(false) }
    private val mUpdateBookmarkStatusRunnable = Runnable {
        updateBookmarkStatus()
        mBookmarkStatusUpdatePending = false
    }
    private val mAsync = AsyncHelper()
    private val mCallbacks: BookView.Callbacks = AnonymousClass6()
    private val mDisplaySettingListener = object : DisplaySettingsFragment.OnSettingChangedListener {
        override fun onTextSizeChanged(i: Int) {
            mBookView?.setTextSize(i)
            mFootNoteTitle?.setTextSize(0, mFootNoteTitleDefaultSize * (i / 100.0f))
        }

        override fun onMarginChanged(i: Int) {
            mBookView?.setMargin(i)
        }

        override fun onFontChanged(font: Font?) {
            if (font != null) {
                mBookView?.setFont(font)
            }
        }

        override fun onLineSpacingChanged(f: Float) {
            mBookView?.setLineSpacing(f)
        }

        override fun onTextAlignChanged(i: Int) {
            mBookView?.setTextAlign(i)
        }

        override fun onBrightnessChanged() {
            updateScreenSettings()
        }

        override fun onBrightnessPreview(f: Float) {
            setScreenBrightness(f, false)
        }

        override fun onThemeChanged() {
            val themeManager = mThemeManager ?: return
            mTheme = themeManager.theme
            setTheme(mTheme)
            if (USE_LOCAL_NIGHT_MODE) {
                delegate.setLocalNightMode(if (mTheme?.darkChrome == true) 2 else -100)
            }
        }

        override fun onFlowStyleChanged(str: String) {
            when (str) {
                "scrolled" -> mBookView?.setPreferredFlow(2)
                "auto" -> mBookView?.setPreferredFlow(0)
                "paged" -> mBookView?.setPreferredFlow(1)
            }
        }
    }

    private val mBookmarkMatcher = BookmarkManager.BookmarkMatcher { str ->
        str != null && mBookView?.isAtPosition(str) == true
    }

    companion object {
        private const val CHROME_HIDE_DELAY = 4000L
        private const val CHROME_HIDE_DELAY_SEEK = 2000L
        const val EXTRA_BOOK_ID = "book_id"
        const val EXTRA_LAUNCH_SOURCE = "source"
        const val LAUNCH_SOURCE_APP_SHORTCUT = "app_shortcut"
        const val LAUNCH_SOURCE_INTENT = "intent"
        const val LAUNCH_SOURCE_WIDGET_SHORTCUT = "widget_shortcut"
        const val PAGE_REPEAT_MIN_INTERVAL = 200L
        private const val REQUEST_SEARCH_VOICE = 1
        private const val STATE_BACK_STACK = "back_stack"
        private const val STATE_DISPLAY_SETTINGS_OPEN = "display_settings_open"
        private const val TAG = "ReaderActivity"
        private const val UPDATE_BOOKMARK_STATUS_SCROLLING_THRESHOLD = 150L
        val USE_LOCAL_NIGHT_MODE: Boolean = Build.VERSION.SDK_INT > 16
    }

    override fun onSearchQueryChanged(query: String) {}

    override fun onCreate(bundle: Bundle?) {
        super.onCreate(bundle)
        if (checkCriticalPermissions()) {
            setContentView(R.layout.activity_reader)
            setNoWindowBackground()
            setUseScreenSettings(true)
            setDisplayUpButton(true)
            val defaultSharedPreferences = PreferenceManager.getDefaultSharedPreferences(this)
            this.mPrefs = defaultSharedPreferences
            this.mFullscreenEnabled = defaultSharedPreferences.getBoolean("fullscreen", true) && Build.VERSION.SDK_INT >= 19
            this.mUseBookWidePages = defaultSharedPreferences.getBoolean("book_wide_pages", true)
            val drawerLayout = findViewById<DrawerLayout>(R.id.drawer_layout)
            this.mDrawerLayout = drawerLayout
            drawerLayout.addDrawerListener(object : DrawerLayout.SimpleDrawerListener() {
                override fun onDrawerSlide(view: View, f: Float) {
                    super.onDrawerSlide(view, f)
                    if (mFullscreenEnabled) {
                        setChromeLocked(f > 0.0f)
                    }
                }

                override fun onDrawerClosed(view: View) {
                    super.onDrawerClosed(view)
                    mDrawerLayout?.setDrawerLockMode(if (mDisableDrawerGesture) DrawerLayout.LOCK_MODE_LOCKED_CLOSED else DrawerLayout.LOCK_MODE_UNLOCKED)
                }
            })
            this.mDrawerLayout!!.systemUiVisibility = 1792
            val window = window
            if (this.mFullscreenEnabled) {
                this.mDrawerLayout!!.setOnSystemUiVisibilityChangeListener(this)
                if (Build.VERSION.SDK_INT >= 28) {
                    val attributes = window.attributes
                    attributes.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    window.attributes = attributes
                }
            } else {
                findViewById<View>(R.id.content_frame).fitsSystemWindows = true
                findViewById<View>(R.id.content_high_frame).fitsSystemWindows = true
            }
            if (Build.VERSION.SDK_INT >= 21) {
                window.navigationBarColor = 0
            }
            if (Build.VERSION.SDK_INT >= 27) {
                val decorView = window.decorView
                decorView.systemUiVisibility = decorView.systemUiVisibility and (-17)
            }
            if (Build.VERSION.SDK_INT >= 29) {
                window.isStatusBarContrastEnforced = false
                window.isNavigationBarContrastEnforced = false
            }
            if (!this.mFullscreenEnabled) {
                this.mDrawerLayout!!.setStatusBarBackgroundColor(ViewCompat.MEASURED_STATE_MASK)
            }
            val readerDrawerFragment = supportFragmentManager.findFragmentById(R.id.drawer) as ReaderDrawerFragment
            this.mDrawer = readerDrawerFragment
            readerDrawerFragment.setListener(this)
            val systemBarsFrame = findViewById<SystemBarsFrame>(R.id.toolbar_container)
            this.mToolbarContainer = systemBarsFrame
            val color = ContextCompat.getColor(this, R.color.app_primary_dark)
            this.mStatusBarColor = color
            systemBarsFrame.setSystemBarsBackgroundColor(color)
            val displayCutoutFrameLayout = findViewById<DisplayCutoutFrameLayout>(R.id.book_container)
            this.mBookContainerView = displayCutoutFrameLayout
            displayCutoutFrameLayout.setInsetCutout(if (this.mFullscreenEnabled) 2 else 0)
            findViewById<DisplayCutoutFrameLayout>(R.id.content_high_cutout_frame).setInsetCutout(if (this.mFullscreenEnabled) 1 else 0)
            val overlayView = findViewById<View>(R.id.overlay)
            this.mOverlay = overlayView
            overlayView.visibility = View.GONE
            overlayView.setOnClickListener(this)
            overlayView.isSoundEffectsEnabled = false
            ViewCompat.setTranslationZ(findViewById(R.id.selection_toolbar_layout), 100.0f)
            ViewCompat.setTranslationZ(findViewById(R.id.popup_layout), 100.0f)
            val searchUiView = findViewById<View>(R.id.search_ui)
            this.mSearchUiView = searchUiView
            searchUiView.visibility = View.INVISIBLE
            ViewCompat.setTranslationZ(searchUiView, 100.0f)
            val searchBarView = findViewById<SearchBarView>(R.id.search_bar)
            this.mSearchBarView = searchBarView
            searchBarView.setListener(this)
            ViewCompat.setElevation(searchBarView, Utils.dpToPx(this, 4).toFloat())
            val recyclerView = findViewById<RecyclerView>(R.id.search_results)
            this.mSearchResultsView = recyclerView
            recyclerView.setHasFixedSize(true)
            recyclerView.layoutManager = LinearLayoutManager(this, RecyclerView.VERTICAL, false)
            val listView = findViewById<ListView>(R.id.recent_searches)
            this.mRecentSearchesListView = listView
            listView.onItemClickListener = this
            val recentSearchesAdapter = RecentSearchesAdapter(this)
            this.mRecentSearchesAdapter = recentSearchesAdapter
            listView.adapter = recentSearchesAdapter as ListAdapter
            this.mSearchHistoryManager = SearchHistoryManager(DatabaseProvider.getDatabase(this), "book")
            val footNotePopupView = findViewById<View>(R.id.footNotePopup)
            this.mFootNotePopupView = footNotePopupView
            footNotePopupView.visibility = View.INVISIBLE
            val footNoteTitleView = findViewById<TextView>(R.id.footNoteTitle)
            this.mFootNoteTitle = footNoteTitleView
            this.mFootNoteTitleDefaultSize = footNoteTitleView.textSize
            this.mFootNoteWebViewContainer = findViewById(R.id.footNoteWebViewContainer)
            val progressBar = findViewById<ProgressBar>(R.id.loading)
            this.mLoadingView = progressBar
            progressBar.visibility = View.VISIBLE
            val navBar = findViewById<LinearLayout>(R.id.navBar)
            this.mNavBarView = navBar
            navBar.visibility = View.INVISIBLE
            ViewCompat.setElevation(navBar, Utils.dpToPx(this, 10).toFloat())
            this.mChapterNameView = findViewById(R.id.chapterName)
            this.mPageNumberView = findViewById(R.id.pageNumber)
            this.mPaperPageNumberView = findViewById(R.id.paperPageNumber)
            val seekBar = findViewById<SeekBar>(R.id.pageSeek)
            this.mPageSeekView = seekBar
            seekBar.setOnSeekBarChangeListener(this)
            this.mShowcasedImageView = findViewById(R.id.showcasedImage)
            val displaySettingsDropView = findViewById<View>(R.id.displaySettingsDropView)
            this.mDisplaySettingsView = displaySettingsDropView
            displaySettingsDropView.visibility = View.INVISIBLE
            val displaySettingsFragment = supportFragmentManager.findFragmentById(R.id.displaySettingsDropView) as? DisplaySettingsFragment
            this.mDisplaySettingsFragment = displaySettingsFragment
            displaySettingsFragment?.setOnSettingChangedListener(this.mDisplaySettingListener)
            val scrimInsetsFrameLayout = findViewById<ScrimInsetsFrameLayout>(R.id.drawer_scrim)
            val topMargin = (this.mDisplaySettingsView!!.layoutParams as ViewGroup.MarginLayoutParams).topMargin
            val rightMargin = (this.mDisplaySettingsView!!.layoutParams as ViewGroup.MarginLayoutParams).rightMargin
            scrimInsetsFrameLayout.setOnInsetsCallback { rect ->
                if (ViewCompat.getLayoutDirection(this.mDrawerLayout!!) == ViewCompat.LAYOUT_DIRECTION_LTR) {
                    rect.left = 0
                } else {
                    rect.right = 0
                }
                this.mDrawer?.setInset(rect.top, rect.bottom)
                scrimInsetsFrameLayout.setPadding(0, 0, rect.right, 0)
                val marginLayoutParams = this.mDisplaySettingsView!!.layoutParams as ViewGroup.MarginLayoutParams
                marginLayoutParams.topMargin = topMargin + rect.top
                marginLayoutParams.rightMargin = rightMargin + rect.right
                this.mDisplaySettingsView!!.layoutParams = marginLayoutParams
            }
            val handler = Handler()
            this.mHandler = handler
            handler.postDelayed(this.mPreloadNextFootNoteRunnable, 100L)
            this.mBookId = intent.getLongExtra("book_id", -1L)
            val database = DatabaseProvider.getDatabase(this)
            val annotationController = AnnotationController(this, database, this.mBookId)
            this.mAnnotationController = annotationController
            annotationController.setListener {
                this.mDrawer?.updateAnnotations()
            }
            setTheme(this.mTheme)
            this.mBookmarkManager = BookmarkManager(database)
            this.mChromeVisible = true
            if (bundle != null) {
                restoreSavedInstanceState(bundle)
            } else {
                this.mBackStack = Stack()
            }
            val cursorQuery = database.query(BooksTable.TABLE_NAME, arrayOf(BooksTable.COLUMN_TITLE, "file_path", BooksTable.COLUMN_CURRENT_POSITION, BooksTable.COLUMN_COVER_BACKGROUND, "hidden"), "_id=?", arrayOf(this.mBookId.toString()), null, null, null)
            if (cursorQuery.moveToFirst()) {
                this.mBookTitle = cursorQuery.getString(0)
                val filePath = cursorQuery.getString(1)
                val position = cursorQuery.getString(2)
                if (cursorQuery.getInt(4) > 0) {
                    cursorQuery.close()
                    finish()
                    return
                }
                title = this.mBookTitle
                val coverBg = cursorQuery.getInt(3)
                this.mBookColor = if (coverBg != 0) coverBg else -1
                applyChromeColor()
                this.mAsync.run(BookLoadTask(filePath)) { obj ->
                    val bookLoadResult = obj as BookLoadResult
                    onBookLoaded(bookLoadResult, position)
                }
                cursorQuery.close()
                if (bundle == null) {
                    App.reportAppShortcutUsed(this, "book_" + this.mBookId)
                }
                BackupEvents.addObserver(this)
                return
            }
            showNoSuchBookDialog()
            cursorQuery.close()
        }
    }

    private fun onBookLoaded(bookLoadResult: BookLoadResult, position: String?) {
        if (bookLoadResult.exception != null) {
            if (isFinishing) {
                return
            }
            if (bookLoadResult.exception is BookNotFoundException) {
                showBookNotFoundDialog(this.mBookTitle)
            } else {
                showBookFailedToLoadDialog()
            }
            return
        }
        val book = bookLoadResult.book ?: return
        this.mBook = book
        this.mSearchProvider = book.searchProvider
        this.mDrawer?.setBook(book, this.mBookId)
        supportInvalidateOptionsMenu()
        loadBookView(position)
        initSelectionToolbarView()
    }

    private fun applyChromeColor() {
        var color: Int
        val theme = this.mTheme
        if (ThemeUtils.isInDarkMode(this) || (theme != null && theme.darkChrome)) {
            color = ContextCompat.getColor(this, R.color.reader_dark_chrome_color)
        } else {
            color = this.mBookColor
            if (color == -1) {
                color = ContextCompat.getColor(this, R.color.app_primary)
            }
        }
        toolbar?.setBackgroundColor(color)
        this.mNavBarView?.setBackgroundColor(color)
        val iRgb = Color.rgb((Color.red(color) * 0.8f).toInt(), (Color.green(color) * 0.8f).toInt(), (Color.blue(color) * 0.8f).toInt())
        this.mStatusBarColor = iRgb
        this.mToolbarContainer?.setSystemBarsBackgroundColor(iRgb)
        if (Build.VERSION.SDK_INT >= 21) {
            setTaskDescription(ActivityManager.TaskDescription(this.mBookTitle, null as Bitmap?, color))
        }
    }

    override fun onSaveInstanceState(bundle: Bundle) {
        super.onSaveInstanceState(bundle)
        val backStackTransport = BackStackTransport()
        backStackTransport.entries = this.mBackStack
        bundle.putSerializable(STATE_BACK_STACK, backStackTransport)
        bundle.putBoolean(STATE_DISPLAY_SETTINGS_OPEN, this.mDisplaySettingsVisible)
    }

    override fun onRestoreInstanceState(bundle: Bundle) {
        super.onRestoreInstanceState(bundle)
        if (this.mDrawerLayout?.isDrawerOpen(GravityCompat.END) == true) {
            setChromeLocked(true)
        }
    }

    private fun restoreSavedInstanceState(bundle: Bundle) {
        val backStackTransport = bundle.getSerializable(STATE_BACK_STACK) as? BackStackTransport
        if (backStackTransport?.entries != null) {
            this.mBackStack = backStackTransport.entries!!
        }
        if (bundle.getBoolean(STATE_DISPLAY_SETTINGS_OPEN)) {
            this.mDisplaySettingsVisible = true
            this.mDisplaySettingsView?.visibility = View.VISIBLE
            showOverlayInstantly()
            this.mChromeVisible = false
            this.mToolbarContainer?.alpha = 0.0f
            setToolbarVisible(false)
        }
    }

    private fun showBookNotFoundDialog(str: String?) {
        AlertDialog.Builder(this)
            .setTitle(R.string.book_not_found_error_title)
            .setMessage(HtmlCompat.fromHtml(getString(R.string.book_not_found_error_message, str ?: "")))
            .setPositiveButton(R.string.book_not_found_ok) { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }

    private fun showNoSuchBookDialog() {
        AlertDialog.Builder(this)
            .setMessage(R.string.no_such_book_error_message)
            .setPositiveButton(R.string.no_such_book_error_ok) { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }

    fun showBookFailedToLoadDialog() {
        AlertDialog.Builder(this)
            .setMessage(R.string.book_failed_error_message)
            .setNegativeButton(R.string.book_failed_report) { _, _ ->
                startFeedback { finish() }
            }
            .setPositiveButton(R.string.book_failed_ok) { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }

    private fun loadBookView(str: String?) {
        val book = this.mBook
        if (book is EPubBook) {
            val ePubBookView = EPubBookView(this, this.mBookId, book, this.mCallbacks)
            this.mBookView = ePubBookView
            this.mBookContainerView?.addView(ePubBookView)
            val string = this.mPrefs?.getString("page_flow", AppThemeManager.VALUE_AUTO) ?: AppThemeManager.VALUE_AUTO
            val flow = when (string) {
                "scrolled" -> 2
                "paged" -> 1
                else -> 0
            }
            this.mBookView?.setPreferredFlow(flow)
            this.mBookView?.setPosition(str)
            this.mLoadStartTime = System.currentTimeMillis()
            this.mIsLoading = true
            val footNoteWebView = this.mFootNoteWebView
            if (footNoteWebView != null) {
                val viewParent: ViewParent? = this.mBookView
                if (viewParent is BookView.FootNoteProvider) {
                    footNoteWebView.setProvider(viewParent)
                }
            }
            Log.d(TAG, "Begin loading book")
            return
        }
        throw RuntimeException("Unknown book class.")
    }

    fun updateFeaturesForBookView() {
        val bookView = this.mBookView ?: return
        val prefs = this.mPrefs ?: return
        val book = this.mBook ?: return
        if (bookView.supportsFeature(1)) {
            val i = prefs.getInt("textSize", 100)
            bookView.setTextSize(i)
            this.mFootNoteTitle?.setTextSize(0, this.mFootNoteTitleDefaultSize * (i / 100.0f))
        } else {
            this.mFootNoteTitle?.setTextSize(0, this.mFootNoteTitleDefaultSize)
        }
        bookView.setMargin(prefs.getInt("margin", resources.getInteger(R.integer.default_margin_pc)))
        setTheme(this.mTheme)
        if (bookView.supportsFeature(8)) {
            bookView.setLineSpacing(prefs.getFloat("line_spacing", 1.5f))
        }
        if (bookView.supportsFeature(16)) {
            bookView.setTextAlign(prefs.getInt("text_align", 0))
        }
        val language = book.language ?: "en"
        val compatibleFonts = Fonts.getCompatibleFonts(language)
        val fontByName = Fonts.getFontByName(prefs.getString("font", null))
        val annotationController = this.mAnnotationController
        if (annotationController != null) {
            annotationController.setContext(bookView.getContextString(), bookView.createAnnotationRenderer(annotationController))
        }
        val runnable = Runnable {
            this.mDisplaySettingsFragment?.setFixedLayout(bookView.isFixedLayout())
            this.mDisplaySettingsFragment?.setLanguage(language)
            this.mDisplaySettingsFragment?.setCurrentFont(fontByName)
            this.mDisplaySettingsFragment?.setFeatures(bookView.getFeatures())
        }
        if (this.mDisplaySettingsFragment != null) {
            runnable.run()
        } else {
            this.mPendingDisplaySettingsFragmentUpdate = runnable
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.reader, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        menu.findItem(R.id.search)?.isVisible = this.mBook == null || this.mSearchProvider != null
        val book = this.mBook
        menu.findItem(R.id.goto_paper_page)?.isVisible = book != null && book.paperPages.isNotEmpty()
        val bookmarkItem = menu.findItem(R.id.bookmark)
        if (bookmarkItem != null) {
            bookmarkItem.setIcon(if (this.mBookmarkHere) R.drawable.ic_action_remove_bookmark else R.drawable.ic_action_add_bookmark)
            bookmarkItem.setTitle(if (this.mBookmarkHere) R.string.action_remove_bookmark else R.string.action_add_bookmark)
        }
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(menuItem: MenuItem): Boolean {
        val itemId = menuItem.itemId
        if (itemId == R.id.bookmark) {
            val bookView = this.mBookView ?: return true
            val bookmarkManager = this.mBookmarkManager ?: return true
            if (bookmarkManager.findBookmark(this.mBookId, this.mBookmarkMatcher) == BookmarkManager.NOT_FOUND) {
                bookmarkManager.insertBookmark(this.mBookId, bookView.getPosition(), getCurrentSectionTitle().trim(), bookView.getPage())
                this.mBookmarkHere = true
            } else {
                bookmarkManager.deleteBookmark(this.mBookId, this.mBookmarkMatcher)
                this.mBookmarkHere = false
            }
            this.mDrawer?.updateBookmarks()
            invalidateOptionsMenu()
            return true
        } else if (itemId == R.id.displaySettings) {
            setDisplaySettingVisible(true)
            return true
        } else if (itemId == R.id.goto_paper_page) {
            showPaperPageDialog()
            return true
        } else if (itemId == R.id.search) {
            showSearchUi()
            return true
        } else if (itemId == R.id.toc) {
            if (this.mDisableDrawerGesture) {
                this.mDrawerLayout?.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED)
            }
            this.mDrawerLayout?.openDrawer(GravityCompat.END)
            return true
        } else {
            return super.onOptionsItemSelected(menuItem)
        }
    }

    override fun onResume() {
        super.onResume()
        if (this.mBackupWasRestored) {
            recreate()
            return
        }
        val prefs = this.mPrefs ?: return
        if (Build.VERSION.SDK_INT >= 19 && this.mFullscreenEnabled != prefs.getBoolean("fullscreen", true)) {
            recreate()
            return
        }
        val bookWidePages = prefs.getBoolean("book_wide_pages", true)
        if (this.mUseBookWidePages != bookWidePages) {
            this.mUseBookWidePages = bookWidePages
            updateReadingProgress()
        }
        val disableDrawerGesture = prefs.getBoolean("disable_drawer_gesture", false)
        this.mDisableDrawerGesture = disableDrawerGesture
        this.mDrawerLayout?.setDrawerLockMode(if (disableDrawerGesture) DrawerLayout.LOCK_MODE_LOCKED_CLOSED else DrawerLayout.LOCK_MODE_UNLOCKED)
        if (this.mPhotoLaunching) {
            this.mBookView?.restorePictureShowcase {
                this.mShowcasedImageView?.visibility = View.GONE
                this.mShowcasedImageView?.setImageBitmap(null)
            }
            this.mPhotoLaunching = false
        }
        if (!this.mFullscreenEnabled || this.mChromeVisible || isSystemUiLocked()) {
            return
        }
        this.mHandler?.post { setSystemUiVisible(false) }
    }

    override fun onPause() {
        super.onPause()
        if (this.mBackupWasRestored) {
            return
        }
        val database = DatabaseProvider.getDatabase(this)
        val contentValues = ContentValues()
        val bookView = this.mBookView
        if (bookView != null && !this.mIsLoading) {
            contentValues.put(BooksTable.COLUMN_CURRENT_POSITION, bookView.getPosition())
            if (this.mPositionTouched) {
                contentValues.put(BooksTable.COLUMN_CURRENT_POSITION_TIMESTAMP, System.currentTimeMillis())
            }
        }
        contentValues.put(BooksTable.COLUMN_LAST_OPEN_DATE, System.currentTimeMillis())
        database.update(BooksTable.TABLE_NAME, contentValues, "_id=?", arrayOf(this.mBookId.toString()))
        App.refreshAppShortcuts(this)
        SyncUtils.notifyDataTouched(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        this.mHandler?.removeCallbacksAndMessages(null)
        this.mSearchProvider?.cancelSearch()
        val bookView = this.mBookView
        if (bookView != null) {
            this.mBookContainerView?.removeView(bookView)
            bookView.release()
        }
        val footNoteWebView = this.mFootNoteWebView
        if (footNoteWebView != null) {
            this.mFootNoteWebViewContainer?.removeView(footNoteWebView)
            footNoteWebView.destroy()
        }
        BackupEvents.removeObserver(this)
    }

    private fun inflateDisplaySettings() {
        if (this.mDisplaySettingsFragment != null) {
            return
        }
        val displaySettingsFragment = DisplaySettingsFragment()
        this.mDisplaySettingsFragment = displaySettingsFragment
        displaySettingsFragment.setOnSettingChangedListener(this.mDisplaySettingListener)
        supportFragmentManager.beginTransaction().add(R.id.displaySettingsDropView, displaySettingsFragment).commitNow()
        val runnable = this.mPendingDisplaySettingsFragmentUpdate
        if (runnable != null) {
            runnable.run()
            this.mPendingDisplaySettingsFragmentUpdate = null
        }
    }

    private fun setDisplaySettingVisible(z: Boolean) {
        val displaySettingsView = this.mDisplaySettingsView ?: return
        if (z == this.mDisplaySettingsVisible) {
            return
        }
        this.mDisplaySettingsVisible = z
        if (z) {
            inflateDisplaySettings()
        }
        displaySettingsView.alpha = if (z) 0.0f else 1.0f
        val interpolator = displaySettingsView.animate()
            .alpha(if (z) 1.0f else 0.0f)
            .setDuration(PAGE_REPEAT_MIN_INTERVAL)
            .setInterpolator(FastOutSlowInInterpolator())
        val animatorListener = if (z) AnimationUtils.visibleBefore(displaySettingsView) else AnimationUtils.invisibleAfter(displaySettingsView)
        interpolator.setListener(animatorListener)
        if (z) {
            showOverlay()
            if (this.mFullscreenEnabled && !this.mChromeVisible) {
                setSystemUiVisible(true)
            }
            setChromeVisible(false)
            return
        }
        hideOverlay()
        if (this.mFullscreenEnabled) {
            setSystemUiVisible(false)
        }
    }

    fun setChromeVisible(z: Boolean) {
        val toolbarContainer = this.mToolbarContainer ?: return
        val navBarView = this.mNavBarView ?: return
        if (z != this.mChromeVisible) {
            if (!this.mChromeLocked || z) {
                if (z && this.mBookView != null && !this.mIsLoading) {
                    updateReadingProgress()
                    updateBookmarkStatus()
                }
                val decelerateInterpolator = DecelerateInterpolator()
                toolbarContainer.animate()
                    .alpha(if (z) 1.0f else 0.0f)
                    .setDuration(PAGE_REPEAT_MIN_INTERVAL)
                    .setInterpolator(decelerateInterpolator)
                    .setListener(object : AnimatorListenerAdapter() {
                        override fun onAnimationStart(animator: Animator) {
                            if (z) {
                                setToolbarVisible(true)
                            }
                        }

                        override fun onAnimationEnd(animator: Animator) {
                            setToolbarVisible(z)
                        }
                    })
                val interpolator = navBarView.animate()
                    .translationY(if (z) 0.0f else Utils.dpToPx(this, 16).toFloat())
                    .setDuration(PAGE_REPEAT_MIN_INTERVAL)
                    .setInterpolator(decelerateInterpolator)
                val animatorListener = if (z) AnimationUtils.visibleBefore(navBarView) else AnimationUtils.invisibleAfter(navBarView)
                interpolator.setListener(animatorListener)
                if (this.mFullscreenEnabled && !isSystemUiLocked()) {
                    setSystemUiVisible(z)
                }
                this.mChromeVisible = z
                if (z) {
                    this.mHandler?.removeCallbacks(this.mHideChromeRunnable)
                    this.mHandler?.postDelayed(this.mHideChromeRunnable, CHROME_HIDE_DELAY)
                }
            }
        }
    }

    private fun isSystemUiLocked(): Boolean {
        return this.mDisplaySettingsVisible || this.mSearchUiVisible
    }

    fun setChromeLocked(z: Boolean) {
        this.mChromeLocked = z
        val currentVisible = this.mChromeVisible
        if (!currentVisible && z) {
            setChromeVisible(true)
            this.mHandler?.removeCallbacks(this.mHideChromeRunnable)
        } else if (currentVisible && !z) {
            setChromeVisible(false)
        }
    }

    private fun setSystemUiVisible(z: Boolean) {
        this.mDrawerLayout?.systemUiVisibility = if (!z) 3846 else 1792
    }

    fun showOverlay() {
        val overlay = this.mOverlay ?: return
        Utils.animateBackgroundToColor(overlay, 0x77000000)
        overlay.visibility = View.VISIBLE
        this.mOverlayVisible = true
    }

    private fun showOverlayInstantly() {
        val overlay = this.mOverlay ?: return
        overlay.setBackgroundColor(0x77000000)
        overlay.visibility = View.VISIBLE
        this.mOverlayVisible = true
    }

    private fun hideOverlay() {
        val overlay = this.mOverlay ?: return
        Utils.animateBackgroundToColor(overlay, 0)
        this.mHandler?.postDelayed({ overlay.visibility = View.GONE }, PAGE_REPEAT_MIN_INTERVAL)
        this.mOverlayVisible = false
    }

    private fun showSearchUi() {
        val searchUiView = this.mSearchUiView ?: return
        val searchBarView = this.mSearchBarView ?: return
        val recentSearchesList = this.mRecentSearchesListView ?: return
        if (this.mSearchUiVisible || this.mSearchProvider == null) {
            return
        }
        this.mSearchUiVisible = true
        val fastOutSlowInInterpolator = FastOutSlowInInterpolator()
        val animatorBuildSearchUiAnimation = buildSearchUiAnimation(true)
        animatorBuildSearchUiAnimation.duration = 500L
        animatorBuildSearchUiAnimation.interpolator = fastOutSlowInInterpolator
        animatorBuildSearchUiAnimation.addListener(AnimationUtils.visibleBefore(searchUiView))
        animatorBuildSearchUiAnimation.start()
        searchBarView.activate()
        this.mSearchResultsView?.adapter = null
        recentSearchesList.animate().cancel()
        recentSearchesList.visibility = View.VISIBLE
        recentSearchesList.alpha = 1.0f
        this.mRecentSearchesAdapter?.setQueries(this.mSearchHistoryManager?.queries)
        if (this.mFullscreenEnabled && !this.mChromeVisible) {
            setSystemUiVisible(true)
        }
        if (Build.VERSION.SDK_INT < 23 || ThemeUtils.isInDarkMode(this)) {
            return
        }
        searchUiView.systemUiVisibility = if (Build.VERSION.SDK_INT >= 26) 8208 else 8192
    }

    private fun hideSearchUi() {
        val searchUiView = this.mSearchUiView ?: return
        val searchBarView = this.mSearchBarView ?: return
        if (this.mSearchUiVisible) {
            this.mSearchUiVisible = false
            val fastOutSlowInInterpolator = FastOutSlowInInterpolator()
            val animatorBuildSearchUiAnimation = buildSearchUiAnimation(false)
            animatorBuildSearchUiAnimation.duration = 300L
            animatorBuildSearchUiAnimation.interpolator = fastOutSlowInInterpolator
            animatorBuildSearchUiAnimation.addListener(AnimationUtils.goneAfter(searchUiView))
            animatorBuildSearchUiAnimation.start()
            searchBarView.deactivate()
            this.mSearchProvider?.cancelSearch()
            if (this.mFullscreenEnabled && !this.mChromeVisible) {
                setSystemUiVisible(false)
            }
            if (Build.VERSION.SDK_INT < 23 || ThemeUtils.isInDarkMode(this)) {
                return
            }
            searchUiView.systemUiVisibility = 0
        }
    }

    private fun buildSearchUiAnimation(z: Boolean): Animator {
        val height: Int
        val width: Int
        val tb = toolbar
        val iArr = IntArray(2)
        tb?.getLocationInWindow(iArr)
        val viewFindViewById = tb?.findViewById<View>(R.id.search)
        if (viewFindViewById != null) {
            val iArr2 = IntArray(2)
            viewFindViewById.getLocationInWindow(iArr2)
            width = iArr2[0] + (viewFindViewById.width / 2)
            height = iArr2[1] + (viewFindViewById.height / 2)
        } else {
            width = tb?.width ?: 0
            height = ((tb?.height ?: 0) / 2) + iArr[1]
        }
        val searchUiView = this.mSearchUiView!!
        val fHypot = hypot(width.toDouble(), (searchUiView.height - height).toDouble()).toFloat()
        val fStart = if (z) 0.0f else fHypot
        val fEnd = if (z) fHypot else 0.0f
        return AnimationUtils.createCircularReveal(searchUiView, width, height, fStart, fEnd)
    }

    private fun showRecentSearches() {
        val recentSearchesList = this.mRecentSearchesListView ?: return
        recentSearchesList.animate().cancel()
        recentSearchesList.visibility = View.VISIBLE
        recentSearchesList.alpha = 0.0f
        recentSearchesList.animate().alpha(1.0f).setDuration(PAGE_REPEAT_MIN_INTERVAL).setListener(null).start()
        this.mRecentSearchesAdapter?.setQueries(this.mSearchHistoryManager?.queries)
    }

    private fun hideRecentSearches() {
        val recentSearchesList = this.mRecentSearchesListView ?: return
        recentSearchesList.animate().alpha(0.0f).setDuration(PAGE_REPEAT_MIN_INTERVAL).setListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animator: Animator) {
                recentSearchesList.visibility = View.GONE
            }
        }).start()
    }

    fun preloadNextFootNoteView() {
        val footNoteContainer = this.mFootNoteWebViewContainer ?: return
        val currentFootNoteView = this.mFootNoteWebView
        if (currentFootNoteView != null) {
            footNoteContainer.removeView(currentFootNoteView)
            currentFootNoteView.destroy()
        }
        val newFootNoteWebView = FootNoteWebView(this) { str -> handleFootnoteLink(str) }
        this.mFootNoteWebView = newFootNoteWebView
        val viewParent: ViewParent? = this.mBookView
        if (viewParent is BookView.FootNoteProvider) {
            newFootNoteWebView.setProvider(viewParent)
        }
        newFootNoteWebView.setBackgroundColor(0)
        footNoteContainer.addView(newFootNoteWebView, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    fun handleFootnoteLink(str: String) {
        if (SettingsHtmlActivity.EXTRA_FILE != Uri.parse(str).scheme) {
            handleExternalUrl(str)
        } else {
            (this.mBookView as? BookView.FootNoteProvider)?.onFootNoteNavigation(str)
            val overlay = this.mOverlay
            if (overlay != null) {
                onClick(overlay)
            }
        }
    }

    override fun onClick(view: View) {
        val footNotePopup = this.mFootNotePopupView
        if (view == this.mOverlay && this.mOverlayVisible) {
            hideOverlay()
            if (footNotePopup != null && footNotePopup.visibility == View.VISIBLE) {
                this.mHandler?.removeCallbacks(this.mPreloadNextFootNoteRunnable)
                this.mHandler?.postDelayed(this.mPreloadNextFootNoteRunnable, 300L)
                footNotePopup.animate()
                    .alpha(0.0f)
                    .scaleX(0.75f)
                    .scaleY(0.75f)
                    .setInterpolator(FastOutLinearInInterpolator())
                    .setDuration(195L)
                    .setListener(object : AnimatorListenerAdapter() {
                        override fun onAnimationEnd(animator: Animator) {
                            footNotePopup.visibility = View.INVISIBLE
                        }
                    })
            }
            if (this.mDisplaySettingsVisible) {
                setDisplaySettingVisible(false)
            }
        }
    }

    override fun onBackPressed() {
        val drawer = this.mDrawerLayout
        if (drawer != null && drawer.isDrawerOpen(GravityCompat.END)) {
            drawer.closeDrawer(GravityCompat.END)
            return
        }
        if (this.mSearchUiVisible) {
            hideSearchUi()
        } else if (this.mOverlayVisible) {
            val overlay = this.mOverlay
            if (overlay != null) {
                onClick(overlay)
            }
        } else {
            if (popBackStack()) {
                return
            }
            super.onBackPressed()
        }
    }

    override fun onDrawerSelectedChapter(tocEntry: TocEntry) {
        this.mDrawerLayout?.closeDrawer(GravityCompat.END)
        tocEntry.url?.let { this.mBookView?.jumpToToc(it) }
    }

    override fun onDrawerSelectedAnnotation(j: Long, str: String?, str2: String?) {
        this.mDrawerLayout?.closeDrawer(GravityCompat.END)
        pushBackStack()
        if (str != null && str2 != null) {
            this.mBookView?.jumpToAnnotation(j, str, str2)
        }
    }

    override fun onDrawerSelectedBookmark(str: String?) {
        this.mDrawerLayout?.closeDrawer(GravityCompat.END)
        pushBackStack()
        if (str != null) {
            this.mBookView?.setPosition(str)
        }
    }

    override fun onDrawerInvalidatedBookmark() {
        updateBookmarkStatus()
    }

    override fun onDrawerDeleteAnnotation(j: Long) {
        this.mAnnotationController?.deleteAnnotation(j)
    }

    override fun onProgressChanged(seekBar: SeekBar, i: Int, fromUser: Boolean) {
        val bookView = this.mBookView
        if (fromUser && seekBar == this.mPageSeekView && bookView != null) {
            if (bookView.getFlow() == 1 || (bookView.getFlow() == 2 && this.mUseBookWidePages)) {
                if (this.mUseBookWidePages) {
                    bookView.setPage(i, true)
                } else {
                    bookView.setLegacyPage(i, true)
                }
            } else {
                bookView.setScrollPosition(i / 100.0f, false)
            }
            updateReadingProgress()
        }
    }

    override fun onStartTrackingTouch(seekBar: SeekBar) {
        if (seekBar != this.mPageSeekView || this.mBookView == null) {
            return
        }
        if (!this.mChromeVisible) {
            setChromeVisible(true)
        }
        this.mHandler?.removeCallbacks(this.mHideChromeRunnable)
        this.mUserTrackingPage = true
        this.mSeekBackEntry = buildBackStackEntry()
    }

    override fun onStopTrackingTouch(seekBar: SeekBar) {
        if (seekBar != this.mPageSeekView || this.mBookView == null) {
            return
        }
        this.mHandler?.postDelayed(this.mHideChromeRunnable, CHROME_HIDE_DELAY_SEEK)
        this.mUserTrackingPage = false
        val seekBack = this.mSeekBackEntry
        if (seekBack != null) {
            this.mBackStack.push(seekBack)
            this.mSeekBackEntry = null
        }
    }

    private fun getCurrentSectionTitle(): String {
        val book = this.mBook
        val title = book?.title ?: ""
        val tocEntry = this.mTocEntry
        if (tocEntry != null) {
            val entryTitle = tocEntry.title
            if (!entryTitle.isNullOrBlank()) {
                return entryTitle
            }
        }
        val bookViewTitle = this.mBookView?.getTitle()
        return if (!bookViewTitle.isNullOrBlank()) bookViewTitle else title
    }

    fun updateTocEntry(tocEntry: TocEntry?) {
        this.mTocEntry = tocEntry
        val strTrim = getCurrentSectionTitle().trim()
        this.mAnnotationController?.setSectionTitle(strTrim)
        this.mChapterNameView?.text = strTrim
        this.mDrawer?.setSelectedChapter(tocEntry)
    }

    fun pushBackStack() {
        if (this.mBookView == null) {
            return
        }
        this.mBackStack.push(buildBackStackEntry())
    }

    private fun buildBackStackEntry(): BackStackEntry {
        val backStackEntry = BackStackEntry()
        backStackEntry.position = this.mBookView?.getPosition()
        return backStackEntry
    }

    private fun popBackStack(): Boolean {
        if (this.mBackStack.isEmpty() || this.mBookView == null) {
            return false
        }
        this.mBookView?.setPosition(this.mBackStack.pop().position)
        return true
    }

    private fun showPaperPageDialog() {
        val book = this.mBook ?: return
        val viewInflate = (getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater).inflate(R.layout.dialog_paper_page_number, null as ViewGroup?)
        val editText = viewInflate.findViewById<EditText>(R.id.page)
        viewInflate.findViewById<TextView>(R.id.page_count).text = getString(R.string.goto_paper_page_dialog_count, book.maxPaperPage)
        val alertDialog = AlertDialog.Builder(this)
            .setTitle(R.string.goto_paper_page_dialog_title)
            .setNegativeButton(R.string.goto_paper_page_dialog_cancel, null as DialogInterface.OnClickListener?)
            .setPositiveButton(R.string.goto_paper_page_dialog_go) { _, _ ->
                var numValueOf = -1
                try {
                    numValueOf = editText.text.toString().toInt()
                } catch (ignored: NumberFormatException) {}
                if (numValueOf > -1) {
                    if (book.paperPages.contains(numValueOf)) {
                        this.mBookView?.jumpToPaperPage(numValueOf)
                    } else {
                        Toast.makeText(this, R.string.goto_paper_page_missing, Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setView(viewInflate)
            .create()

        val window = alertDialog.window
        window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
        editText.setOnEditorActionListener { _, _, _ ->
            alertDialog.getButton(DialogInterface.BUTTON_POSITIVE)?.callOnClick()
            true
        }
        alertDialog.show()
    }

    override fun onSystemUiVisibilityChange(i: Int) {
        if ((i and View.SYSTEM_UI_FLAG_FULLSCREEN) == 0) {
            if (this.mPhotoLaunching || isSystemUiLocked()) {
                return
            }
            setChromeVisible(true)
            return
        }
        setChromeVisible(false)
    }

    fun setTheme(theme: Theme?) {
        val i = if (theme != null) theme.backgroundColor or ViewCompat.MEASURED_STATE_MASK else -1
        val bookView = this.mBookView
        if (bookView != null) {
            bookView.setTheme(theme)
            bookView.setBackgroundColor(i)
        }
        val iRgb = Color.rgb((Color.red(i) * 0.97f).toInt(), (Color.green(i) * 0.97f).toInt(), (Color.blue(i) * 0.97f).toInt())
        this.mBookContainerView?.setBackgroundColor(iRgb)
        this.mBookView?.setNonContentBackgroundColor(iRgb)
        if (Build.VERSION.SDK_INT >= 21) {
            val color = if (theme != null) theme.textColor or ViewCompat.MEASURED_STATE_MASK else ContextCompat.getColor(this, R.color.black_high)
            this.mLoadingView?.indeterminateDrawable?.setTint(color)
        }
        applyChromeColor()
    }

    override fun onKeyDown(keyCode: Int, keyEvent: KeyEvent): Boolean {
        val volumePagination = this.mPrefs?.getString("volume_pagination", "disabled") ?: "disabled"
        val bookView = this.mBookView
        if (bookView != null && bookView.getFlow() == 1 && "disabled" != volumePagination) {
            val nextKey = if ("reversed" == volumePagination) KeyEvent.KEYCODE_VOLUME_DOWN else KeyEvent.KEYCODE_VOLUME_UP
            if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                if (keyEvent.repeatCount > 0) {
                    val currentTimeMillis = System.currentTimeMillis()
                    if (currentTimeMillis - this.mLastPageChangeRepeat < PAGE_REPEAT_MIN_INTERVAL) {
                        return true
                    }
                    this.mLastPageChangeRepeat = currentTimeMillis
                }
                advancePage(if (keyCode == nextKey) 1 else -1)
                return true
            }
        }
        return super.onKeyDown(keyCode, keyEvent)
    }

    override fun onKeyUp(keyCode: Int, keyEvent: KeyEvent): Boolean {
        val volumePagination = this.mPrefs?.getString("volume_pagination", "disabled") ?: "disabled"
        val bookView = this.mBookView
        if (bookView == null || bookView.getFlow() != 1 || "disabled" == volumePagination || !(keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)) {
            return super.onKeyUp(keyCode, keyEvent)
        }
        return true
    }

    fun advancePage(i: Int) {
        if (this.mIsLoading) {
            return
        }
        this.mBookView?.advancePage(i)
    }

    fun updateReadingProgress() {
        val bookView = this.mBookView ?: return
        val flow = bookView.getFlow()
        if (flow == 1 || (flow == 2 && this.mUseBookWidePages)) {
            var page = if (this.mUseBookWidePages) bookView.getPage() else bookView.getLegacyPage()
            val pageCount = if (this.mUseBookWidePages) bookView.getPageCount() else bookView.getLegacyPageCount()
            if (page == -1) {
                page = pageCount - 1
            }
            this.mPageNumberView?.text = getString(R.string.page_number_label, page + 1, pageCount)
            this.mPageSeekView?.max = pageCount - 1
            this.mPageSeekView?.progress = page
        } else {
            val iRound = (bookView.getScrollPosition() * 100.0f).toInt()
            this.mPageNumberView?.text = getString(R.string.percent_number_label, iRound)
            this.mPageSeekView?.max = 100
            this.mPageSeekView?.progress = iRound
        }
        val paperPage = bookView.getPaperPage()
        if (paperPage != -1) {
            this.mPaperPageNumberView?.visibility = View.VISIBLE
            this.mPaperPageNumberView?.text = getString(R.string.paper_page_number_label, paperPage)
        } else {
            this.mPaperPageNumberView?.visibility = View.GONE
        }
    }

    fun updateBookmarkStatus() {
        val bookmarkManager = this.mBookmarkManager ?: return
        this.mBookmarkHere = bookmarkManager.findBookmark(this.mBookId, this.mBookmarkMatcher) != BookmarkManager.NOT_FOUND
        invalidateOptionsMenu()
    }

    override fun onSearchBack() {
        hideSearchUi()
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
        val readerSearchResultsAdapter = ReaderSearchResultsAdapter(this)
        readerSearchResultsAdapter.setOnClickListener(this)
        this.mSearchResultsView?.adapter = readerSearchResultsAdapter
        this.mSearchProvider?.startSearch(str, this)
        this.mSearchHistoryManager?.submitQuery(str)
        hideRecentSearches()
    }

    override fun onSearchFinished(list: List<SearchResult>) {
        if (this.mSearchUiVisible) {
            (this.mSearchResultsView?.adapter as? ReaderSearchResultsAdapter)?.finished(list)
        }
    }

    override fun onSearchClearHistoryClicked() {
        if (this.mSearchHistoryManager?.clearHistory() == true) {
            this.mRecentSearchesAdapter?.setQueries(Collections.emptyList())
            this.mRecentSearchesAdapter?.notifyDataSetChanged()
        }
    }

    override fun onSearchResultClick(searchResult: SearchResult) {
        hideSearchUi()
        pushBackStack()
        this.mBookView?.jumpToSearchResult(searchResult)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, intent: Intent?) {
        super.onActivityResult(requestCode, resultCode, intent)
        if (requestCode != REQUEST_SEARCH_VOICE || resultCode != RESULT_OK) return
        val stringArrayListExtra = intent?.getStringArrayListExtra("android.speech.extra.RESULTS")
        if (!stringArrayListExtra.isNullOrEmpty()) {
            this.mSearchBarView?.setQueryAndSubmit(stringArrayListExtra[0])
        }
    }

    fun handleExternalUrl(str: String) {
        val uri = Uri.parse(str)
        val scheme = uri.scheme
        if (!("http".equals(scheme, ignoreCase = true) || "https".equals(scheme, ignoreCase = true))) {
            handleUnknownExternalUrl(uri)
        } else if (this.mPrefs?.getBoolean("warn_external_links", true) == true) {
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.book_external_link_warning_title, uri.host ?: ""))
                .setMessage(R.string.book_external_link_warning_message)
                .setNegativeButton(R.string.book_external_link_warning_cancel, null as DialogInterface.OnClickListener?)
                .setPositiveButton(R.string.book_external_link_warning_open) { _, _ ->
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                }
                .show()
        } else {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        }
    }

    private fun handleUnknownExternalUrl(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (unused: ActivityNotFoundException) {
            AlertDialog.Builder(this)
                .setMessage(getString(R.string.book_external_link_no_app, uri.toString()))
                .setPositiveButton(R.string.book_external_link_no_app_ok, null as DialogInterface.OnClickListener?)
                .show()
        }
    }

    private fun initSelectionToolbarView() {
        val selectionToolbarView = SelectionToolbarView(this)
        this.mSelectionToolbarView = selectionToolbarView
        val viewGroup = findViewById<ViewGroup>(R.id.selection_toolbar_layout)
        selectionToolbarView.visibility = View.INVISIBLE
        viewGroup.addView(selectionToolbarView)
        this.mAnnotationController?.setSelectionToolbarView(selectionToolbarView)
    }

    override fun onProStateChanged() {
        super.onProStateChanged()
        this.mDisplaySettingsFragment?.onProStateChanged()
        this.mSelectionToolbarView?.onProStateChanged()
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

    override fun attachBaseContext(context: Context) {
        val themeManager = ThemeManager.getInstance(context)
        this.mThemeManager = themeManager
        val theme = themeManager.theme
        this.mTheme = theme
        if (USE_LOCAL_NIGHT_MODE) {
            delegate.setLocalNightMode(if (theme?.darkChrome == true) 2 else -100)
        }
        super.attachBaseContext(context)
    }

    private class BackStackEntry : Serializable {
        var position: String? = null
    }

    private class BackStackTransport : Serializable {
        var entries: Stack<BackStackEntry>? = null
    }

    private inner class AnonymousClass6 : BookView.Callbacks() {
        override fun onReadingProgressChanged() {
            val annotationController = this@ReaderActivity.mAnnotationController
            val bookView = this@ReaderActivity.mBookView
            if (annotationController?.isBusy() == true && bookView?.getFlow() == 1) {
                annotationController.cancelMaybe()
            }
            if (this@ReaderActivity.mChromeVisible) {
                this@ReaderActivity.updateReadingProgress()
                if (bookView?.getFlow() == 1) {
                    this@ReaderActivity.updateBookmarkStatus()
                } else {
                    if (this@ReaderActivity.mBookmarkStatusUpdatePending) {
                        return
                    }
                    this@ReaderActivity.mHandler?.postDelayed(this@ReaderActivity.mUpdateBookmarkStatusRunnable, UPDATE_BOOKMARK_STATUS_SCROLLING_THRESHOLD)
                    this@ReaderActivity.mBookmarkStatusUpdatePending = true
                }
            }
        }

        override fun onPositionTouched() {
            this@ReaderActivity.mPositionTouched = true
        }

        override fun onTocEntryChanged(tocEntry: TocEntry?) {
            this@ReaderActivity.updateTocEntry(tocEntry)
        }

        override fun onInitDone() {
            this@ReaderActivity.mAnnotationController?.initRenderer()
        }

        override fun onLoadStart(z: Boolean) {
            this@ReaderActivity.mIsLoading = true
            this@ReaderActivity.mLoadStartTime = System.currentTimeMillis()
            this@ReaderActivity.mLoadingView?.animate()?.cancel()
            this@ReaderActivity.mBookView?.animate()?.cancel()
            this@ReaderActivity.mLoadingView?.alpha = 1.0f
            this@ReaderActivity.mBookView?.visibility = View.INVISIBLE
            this@ReaderActivity.mLoadingView?.visibility = View.VISIBLE
            this@ReaderActivity.mShowcasedImageView?.visibility = View.GONE
            val footNotePopup = this@ReaderActivity.mFootNotePopupView
            if (footNotePopup?.visibility == View.VISIBLE) {
                this@ReaderActivity.mOverlay?.visibility = View.GONE
                this@ReaderActivity.mOverlayVisible = false
                footNotePopup.visibility = View.GONE
                this@ReaderActivity.preloadNextFootNoteView()
            }
        }

        override fun onLoadDone() {
            this@ReaderActivity.updateReadingProgress()
            val bookView = this@ReaderActivity.mBookView
            val loadingView = this@ReaderActivity.mLoadingView
            if (bookView != null) {
                bookView.visibility = View.VISIBLE
                bookView.alpha = 0.0f
            }
            loadingView?.animate()?.alpha(0.0f)?.setDuration(80L)?.setInterpolator(FastOutLinearInInterpolator())?.withEndAction {
                loadingView.visibility = View.GONE
                loadingView.alpha = 1.0f
                bookView?.animate()?.alpha(1.0f)?.setDuration(300L)?.setInterpolator(LinearOutSlowInInterpolator())
            }
            this@ReaderActivity.mIsLoading = false
            if (!this@ReaderActivity.mUserTrackingPage) {
                this@ReaderActivity.setChromeVisible(false)
            }
            Log.d(TAG, "Load done: " + ((System.currentTimeMillis() - this@ReaderActivity.mLoadStartTime) / 1000.0f) + "s")
        }

        override fun onLoadFailed() {
            this@ReaderActivity.showBookFailedToLoadDialog()
        }

        override fun onScroll() {
            this@ReaderActivity.mAnnotationController?.notifyScroll()
        }

        override fun showFootNote(str: String, str2: String, i: Int, i2: Int) {
            if (this@ReaderActivity.mFootNoteWebView == null) {
                this@ReaderActivity.preloadNextFootNoteView()
            }
            this@ReaderActivity.setChromeVisible(false)
            this@ReaderActivity.mAnnotationController?.cancel()
            this@ReaderActivity.mHandler?.removeCallbacks(this@ReaderActivity.mPreloadNextFootNoteRunnable)
            this@ReaderActivity.mFootNoteTitle?.text = str
            val footNoteCard = this@ReaderActivity.mFootNotePopupView?.findViewById<CardView>(R.id.footNoteCard)
            val theme = this@ReaderActivity.mTheme
            footNoteCard?.setCardBackgroundColor(if (theme != null) theme.backgroundColor or ViewCompat.MEASURED_STATE_MASK else -1)
            val textColor = if (theme != null) theme.textColor or ViewCompat.MEASURED_STATE_MASK else ContextCompat.getColor(this@ReaderActivity, R.color.black_high)
            this@ReaderActivity.mFootNoteTitle?.setTextColor(textColor)
            this@ReaderActivity.mFootNoteWebView?.load(str2)
            this@ReaderActivity.mFootNoteWebView?.settings?.textZoom = this@ReaderActivity.mPrefs?.getInt("textSize", 100) ?: 100
            this@ReaderActivity.mHandler?.postDelayed({
                val footNotePopup = this@ReaderActivity.mFootNotePopupView ?: return@postDelayed
                val bookContainer = this@ReaderActivity.mBookView ?: return@postDelayed
                this@ReaderActivity.showOverlay()
                val isBottomHalf = i2 > bookContainer.height / 2
                val layoutParams = footNotePopup.layoutParams as RelativeLayout.LayoutParams
                layoutParams.leftMargin = Math.max(0, Math.min(bookContainer.width - footNotePopup.width, i - (footNotePopup.width / 2)))
                if (isBottomHalf) {
                    layoutParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
                    layoutParams.bottomMargin = bookContainer.height - i2
                    layoutParams.topMargin = 0
                } else {
                    layoutParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, 0)
                    layoutParams.topMargin = i2
                    layoutParams.bottomMargin = 0
                }
                footNotePopup.layoutParams = layoutParams
                footNotePopup.alpha = 0.0f
                footNotePopup.scaleX = 1.0f
                footNotePopup.scaleY = 1.0f
                footNotePopup.translationY = Utils.dpToPx(this@ReaderActivity, if (isBottomHalf) 50 else -50).toFloat()
                footNotePopup.animate().alpha(1.0f).translationY(0.0f).setListener(null).setInterpolator(LinearOutSlowInInterpolator()).setDuration(225L)
                footNotePopup.visibility = View.VISIBLE
            }, 100L)
        }

        override fun onPagePress(i: Int, i2: Int) {
            val annotationController = this@ReaderActivity.mAnnotationController
            if (annotationController?.isBusy() == true) {
                annotationController.cancel()
                return
            }
            val bookView = this@ReaderActivity.mBookView
            val prefs = this@ReaderActivity.mPrefs
            if (bookView?.getFlow() == 1 && !this@ReaderActivity.mIsLoading && prefs?.getBoolean("tap_pagination", false) == true) {
                val currentTimeMillis = System.currentTimeMillis()
                if (currentTimeMillis - this@ReaderActivity.mLastPageChangeRepeat < PAGE_REPEAT_MIN_INTERVAL) {
                    return
                }
                this@ReaderActivity.mLastPageChangeRepeat = currentTimeMillis
                val widthRatio = i.toFloat() / bookView.width.toFloat()
                if (widthRatio <= 0.3f) {
                    this@ReaderActivity.advancePage(-1)
                    return
                } else if (widthRatio >= 0.7f) {
                    this@ReaderActivity.advancePage(1)
                    return
                }
            }
            this@ReaderActivity.setChromeVisible(!this@ReaderActivity.mChromeVisible)
        }

        override fun showPicture(bitmap: Bitmap, i: Int, i2: Int, i3: Int, i4: Int) {
            PhotoActivity.sPhotoCarry = bitmap
            val intent = Intent(this@ReaderActivity, PhotoActivity::class.java)
            val showcasedImage = this@ReaderActivity.mShowcasedImageView
            if (Build.VERSION.SDK_INT >= 21 && showcasedImage != null) {
                showcasedImage.setImageBitmap(bitmap)
                showcasedImage.scaleType = ImageView.ScaleType.FIT_CENTER
                showcasedImage.visibility = View.VISIBLE
                showcasedImage.translationX = i.toFloat()
                showcasedImage.translationY = i2.toFloat()
                val layoutParams = showcasedImage.layoutParams
                layoutParams.width = i3
                layoutParams.height = i4
                showcasedImage.layoutParams = layoutParams
                showcasedImage.parent.requestLayout()
                this@ReaderActivity.mHandler?.post {
                    this@ReaderActivity.startActivity(
                        intent,
                        ActivityOptions.makeSceneTransitionAnimation(this@ReaderActivity, showcasedImage, "showcased_image").toBundle()
                    )
                }
            } else if (showcasedImage != null) {
                this@ReaderActivity.mBookView?.restorePictureShowcase(null)
                this@ReaderActivity.startActivity(
                    intent,
                    ActivityOptions.makeScaleUpAnimation(showcasedImage, i, i2, i3, i4).toBundle()
                )
            }
            this@ReaderActivity.mPhotoLaunching = true
        }

        override fun loadExternalUrl(str: String) {
            this@ReaderActivity.handleExternalUrl(str)
        }

        override fun pushBackStack() {
            this@ReaderActivity.pushBackStack()
        }

        override fun onFeaturesChanged() {
            this@ReaderActivity.updateFeaturesForBookView()
        }
    }

    private class BookLoadTask(private val mFilePath: String) : AsyncHelper.Task<BookLoadResult>() {
        override fun run(): BookLoadResult {
            val bookLoadResult = BookLoadResult()
            try {
                bookLoadResult.book = Book.create(this.mFilePath)
            } catch (e: BookLoadException) {
                e.printStackTrace()
                bookLoadResult.exception = e
            }
            return bookLoadResult
        }
    }

    class BookLoadResult internal constructor() {
        var book: Book? = null
        var exception: BookLoadException? = null
    }
}
