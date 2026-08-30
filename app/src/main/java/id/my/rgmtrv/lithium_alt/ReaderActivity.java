package id.my.rgmtrv.lithium_alt;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.content.ActivityNotFoundException;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import androidx.preference.PreferenceManager;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewPropertyAnimator;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.interpolator.view.animation.FastOutLinearInInterpolator;
import androidx.interpolator.view.animation.FastOutSlowInInterpolator;
import androidx.interpolator.view.animation.LinearOutSlowInInterpolator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import id.my.rgmtrv.lithium_alt.annotations.AnnotationController;
import id.my.rgmtrv.lithium_alt.annotations.SelectionToolbarView;
import id.my.rgmtrv.lithium_alt.backup.BackupEvents;
import id.my.rgmtrv.lithium_alt.book.Book;
import id.my.rgmtrv.lithium_alt.book.EPubBook;
import id.my.rgmtrv.lithium_alt.book.SearchProvider;
import id.my.rgmtrv.lithium_alt.book.SearchResult;
import id.my.rgmtrv.lithium_alt.book.TocEntry;
import id.my.rgmtrv.lithium_alt.content.BookView;
import id.my.rgmtrv.lithium_alt.content.EPubBookView;
import id.my.rgmtrv.lithium_alt.content.FootNoteWebView;
import id.my.rgmtrv.lithium_alt.db.BooksTable;
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider;
import id.my.rgmtrv.lithium_alt.exceptions.BookLoadException;
import id.my.rgmtrv.lithium_alt.exceptions.BookNotFoundException;
import id.my.rgmtrv.lithium_alt.fonts.Font;
import id.my.rgmtrv.lithium_alt.fonts.Fonts;
import id.my.rgmtrv.lithium_alt.model.BookmarkManager;
import id.my.rgmtrv.lithium_alt.model.SearchHistoryManager;
import id.my.rgmtrv.lithium_alt.sync.SyncUtils;
import id.my.rgmtrv.lithium_alt.themes.AppThemeManager;
import id.my.rgmtrv.lithium_alt.themes.Theme;
import id.my.rgmtrv.lithium_alt.themes.ThemeManager;
import id.my.rgmtrv.lithium_alt.ui.RecentSearchesAdapter;
import id.my.rgmtrv.lithium_alt.util.AnimationUtils;
import id.my.rgmtrv.lithium_alt.util.AsyncHelper;
import id.my.rgmtrv.lithium_alt.util.HtmlCompat;
import id.my.rgmtrv.lithium_alt.util.ThemeUtils;
import id.my.rgmtrv.lithium_alt.util.Utils;
import id.my.rgmtrv.lithium_alt.widget.DisplayCutoutFrameLayout;
import id.my.rgmtrv.lithium_alt.widget.ScrimInsetsFrameLayout;
import id.my.rgmtrv.lithium_alt.widget.SearchBarView;
import id.my.rgmtrv.lithium_alt.widget.SystemBarsFrame;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Stack;

public class ReaderActivity extends BaseActivity implements View.OnClickListener, ReaderDrawerFragment.Listener, SeekBar.OnSeekBarChangeListener, View.OnSystemUiVisibilityChangeListener, SearchBarView.SearchBarListener, ReaderSearchResultsAdapter.OnClickListener, AdapterView.OnItemClickListener, BackupEvents.Observer, SearchProvider.Callbacks {
    private static final int CHROME_HIDE_DELAY = 4000;
    private static final int CHROME_HIDE_DELAY_SEEK = 2000;
    public static final String EXTRA_BOOK_ID = "book_id";
    public static final String EXTRA_LAUNCH_SOURCE = "source";
    public static final String LAUNCH_SOURCE_APP_SHORTCUT = "app_shortcut";
    public static final String LAUNCH_SOURCE_INTENT = "intent";
    public static final String LAUNCH_SOURCE_WIDGET_SHORTCUT = "widget_shortcut";
    private static final long PAGE_REPEAT_MIN_INTERVAL = 200;
    private static final int REQUEST_SEARCH_VOICE = 1;
    private static final String STATE_BACK_STACK = "back_stack";
    private static final String STATE_DISPLAY_SETTINGS_OPEN = "display_settings_open";
    private static final String TAG = "ReaderActivity";
    private static final long UPDATE_BOOKMARK_STATUS_SCROLLING_THRESHOLD = 150;
    private static final boolean USE_LOCAL_NIGHT_MODE;
    private AnnotationController mAnnotationController;
    private Stack<BackStackEntry> mBackStack;
    private boolean mBackupWasRestored;
    private Book mBook;
    private int mBookColor;
    private DisplayCutoutFrameLayout mBookContainerView;
    private long mBookId;
    private String mBookTitle;
    private BookView mBookView;
    private boolean mBookmarkHere;
    private BookmarkManager mBookmarkManager;
    private boolean mBookmarkStatusUpdatePending;
    private TextView mChapterNameView;
    private boolean mChromeLocked;
    private boolean mChromeVisible;
    private boolean mDisableDrawerGesture;
    private DisplaySettingsFragment mDisplaySettingsFragment;
    private View mDisplaySettingsView;
    private boolean mDisplaySettingsVisible;
    private ReaderDrawerFragment mDrawer;
    private DrawerLayout mDrawerLayout;
    private View mFootNotePopupView;
    private TextView mFootNoteTitle;
    private float mFootNoteTitleDefaultSize;
    private FootNoteWebView mFootNoteWebView;
    private LinearLayout mFootNoteWebViewContainer;
    private Handler mHandler;
    private boolean mIsLoading;
    private long mLastPageChangeRepeat;
    private long mLoadStartTime;
    private ProgressBar mLoadingView;
    private LinearLayout mNavBarView;
    private View mOverlay;
    private boolean mOverlayVisible;
    private TextView mPageNumberView;
    private SeekBar mPageSeekView;
    private TextView mPaperPageNumberView;
    private Runnable mPendingDisplaySettingsFragmentUpdate;
    private boolean mPhotoLaunching;
    private boolean mPositionTouched;
    private SharedPreferences mPrefs;
    private RecentSearchesAdapter mRecentSearchesAdapter;
    private ListView mRecentSearchesListView;
    private SearchBarView mSearchBarView;
    private SearchHistoryManager mSearchHistoryManager;
    private SearchProvider mSearchProvider;
    private RecyclerView mSearchResultsView;
    private View mSearchUiView;
    private boolean mSearchUiVisible;
    private BackStackEntry mSeekBackEntry;
    private SelectionToolbarView mSelectionToolbarView;
    private ImageView mShowcasedImageView;
    private int mStatusBarColor;
    private Theme mTheme;
    private ThemeManager mThemeManager;
    private TocEntry mTocEntry;
    private SystemBarsFrame mToolbarContainer;
    private boolean mUseBookWidePages;
    private boolean mUserTrackingPage;
    private boolean mFullscreenEnabled = true;
    private Runnable mPreloadNextFootNoteRunnable = new Runnable() { 
        @Override // java.lang.Runnable
        public final void run() {
            preloadNextFootNoteView();
        }
    };
    private Runnable mHideChromeRunnable = new Runnable() { 
        @Override // java.lang.Runnable
        public final void run() {
            lambda$new$0$ReaderActivity();
        }
    };
    private Runnable mUpdateBookmarkStatusRunnable = new Runnable() { 
        @Override // java.lang.Runnable
        public void run() {
            ReaderActivity.this.updateBookmarkStatus();
            ReaderActivity.this.mBookmarkStatusUpdatePending = false;
        }
    };
    private AsyncHelper mAsync = new AsyncHelper();
    private BookView.Callbacks mCallbacks = new AnonymousClass6();
    private DisplaySettingsFragment.OnSettingChangedListener mDisplaySettingListener = new DisplaySettingsFragment.OnSettingChangedListener() { 
        @Override // id.my.rgmtrv.lithium_alt.DisplaySettingsFragment.OnSettingChangedListener
        public void onTextSizeChanged(int i) {
            if (ReaderActivity.this.mBookView != null) {
                ReaderActivity.this.mBookView.setTextSize(i);
            }
            ReaderActivity.this.mFootNoteTitle.setTextSize(0, ReaderActivity.this.mFootNoteTitleDefaultSize * (i / 100.0f));
        }

        @Override // id.my.rgmtrv.lithium_alt.DisplaySettingsFragment.OnSettingChangedListener
        public void onMarginChanged(int i) {
            if (ReaderActivity.this.mBookView != null) {
                ReaderActivity.this.mBookView.setMargin(i);
            }
        }

        @Override // id.my.rgmtrv.lithium_alt.DisplaySettingsFragment.OnSettingChangedListener
        public void onFontChanged(Font font) {
            if (ReaderActivity.this.mBookView != null) {
                ReaderActivity.this.mBookView.setFont(font);
            }
        }

        @Override // id.my.rgmtrv.lithium_alt.DisplaySettingsFragment.OnSettingChangedListener
        public void onLineSpacingChanged(float f) {
            if (ReaderActivity.this.mBookView != null) {
                ReaderActivity.this.mBookView.setLineSpacing(f);
            }
        }

        @Override // id.my.rgmtrv.lithium_alt.DisplaySettingsFragment.OnSettingChangedListener
        public void onTextAlignChanged(int i) {
            if (ReaderActivity.this.mBookView != null) {
                ReaderActivity.this.mBookView.setTextAlign(i);
            }
        }

        @Override // id.my.rgmtrv.lithium_alt.DisplaySettingsFragment.OnSettingChangedListener
        public void onBrightnessChanged() {
            ReaderActivity.this.updateScreenSettings();
        }

        @Override // id.my.rgmtrv.lithium_alt.DisplaySettingsFragment.OnSettingChangedListener
        public void onBrightnessPreview(float f) {
            ReaderActivity.this.setScreenBrightness(f, false);
        }

        @Override // id.my.rgmtrv.lithium_alt.DisplaySettingsFragment.OnSettingChangedListener
        public void onThemeChanged() {
            ReaderActivity readerActivity = ReaderActivity.this;
            readerActivity.mTheme = readerActivity.mThemeManager.getTheme();
            ReaderActivity readerActivity2 = ReaderActivity.this;
            readerActivity2.setTheme(readerActivity2.mTheme);
            if (ReaderActivity.USE_LOCAL_NIGHT_MODE) {
                ReaderActivity.this.getDelegate().setLocalNightMode(ReaderActivity.this.mTheme != null && ReaderActivity.this.mTheme.darkChrome ? 2 : -100);
            }
        }

        @Override // id.my.rgmtrv.lithium_alt.DisplaySettingsFragment.OnSettingChangedListener
        public void onFlowStyleChanged(String str) {
            if (ReaderActivity.this.mBookView == null) {
            }
            str.hashCode();
            switch (str) {
                case "scrolled":
                    ReaderActivity.this.mBookView.setPreferredFlow(2);
                    break;
                case "auto":
                    ReaderActivity.this.mBookView.setPreferredFlow(0);
                    break;
                case "paged":
                    ReaderActivity.this.mBookView.setPreferredFlow(1);
                    break;
            }
        }
    };
    private BookmarkManager.BookmarkMatcher mBookmarkMatcher = new BookmarkManager.BookmarkMatcher() { 
        @Override // id.my.rgmtrv.lithium_alt.model.BookmarkManager.BookmarkMatcher
        public boolean matches(String str) {
            return ReaderActivity.this.mBookView.isAtPosition(str);
        }
    };

    @Override // id.my.rgmtrv.lithium_alt.widget.SearchBarView.SearchBarListener
    public void onSearchQueryChanged(String str) {
    }

    static {
        USE_LOCAL_NIGHT_MODE = Build.VERSION.SDK_INT > 16;
    }

    public  void lambda$new$0$ReaderActivity() {
        setChromeVisible(false);
    }

    @Override // id.my.rgmtrv.lithium_alt.BaseActivity, androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        if (checkCriticalPermissions()) {
            setContentView(R.layout.activity_reader);
            setNoWindowBackground();
            setUseScreenSettings(true);
            setDisplayUpButton(true);
            SharedPreferences defaultSharedPreferences = PreferenceManager.getDefaultSharedPreferences(this);
            this.mPrefs = defaultSharedPreferences;
            this.mFullscreenEnabled = defaultSharedPreferences.getBoolean("fullscreen", true) && Build.VERSION.SDK_INT >= 19;
            this.mUseBookWidePages = this.mPrefs.getBoolean("book_wide_pages", true);
            DrawerLayout drawerLayout = (DrawerLayout) findViewById(R.id.drawer_layout);
            this.mDrawerLayout = drawerLayout;
            drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() { 
                @Override // androidx.drawerlayout.widget.DrawerLayout.SimpleDrawerListener, androidx.drawerlayout.widget.DrawerLayout.DrawerListener
                public void onDrawerSlide(View view, float f) {
                    super.onDrawerSlide(view, f);
                    if (ReaderActivity.this.mFullscreenEnabled) {
                        if (f > 0.0f) {
                            ReaderActivity.this.setChromeLocked(true);
                        } else {
                            ReaderActivity.this.setChromeLocked(false);
                        }
                    }
                }

                @Override // androidx.drawerlayout.widget.DrawerLayout.SimpleDrawerListener, androidx.drawerlayout.widget.DrawerLayout.DrawerListener
                public void onDrawerClosed(View view) {
                    super.onDrawerClosed(view);
                    ReaderActivity.this.mDrawerLayout.setDrawerLockMode(ReaderActivity.this.mDisableDrawerGesture ? 1 : 0);
                }
            });
            this.mDrawerLayout.setSystemUiVisibility(1792);
            Window window = getWindow();
            if (this.mFullscreenEnabled) {
                this.mDrawerLayout.setOnSystemUiVisibilityChangeListener(this);
                if (Build.VERSION.SDK_INT >= 28) {
                    WindowManager.LayoutParams attributes = window.getAttributes();
                    attributes.layoutInDisplayCutoutMode = 1;
                    window.setAttributes(attributes);
                }
            } else {
                findViewById(R.id.content_frame).setFitsSystemWindows(true);
                findViewById(R.id.content_high_frame).setFitsSystemWindows(true);
            }
            if (Build.VERSION.SDK_INT >= 21) {
                window.setNavigationBarColor(0);
            }
            if (Build.VERSION.SDK_INT >= 27) {
                View decorView = window.getDecorView();
                decorView.setSystemUiVisibility(decorView.getSystemUiVisibility() & (-17));
            }
            if (Build.VERSION.SDK_INT >= 29) {
                window.setStatusBarContrastEnforced(false);
                window.setNavigationBarContrastEnforced(false);
            }
            if (!this.mFullscreenEnabled) {
                this.mDrawerLayout.setStatusBarBackgroundColor(ViewCompat.MEASURED_STATE_MASK);
            }
            ReaderDrawerFragment readerDrawerFragment = (ReaderDrawerFragment) getSupportFragmentManager().findFragmentById(R.id.drawer);
            this.mDrawer = readerDrawerFragment;
            readerDrawerFragment.setListener(this);
            this.mToolbarContainer = (SystemBarsFrame) findViewById(R.id.toolbar_container);
            int color = ContextCompat.getColor(this, R.color.app_primary_dark);
            this.mStatusBarColor = color;
            this.mToolbarContainer.setSystemBarsBackgroundColor(color);
            DisplayCutoutFrameLayout displayCutoutFrameLayout = (DisplayCutoutFrameLayout) findViewById(R.id.book_container);
            this.mBookContainerView = displayCutoutFrameLayout;
            displayCutoutFrameLayout.setInsetCutout(this.mFullscreenEnabled ? 2 : 0);
            ((DisplayCutoutFrameLayout) findViewById(R.id.content_high_cutout_frame)).setInsetCutout(this.mFullscreenEnabled ? 1 : 0);
            View viewFindViewById = findViewById(R.id.overlay);
            this.mOverlay = viewFindViewById;
            viewFindViewById.setVisibility(8);
            this.mOverlay.setOnClickListener(this);
            this.mOverlay.setSoundEffectsEnabled(false);
            ViewCompat.setTranslationZ(findViewById(R.id.selection_toolbar_layout), 100.0f);
            ViewCompat.setTranslationZ(findViewById(R.id.popup_layout), 100.0f);
            View viewFindViewById2 = findViewById(R.id.search_ui);
            this.mSearchUiView = viewFindViewById2;
            viewFindViewById2.setVisibility(4);
            ViewCompat.setTranslationZ(this.mSearchUiView, 100.0f);
            SearchBarView searchBarView = (SearchBarView) findViewById(R.id.search_bar);
            this.mSearchBarView = searchBarView;
            searchBarView.setListener(this);
            ViewCompat.setElevation(this.mSearchBarView, Utils.dpToPx(this, 4));
            RecyclerView recyclerView = (RecyclerView) findViewById(R.id.search_results);
            this.mSearchResultsView = recyclerView;
            recyclerView.setHasFixedSize(true);
            this.mSearchResultsView.setLayoutManager(new LinearLayoutManager(this, 1, false));
            ListView listView = (ListView) findViewById(R.id.recent_searches);
            this.mRecentSearchesListView = listView;
            listView.setOnItemClickListener(this);
            RecentSearchesAdapter recentSearchesAdapter = new RecentSearchesAdapter(this);
            this.mRecentSearchesAdapter = recentSearchesAdapter;
            this.mRecentSearchesListView.setAdapter((ListAdapter) recentSearchesAdapter);
            this.mSearchHistoryManager = new SearchHistoryManager(DatabaseProvider.getDatabase(this), "book");
            View viewFindViewById3 = findViewById(R.id.footNotePopup);
            this.mFootNotePopupView = viewFindViewById3;
            viewFindViewById3.setVisibility(4);
            TextView textView = (TextView) findViewById(R.id.footNoteTitle);
            this.mFootNoteTitle = textView;
            this.mFootNoteTitleDefaultSize = textView.getTextSize();
            this.mFootNoteWebViewContainer = (LinearLayout) findViewById(R.id.footNoteWebViewContainer);
            ProgressBar progressBar = (ProgressBar) findViewById(R.id.loading);
            this.mLoadingView = progressBar;
            progressBar.setVisibility(0);
            LinearLayout linearLayout = (LinearLayout) findViewById(R.id.navBar);
            this.mNavBarView = linearLayout;
            linearLayout.setVisibility(4);
            ViewCompat.setElevation(this.mNavBarView, Utils.dpToPx(this, 10));
            this.mChapterNameView = (TextView) findViewById(R.id.chapterName);
            this.mPageNumberView = (TextView) findViewById(R.id.pageNumber);
            this.mPaperPageNumberView = (TextView) findViewById(R.id.paperPageNumber);
            SeekBar seekBar = (SeekBar) findViewById(R.id.pageSeek);
            this.mPageSeekView = seekBar;
            seekBar.setOnSeekBarChangeListener(this);
            this.mShowcasedImageView = (ImageView) findViewById(R.id.showcasedImage);
            View viewFindViewById4 = findViewById(R.id.displaySettingsDropView);
            this.mDisplaySettingsView = viewFindViewById4;
            viewFindViewById4.setVisibility(4);
            DisplaySettingsFragment displaySettingsFragment = (DisplaySettingsFragment) getSupportFragmentManager().findFragmentById(R.id.displaySettingsDropView);
            this.mDisplaySettingsFragment = displaySettingsFragment;
            if (displaySettingsFragment != null) {
                displaySettingsFragment.setOnSettingChangedListener(this.mDisplaySettingListener);
            }
            final ScrimInsetsFrameLayout scrimInsetsFrameLayout = (ScrimInsetsFrameLayout) findViewById(R.id.drawer_scrim);
            final int i = ((ViewGroup.MarginLayoutParams) this.mDisplaySettingsView.getLayoutParams()).topMargin;
            final int i2 = ((ViewGroup.MarginLayoutParams) this.mDisplaySettingsView.getLayoutParams()).rightMargin;
            scrimInsetsFrameLayout.setOnInsetsCallback(new ScrimInsetsFrameLayout.OnInsetsCallback() { 
                @Override // id.my.rgmtrv.lithium_alt.widget.ScrimInsetsFrameLayout.OnInsetsCallback
                public final void onInsetsChanged(Rect rect) {
                    lambda$onCreate$1$ReaderActivity(scrimInsetsFrameLayout, i, i2, rect);
                }
            });
            Handler handler = new Handler();
            this.mHandler = handler;
            handler.postDelayed(this.mPreloadNextFootNoteRunnable, 100L);
            this.mBookId = getIntent().getLongExtra("book_id", -1L);
            SQLiteDatabase database = DatabaseProvider.getDatabase(this);
            AnnotationController annotationController = new AnnotationController(this, database, this.mBookId);
            this.mAnnotationController = annotationController;
            annotationController.setListener(new AnnotationController.AnnotationListener() { 
                @Override // id.my.rgmtrv.lithium_alt.annotations.AnnotationController.AnnotationListener
                public final void onAnnotationsChanged() {
                    lambda$onCreate$2$ReaderActivity();
                }
            });
            setTheme(this.mTheme);
            this.mBookmarkManager = new BookmarkManager(database);
            this.mChromeVisible = true;
            if (bundle != null) {
                restoreSavedInstanceState(bundle);
            } else {
                this.mBackStack = new Stack<>();
            }
            Cursor cursorQuery = database.query(BooksTable.TABLE_NAME, new String[]{BooksTable.COLUMN_TITLE, "file_path", BooksTable.COLUMN_CURRENT_POSITION, BooksTable.COLUMN_COVER_BACKGROUND, "hidden"}, "_id=?", new String[]{String.valueOf(this.mBookId)}, null, null, null);
            if (cursorQuery.moveToFirst()) {
                this.mBookTitle = cursorQuery.getString(0);
                String string = cursorQuery.getString(1);
                final String string2 = cursorQuery.getString(2);
                if (cursorQuery.getInt(4) > 0) {
                    cursorQuery.close();
                    finish();
                    return;
                }
                setTitle(this.mBookTitle);
                int i3 = cursorQuery.getInt(3);
                if (i3 != 0) {
                    this.mBookColor = i3;
                } else {
                    this.mBookColor = -1;
                }
                applyChromeColor();
                this.mAsync.run(new BookLoadTask(string), new AsyncHelper.OnDone() { 
                    @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.OnDone
                    public final void onTaskDone(Object obj) {
                        lambda$onCreate$3$ReaderActivity((ReaderActivity.BookLoadResult) obj, string2);
                    }
                });
                cursorQuery.close();
                if (bundle == null) {
                    App.reportAppShortcutUsed(this, "book_" + this.mBookId);
                }
                BackupEvents.addObserver(this);
                return;
            }
            showNoSuchBookDialog();
            cursorQuery.close();
        }
    }

    public  void lambda$onCreate$1$ReaderActivity(ScrimInsetsFrameLayout scrimInsetsFrameLayout, int i, int i2, Rect rect) {
        if (ViewCompat.getLayoutDirection(this.mDrawerLayout) == 0) {
            rect.left = 0;
        } else {
            rect.right = 0;
        }
        this.mDrawer.setInset(rect.top, rect.bottom);
        scrimInsetsFrameLayout.setPadding(0, 0, rect.right, 0);
        ViewGroup.MarginLayoutParams marginLayoutParams = (ViewGroup.MarginLayoutParams) this.mDisplaySettingsView.getLayoutParams();
        marginLayoutParams.topMargin = i + rect.top;
        marginLayoutParams.rightMargin = i2 + rect.right;
        this.mDisplaySettingsView.setLayoutParams(marginLayoutParams);
    }

    public  void lambda$onCreate$2$ReaderActivity() {
        this.mDrawer.updateAnnotations();
    }

    
    
    public void lambda$onCreate$3$ReaderActivity(BookLoadResult bookLoadResult, String str) {
        if (bookLoadResult.exception != null) {
            if (isFinishing()) {
                return;
            }
            if (bookLoadResult.exception instanceof BookNotFoundException) {
                showBookNotFoundDialog(this.mBookTitle);
                return;
            } else {
                showBookFailedToLoadDialog();
                return;
            }
        }
        Book book = bookLoadResult.book;
        this.mBook = book;
        this.mSearchProvider = book.getSearchProvider();
        this.mDrawer.setBook(this.mBook, this.mBookId);
        supportInvalidateOptionsMenu();
        loadBookView(str);
        initSelectionToolbarView();
    }

    private void applyChromeColor() {
        int color;
        Theme theme;
        if (ThemeUtils.isInDarkMode(this) || ((theme = this.mTheme) != null && theme.darkChrome)) {
            color = ContextCompat.getColor(this, R.color.reader_dark_chrome_color);
        } else {
            color = this.mBookColor;
            if (color == -1) {
                color = ContextCompat.getColor(this, R.color.app_primary);
            }
        }
        getToolbar().setBackgroundColor(color);
        this.mNavBarView.setBackgroundColor(color);
        int iRgb = Color.rgb((int) (Color.red(color) * 0.8f), (int) (Color.green(color) * 0.8f), (int) (Color.blue(color) * 0.8f));
        this.mStatusBarColor = iRgb;
        this.mToolbarContainer.setSystemBarsBackgroundColor(iRgb);
        if (Build.VERSION.SDK_INT >= 21) {
            setTaskDescription(new ActivityManager.TaskDescription(this.mBookTitle, (Bitmap) null, color));
        }
    }

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    protected void onSaveInstanceState(Bundle bundle) {
        super.onSaveInstanceState(bundle);
        BackStackTransport backStackTransport = new BackStackTransport();
        backStackTransport.entries = this.mBackStack;
        bundle.putSerializable(STATE_BACK_STACK, backStackTransport);
        bundle.putBoolean(STATE_DISPLAY_SETTINGS_OPEN, this.mDisplaySettingsVisible);
    }

    @Override // android.app.Activity
    protected void onRestoreInstanceState(Bundle bundle) {
        super.onRestoreInstanceState(bundle);
        if (this.mDrawerLayout.isDrawerOpen(GravityCompat.END)) {
            setChromeLocked(true);
        }
    }

    private void restoreSavedInstanceState(Bundle bundle) {
        BackStackTransport backStackTransport = (BackStackTransport) bundle.getSerializable(STATE_BACK_STACK);
        if (backStackTransport != null) {
            this.mBackStack = backStackTransport.entries;
        }
        if (bundle.getBoolean(STATE_DISPLAY_SETTINGS_OPEN)) {
            this.mDisplaySettingsVisible = true;
            this.mDisplaySettingsView.setVisibility(0);
            showOverlayInstantly();
            this.mChromeVisible = false;
            this.mToolbarContainer.setAlpha(0.0f);
            setToolbarVisible(false);
        }
    }

    private void showBookNotFoundDialog(String str) {
        new AlertDialog.Builder(this).setTitle(R.string.book_not_found_error_title).setMessage(HtmlCompat.fromHtml(getString(R.string.book_not_found_error_message, new Object[]{str}))).setPositiveButton(R.string.book_not_found_ok, new DialogInterface.OnClickListener() { 
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                lambda$showBookNotFoundDialog$4$ReaderActivity(dialogInterface, i);
            }
        }).setOnCancelListener(new DialogInterface.OnCancelListener() { 
            @Override // android.content.DialogInterface.OnCancelListener
            public final void onCancel(DialogInterface dialogInterface) {
                lambda$showBookNotFoundDialog$5$ReaderActivity(dialogInterface);
            }
        }).show();
    }

    public  void lambda$showBookNotFoundDialog$4$ReaderActivity(DialogInterface dialogInterface, int i) {
        finish();
    }

    public  void lambda$showBookNotFoundDialog$5$ReaderActivity(DialogInterface dialogInterface) {
        finish();
    }

    private void showNoSuchBookDialog() {
        new AlertDialog.Builder(this).setMessage(R.string.no_such_book_error_message).setPositiveButton(R.string.no_such_book_error_ok, new DialogInterface.OnClickListener() { 
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                lambda$showNoSuchBookDialog$6$ReaderActivity(dialogInterface, i);
            }
        }).setOnCancelListener(new DialogInterface.OnCancelListener() { 
            @Override // android.content.DialogInterface.OnCancelListener
            public final void onCancel(DialogInterface dialogInterface) {
                lambda$showNoSuchBookDialog$7$ReaderActivity(dialogInterface);
            }
        }).show();
    }

    public  void lambda$showNoSuchBookDialog$6$ReaderActivity(DialogInterface dialogInterface, int i) {
        finish();
    }

    public  void lambda$showNoSuchBookDialog$7$ReaderActivity(DialogInterface dialogInterface) {
        finish();
    }

    
    public void showBookFailedToLoadDialog() {
        new AlertDialog.Builder(this).setMessage(R.string.book_failed_error_message).setNegativeButton(R.string.book_failed_report, new DialogInterface.OnClickListener() { 
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                lambda$showBookFailedToLoadDialog$8$ReaderActivity(dialogInterface, i);
            }
        }).setPositiveButton(R.string.book_failed_ok, new DialogInterface.OnClickListener() { 
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                lambda$showBookFailedToLoadDialog$9$ReaderActivity(dialogInterface, i);
            }
        }).setOnCancelListener(new DialogInterface.OnCancelListener() { 
            @Override // android.content.DialogInterface.OnCancelListener
            public final void onCancel(DialogInterface dialogInterface) {
                lambda$showBookFailedToLoadDialog$10$ReaderActivity(dialogInterface);
            }
        }).show();
    }

    public  void lambda$showBookFailedToLoadDialog$8$ReaderActivity(DialogInterface dialogInterface, int i) {
        startFeedback(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                finish();
            }
        });
    }

    public  void lambda$showBookFailedToLoadDialog$9$ReaderActivity(DialogInterface dialogInterface, int i) {
        finish();
    }

    public  void lambda$showBookFailedToLoadDialog$10$ReaderActivity(DialogInterface dialogInterface) {
        finish();
    }

    private void loadBookView(String str) {
        int i;
        if (this.mBook instanceof EPubBook) {
            EPubBookView ePubBookView = new EPubBookView(this, this.mBookId, this.mBook, this.mCallbacks);
            this.mBookView = ePubBookView;
            this.mBookContainerView.addView(ePubBookView);
            String string = this.mPrefs.getString("page_flow", AppThemeManager.VALUE_AUTO);
            string.hashCode();
            if (string.equals("scrolled")) {
                i = 2;
            } else {
                i = !string.equals("paged") ? 0 : 1;
            }
            this.mBookView.setPreferredFlow(i);
            this.mBookView.setPosition(str);
            this.mLoadStartTime = System.currentTimeMillis();
            this.mIsLoading = true;
            FootNoteWebView footNoteWebView = this.mFootNoteWebView;
            if (footNoteWebView != null) {
                ViewParent viewParent = this.mBookView;
                if (viewParent instanceof BookView.FootNoteProvider) {
                    footNoteWebView.setProvider((BookView.FootNoteProvider) viewParent);
                }
            }
            Log.d(TAG, "Begin loading book");
            return;
        }
        throw new RuntimeException("Unknown book class.");
    }

    
    public void updateFeaturesForBookView() {
        if (this.mBookView.supportsFeature(1)) {
            int i = this.mPrefs.getInt("textSize", 100);
            this.mBookView.setTextSize(i);
            this.mFootNoteTitle.setTextSize(0, this.mFootNoteTitleDefaultSize * (i / 100.0f));
        } else {
            this.mFootNoteTitle.setTextSize(0, this.mFootNoteTitleDefaultSize);
        }
        this.mBookView.setMargin(this.mPrefs.getInt("margin", getResources().getInteger(R.integer.default_margin_pc)));
        setTheme(this.mTheme);
        if (this.mBookView.supportsFeature(8)) {
            this.mBookView.setLineSpacing(this.mPrefs.getFloat("line_spacing", 1.5f));
        }
        if (this.mBookView.supportsFeature(16)) {
            this.mBookView.setTextAlign(this.mPrefs.getInt("text_align", 0));
        }
        final String language = this.mBook.getLanguage() != null ? this.mBook.getLanguage() : "en";
        List<Font> compatibleFonts = Fonts.getCompatibleFonts(language);
        final Font fontByName = Fonts.getFontByName(this.mPrefs.getString("font", null));
        if (compatibleFonts.contains(fontByName)) {
            this.mBookView.setFont(fontByName);
        }
        this.mAnnotationController.setContext(this.mBookView.getContextString(), this.mBookView.createAnnotationRenderer(this.mAnnotationController));
        Runnable runnable = new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                lambda$updateFeaturesForBookView$11$ReaderActivity(language, fontByName);
            }
        };
        if (this.mDisplaySettingsFragment != null) {
            runnable.run();
        } else {
            this.mPendingDisplaySettingsFragmentUpdate = runnable;
        }
    }

    public  void lambda$updateFeaturesForBookView$11$ReaderActivity(String str, Font font) {
        this.mDisplaySettingsFragment.setFixedLayout(this.mBookView.isFixedLayout());
        this.mDisplaySettingsFragment.setLanguage(str);
        this.mDisplaySettingsFragment.setCurrentFont(font);
        this.mDisplaySettingsFragment.setFeatures(this.mBookView.getFeatures());
    }

    @Override // android.app.Activity
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.reader, menu);
        return true;
    }

    @Override // android.app.Activity
    public boolean onPrepareOptionsMenu(Menu menu) {
        boolean z = false;
        menu.findItem(R.id.search).setVisible(this.mBook == null || this.mSearchProvider != null);
        MenuItem menuItemFindItem = menu.findItem(R.id.goto_paper_page);
        Book book = this.mBook;
        if (book != null && book.getPaperPages().size() > 0) {
            z = true;
        }
        menuItemFindItem.setVisible(z);
        MenuItem menuItemFindItem2 = menu.findItem(R.id.bookmark);
        menuItemFindItem2.setIcon(this.mBookmarkHere ? R.drawable.ic_action_remove_bookmark : R.drawable.ic_action_add_bookmark);
        menuItemFindItem2.setTitle(this.mBookmarkHere ? R.string.action_remove_bookmark : R.string.action_add_bookmark);
        return super.onPrepareOptionsMenu(menu);
    }

    @Override // id.my.rgmtrv.lithium_alt.BaseActivity, android.app.Activity
    public boolean onOptionsItemSelected(MenuItem menuItem) {
        int itemId = menuItem.getItemId();
        if (itemId == R.id.bookmark) {
            if (this.mBookView == null) {
                return true;
            }
            if (this.mBookmarkManager.findBookmark(this.mBookId, this.mBookmarkMatcher) == BookmarkManager.NOT_FOUND) {
                this.mBookmarkManager.insertBookmark(this.mBookId, this.mBookView.getPosition(), getCurrentSectionTitle().trim(), this.mBookView.getPage());
                this.mBookmarkHere = true;
            } else {
                this.mBookmarkManager.deleteBookmark(this.mBookId, this.mBookmarkMatcher);
                this.mBookmarkHere = false;
            }
            this.mDrawer.updateBookmarks();
            invalidateOptionsMenu();
            return true;
        } else if (itemId == R.id.displaySettings) {
            setDisplaySettingVisible(true);
            return true;
        } else if (itemId == R.id.goto_paper_page) {
            showPaperPageDialog();
            return true;
        } else if (itemId == R.id.search) {
            showSearchUi();
            return true;
        } else if (itemId == R.id.toc) {
            if (this.mDisableDrawerGesture) {
                this.mDrawerLayout.setDrawerLockMode(0);
            }
            this.mDrawerLayout.openDrawer(GravityCompat.END);
            return true;
        } else {
            return super.onOptionsItemSelected(menuItem);
        }
    }

    
    @Override // id.my.rgmtrv.lithium_alt.BaseActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        if (this.mBackupWasRestored) {
            recreate();
            return;
        }
        if (Build.VERSION.SDK_INT >= 19 && this.mFullscreenEnabled != this.mPrefs.getBoolean("fullscreen", true)) {
            recreate();
            return;
        }
        boolean z = this.mPrefs.getBoolean("book_wide_pages", true);
        if (this.mUseBookWidePages != z) {
            this.mUseBookWidePages = z;
            updateReadingProgress();
        }
        boolean z2 = this.mPrefs.getBoolean("disable_drawer_gesture", false);
        this.mDisableDrawerGesture = z2;
        this.mDrawerLayout.setDrawerLockMode(z2 ? 1 : 0);
        if (this.mPhotoLaunching) {
            this.mBookView.restorePictureShowcase(new BookView.PictureRestoreCallback() { 
                @Override // id.my.rgmtrv.lithium_alt.content.BookView.PictureRestoreCallback
                public final void onRestored() {
                    lambda$onResume$12$ReaderActivity();
                }
            });
            this.mPhotoLaunching = false;
        }
        if (!this.mFullscreenEnabled || this.mChromeVisible || isSystemUiLocked()) {
            return;
        }
        this.mHandler.post(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                lambda$onResume$13$ReaderActivity();
            }
        });
    }

    public  void lambda$onResume$12$ReaderActivity() {
        this.mShowcasedImageView.setVisibility(8);
        this.mShowcasedImageView.setImageBitmap(null);
    }

    public  void lambda$onResume$13$ReaderActivity() {
        setSystemUiVisible(false);
    }

    @Override // id.my.rgmtrv.lithium_alt.BaseActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onPause() {
        super.onPause();
        if (this.mBackupWasRestored) {
            return;
        }
        SQLiteDatabase database = DatabaseProvider.getDatabase(this);
        ContentValues contentValues = new ContentValues();
        BookView bookView = this.mBookView;
        if (bookView != null && !this.mIsLoading) {
            contentValues.put(BooksTable.COLUMN_CURRENT_POSITION, bookView.getPosition());
            if (this.mPositionTouched) {
                contentValues.put(BooksTable.COLUMN_CURRENT_POSITION_TIMESTAMP, Long.valueOf(System.currentTimeMillis()));
            }
        }
        contentValues.put(BooksTable.COLUMN_LAST_OPEN_DATE, Long.valueOf(System.currentTimeMillis()));
        database.update(BooksTable.TABLE_NAME, contentValues, "_id=?", new String[]{String.valueOf(this.mBookId)});
        App.refreshAppShortcuts(this);
        SyncUtils.notifyDataTouched(this);
    }

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onDestroy() {
        super.onDestroy();
        Handler handler = this.mHandler;
        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
        }
        SearchProvider searchProvider = this.mSearchProvider;
        if (searchProvider != null) {
            searchProvider.cancelSearch();
        }
        BookView bookView = this.mBookView;
        if (bookView != null) {
            this.mBookContainerView.removeView(bookView);
            this.mBookView.release();
        }
        FootNoteWebView footNoteWebView = this.mFootNoteWebView;
        if (footNoteWebView != null) {
            this.mFootNoteWebViewContainer.removeView(footNoteWebView);
            this.mFootNoteWebView.destroy();
        }
        BackupEvents.removeObserver(this);
    }

    private void inflateDisplaySettings() {
        if (this.mDisplaySettingsFragment != null) {
            return;
        }
        DisplaySettingsFragment displaySettingsFragment = new DisplaySettingsFragment();
        this.mDisplaySettingsFragment = displaySettingsFragment;
        displaySettingsFragment.setOnSettingChangedListener(this.mDisplaySettingListener);
        getSupportFragmentManager().beginTransaction().add(R.id.displaySettingsDropView, this.mDisplaySettingsFragment).commitNow();
        Runnable runnable = this.mPendingDisplaySettingsFragmentUpdate;
        if (runnable != null) {
            runnable.run();
            this.mPendingDisplaySettingsFragmentUpdate = null;
        }
    }

    private void setDisplaySettingVisible(boolean z) {
        Animator.AnimatorListener animatorListenerInvisibleAfter;
        if (z == this.mDisplaySettingsVisible) {
            return;
        }
        this.mDisplaySettingsVisible = z;
        if (z) {
            inflateDisplaySettings();
        }
        this.mDisplaySettingsView.setAlpha(z ? 0.0f : 1.0f);
        ViewPropertyAnimator interpolator = this.mDisplaySettingsView.animate().alpha(z ? 1.0f : 0.0f).setDuration(PAGE_REPEAT_MIN_INTERVAL).setInterpolator(new FastOutSlowInInterpolator());
        if (z) {
            animatorListenerInvisibleAfter = AnimationUtils.visibleBefore(this.mDisplaySettingsView);
        } else {
            animatorListenerInvisibleAfter = AnimationUtils.invisibleAfter(this.mDisplaySettingsView);
        }
        interpolator.setListener(animatorListenerInvisibleAfter);
        if (z) {
            showOverlay();
            if (this.mFullscreenEnabled && !this.mChromeVisible) {
                setSystemUiVisible(true);
            }
            setChromeVisible(false);
            return;
        }
        hideOverlay();
        if (this.mFullscreenEnabled) {
            setSystemUiVisible(false);
        }
    }

    
    public void setChromeVisible(final boolean z) {
        Animator.AnimatorListener animatorListenerInvisibleAfter;
        if (z != this.mChromeVisible) {
            if (!this.mChromeLocked || z) {
                if (z && this.mBookView != null && !this.mIsLoading) {
                    updateReadingProgress();
                    updateBookmarkStatus();
                }
                DecelerateInterpolator decelerateInterpolator = new DecelerateInterpolator();
                this.mToolbarContainer.animate().alpha(z ? 1.0f : 0.0f).setDuration(PAGE_REPEAT_MIN_INTERVAL).setInterpolator(decelerateInterpolator).setListener(new AnimatorListenerAdapter() { 
                    @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
                    public void onAnimationStart(Animator animator) {
                        if (z) {
                            ReaderActivity.this.setToolbarVisible(true);
                        }
                    }

                    @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
                    public void onAnimationEnd(Animator animator) {
                        ReaderActivity.this.setToolbarVisible(z);
                    }
                });
                ViewPropertyAnimator interpolator = this.mNavBarView.animate().translationY(z ? 0.0f : Utils.dpToPx(this, 16)).setDuration(PAGE_REPEAT_MIN_INTERVAL).setInterpolator(decelerateInterpolator);
                if (z) {
                    animatorListenerInvisibleAfter = AnimationUtils.visibleBefore(this.mNavBarView);
                } else {
                    animatorListenerInvisibleAfter = AnimationUtils.invisibleAfter(this.mNavBarView);
                }
                interpolator.setListener(animatorListenerInvisibleAfter);
                if (this.mFullscreenEnabled && !isSystemUiLocked()) {
                    setSystemUiVisible(z);
                }
                this.mChromeVisible = z;
                if (z) {
                    this.mHandler.removeCallbacks(this.mHideChromeRunnable);
                    this.mHandler.postDelayed(this.mHideChromeRunnable, 4000L);
                }
            }
        }
    }

    private boolean isSystemUiLocked() {
        return this.mDisplaySettingsVisible || this.mSearchUiVisible;
    }

    
    public void setChromeLocked(boolean z) {
        this.mChromeLocked = z;
        boolean z2 = this.mChromeVisible;
        if (!z2 && z) {
            setChromeVisible(true);
            this.mHandler.removeCallbacks(this.mHideChromeRunnable);
        } else {
            if (!z2 || z) {
                return;
            }
            setChromeVisible(false);
        }
    }

    private void setSystemUiVisible(boolean z) {
        this.mDrawerLayout.setSystemUiVisibility(!z ? 3846 : 1792);
    }

    
    public void showOverlay() {
        Utils.animateBackgroundToColor(this.mOverlay, 1996488704);
        this.mOverlay.setVisibility(0);
        this.mOverlayVisible = true;
    }

    private void showOverlayInstantly() {
        this.mOverlay.setBackgroundColor(1996488704);
        this.mOverlay.setVisibility(0);
        this.mOverlayVisible = true;
    }

    private void hideOverlay() {
        Utils.animateBackgroundToColor(this.mOverlay, 0);
        this.mHandler.postDelayed(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                lambda$hideOverlay$14$ReaderActivity();
            }
        }, PAGE_REPEAT_MIN_INTERVAL);
        this.mOverlayVisible = false;
    }

    public  void lambda$hideOverlay$14$ReaderActivity() {
        this.mOverlay.setVisibility(8);
    }

    private void showSearchUi() {
        if (this.mSearchUiVisible || this.mSearchProvider == null) {
            return;
        }
        this.mSearchUiVisible = true;
        FastOutSlowInInterpolator fastOutSlowInInterpolator = new FastOutSlowInInterpolator();
        Animator animatorBuildSearchUiAnimation = buildSearchUiAnimation(true);
        animatorBuildSearchUiAnimation.setDuration(500L);
        animatorBuildSearchUiAnimation.setInterpolator(fastOutSlowInInterpolator);
        animatorBuildSearchUiAnimation.addListener(AnimationUtils.visibleBefore(this.mSearchUiView));
        animatorBuildSearchUiAnimation.start();
        this.mSearchBarView.activate();
        this.mSearchResultsView.setAdapter(null);
        this.mRecentSearchesListView.animate().cancel();
        this.mRecentSearchesListView.setVisibility(0);
        this.mRecentSearchesListView.setAlpha(1.0f);
        this.mRecentSearchesAdapter.setQueries(this.mSearchHistoryManager.getQueries());
        if (this.mFullscreenEnabled && !this.mChromeVisible) {
            setSystemUiVisible(true);
        }
        if (Build.VERSION.SDK_INT < 23 || ThemeUtils.isInDarkMode(this)) {
            return;
        }
        this.mSearchUiView.setSystemUiVisibility(Build.VERSION.SDK_INT >= 26 ? 8208 : 8192);
    }

    private void hideSearchUi() {
        if (this.mSearchUiVisible) {
            this.mSearchUiVisible = false;
            FastOutSlowInInterpolator fastOutSlowInInterpolator = new FastOutSlowInInterpolator();
            Animator animatorBuildSearchUiAnimation = buildSearchUiAnimation(false);
            animatorBuildSearchUiAnimation.setDuration(300L);
            animatorBuildSearchUiAnimation.setInterpolator(fastOutSlowInInterpolator);
            animatorBuildSearchUiAnimation.addListener(AnimationUtils.goneAfter(this.mSearchUiView));
            animatorBuildSearchUiAnimation.start();
            this.mSearchBarView.deactivate();
            this.mSearchProvider.cancelSearch();
            if (this.mFullscreenEnabled && !this.mChromeVisible) {
                setSystemUiVisible(false);
            }
            if (Build.VERSION.SDK_INT < 23 || ThemeUtils.isInDarkMode(this)) {
                return;
            }
            this.mSearchUiView.setSystemUiVisibility(0);
        }
    }

    private Animator buildSearchUiAnimation(boolean z) {
        int height;
        int width;
        Toolbar toolbar = getToolbar();
        int[] iArr = new int[2];
        toolbar.getLocationInWindow(iArr);
        View viewFindViewById = getToolbar().findViewById(R.id.search);
        if (viewFindViewById != null) {
            int[] iArr2 = new int[2];
            viewFindViewById.getLocationInWindow(iArr2);
            width = iArr2[0] + (viewFindViewById.getWidth() / 2);
            height = iArr2[1] + (viewFindViewById.getHeight() / 2);
        } else {
            int width2 = toolbar.getWidth();
            height = (toolbar.getHeight() / 2) + iArr[1];
            width = width2;
        }
        float fHypot = (float) Math.hypot(width, this.mSearchUiView.getHeight() - height);
        View view = this.mSearchUiView;
        float f = z ? 0.0f : fHypot;
        if (!z) {
            fHypot = 0.0f;
        }
        return AnimationUtils.createCircularReveal(view, width, height, f, fHypot);
    }

    private void showRecentSearches() {
        this.mRecentSearchesListView.animate().cancel();
        this.mRecentSearchesListView.setVisibility(0);
        this.mRecentSearchesListView.setAlpha(0.0f);
        this.mRecentSearchesListView.animate().alpha(1.0f).setDuration(PAGE_REPEAT_MIN_INTERVAL).setListener(null).start();
        this.mRecentSearchesAdapter.setQueries(this.mSearchHistoryManager.getQueries());
    }

    private void hideRecentSearches() {
        this.mRecentSearchesListView.animate().alpha(0.0f).setDuration(PAGE_REPEAT_MIN_INTERVAL).setListener(new AnimatorListenerAdapter() { 
            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationEnd(Animator animator) {
                ReaderActivity.this.mRecentSearchesListView.setVisibility(8);
            }
        }).start();
    }

    
    public void preloadNextFootNoteView() {
        FootNoteWebView footNoteWebView = this.mFootNoteWebView;
        if (footNoteWebView != null) {
            this.mFootNoteWebViewContainer.removeView(footNoteWebView);
            this.mFootNoteWebView.destroy();
        }
        FootNoteWebView footNoteWebView2 = new FootNoteWebView(this, new FootNoteWebView.Listener() { 
            @Override // id.my.rgmtrv.lithium_alt.content.FootNoteWebView.Listener
            public final void onFootNoteUrlClicked(String str) {
                handleFootnoteLink(str);
            }
        });
        this.mFootNoteWebView = footNoteWebView2;
        ViewParent viewParent = this.mBookView;
        if (viewParent != null && (viewParent instanceof BookView.FootNoteProvider)) {
            footNoteWebView2.setProvider((BookView.FootNoteProvider) viewParent);
        }
        this.mFootNoteWebView.setBackgroundColor(0);
        this.mFootNoteWebViewContainer.addView(this.mFootNoteWebView, new ViewGroup.LayoutParams(-1, -2));
    }

    
    public void handleFootnoteLink(String str) {
        if (!SettingsHtmlActivity.EXTRA_FILE.equals(Uri.parse(str).getScheme())) {
            handleExternalUrl(str);
        } else {
            ((BookView.FootNoteProvider) this.mBookView).onFootNoteNavigation(str);
            onClick(this.mOverlay);
        }
    }

    @Override // android.view.View.OnClickListener
    public void onClick(View view) {
        if (view == this.mOverlay && this.mOverlayVisible) {
            hideOverlay();
            if (this.mFootNotePopupView.getVisibility() == 0) {
                this.mHandler.removeCallbacks(this.mPreloadNextFootNoteRunnable);
                this.mHandler.postDelayed(this.mPreloadNextFootNoteRunnable, 300L);
                this.mFootNotePopupView.animate().alpha(0.0f).scaleX(0.75f).scaleY(0.75f).setInterpolator(new FastOutLinearInInterpolator()).setDuration(195L).setListener(new AnimatorListenerAdapter() { 
                    @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
                    public void onAnimationEnd(Animator animator) {
                        ReaderActivity.this.mFootNotePopupView.setVisibility(4);
                    }
                });
            }
            if (this.mDisplaySettingsVisible) {
                setDisplaySettingVisible(false);
            }
        }
    }

    @Override // androidx.activity.ComponentActivity, android.app.Activity
    public void onBackPressed() {
        if (this.mDrawerLayout.isDrawerOpen(GravityCompat.END)) {
            this.mDrawerLayout.closeDrawer(GravityCompat.END);
            return;
        }
        if (this.mSearchUiVisible) {
            hideSearchUi();
        } else if (this.mOverlayVisible) {
            onClick(this.mOverlay);
        } else {
            if (popBackStack()) {
                return;
            }
            super.onBackPressed();
        }
    }

    @Override // id.my.rgmtrv.lithium_alt.ReaderDrawerFragment.Listener
    public void onDrawerSelectedChapter(TocEntry tocEntry) {
        this.mDrawerLayout.closeDrawer(GravityCompat.END);
        this.mBookView.jumpToToc(tocEntry.url);
    }

    @Override // id.my.rgmtrv.lithium_alt.ReaderDrawerFragment.Listener
    public void onDrawerSelectedAnnotation(long j, String str, String str2) {
        this.mDrawerLayout.closeDrawer(GravityCompat.END);
        pushBackStack();
        this.mBookView.jumpToAnnotation(j, str, str2);
    }

    @Override // id.my.rgmtrv.lithium_alt.ReaderDrawerFragment.Listener
    public void onDrawerSelectedBookmark(String str) {
        this.mDrawerLayout.closeDrawer(GravityCompat.END);
        pushBackStack();
        this.mBookView.setPosition(str);
    }

    @Override // id.my.rgmtrv.lithium_alt.ReaderDrawerFragment.Listener
    public void onDrawerInvalidatedBookmark() {
        updateBookmarkStatus();
    }

    @Override // id.my.rgmtrv.lithium_alt.ReaderDrawerFragment.Listener
    public void onDrawerDeleteAnnotation(long j) {
        this.mAnnotationController.deleteAnnotation(j);
    }

    @Override // android.widget.SeekBar.OnSeekBarChangeListener
    public void onProgressChanged(SeekBar seekBar, int i, boolean z) {
        BookView bookView;
        if (z && seekBar == this.mPageSeekView && (bookView = this.mBookView) != null) {
            if (bookView.getFlow() == 1 || (this.mBookView.getFlow() == 2 && this.mUseBookWidePages)) {
                if (this.mUseBookWidePages) {
                    this.mBookView.setPage(i, true);
                } else {
                    this.mBookView.setLegacyPage(i, true);
                }
            } else {
                this.mBookView.setScrollPosition(i / 100.0f, false);
            }
            updateReadingProgress();
        }
    }

    @Override // android.widget.SeekBar.OnSeekBarChangeListener
    public void onStartTrackingTouch(SeekBar seekBar) {
        if (seekBar != this.mPageSeekView || this.mBookView == null) {
            return;
        }
        if (!this.mChromeVisible) {
            setChromeVisible(true);
        }
        this.mHandler.removeCallbacks(this.mHideChromeRunnable);
        this.mUserTrackingPage = true;
        this.mSeekBackEntry = buildBackStackEntry();
    }

    @Override // android.widget.SeekBar.OnSeekBarChangeListener
    public void onStopTrackingTouch(SeekBar seekBar) {
        if (seekBar != this.mPageSeekView || this.mBookView == null) {
            return;
        }
        this.mHandler.postDelayed(this.mHideChromeRunnable, 2000L);
        this.mUserTrackingPage = false;
        BackStackEntry backStackEntry = this.mSeekBackEntry;
        if (backStackEntry != null) {
            this.mBackStack.push(backStackEntry);
            this.mSeekBackEntry = null;
        }
    }

    private String getCurrentSectionTitle() {
        String title = this.mBook.getTitle();
        TocEntry tocEntry = this.mTocEntry;
        if (tocEntry != null) {
            return tocEntry.title;
        }
        String title2 = this.mBookView.getTitle();
        return (title2 == null || title2.trim().isEmpty()) ? title : title2;
    }

    
    public void updateTocEntry(TocEntry tocEntry) {
        this.mTocEntry = tocEntry;
        String strTrim = getCurrentSectionTitle().trim();
        this.mAnnotationController.setSectionTitle(strTrim);
        this.mChapterNameView.setText(strTrim);
        this.mDrawer.setSelectedChapter(tocEntry);
    }

    
    public void pushBackStack() {
        if (this.mBookView == null) {
            return;
        }
        this.mBackStack.push(buildBackStackEntry());
    }

    private BackStackEntry buildBackStackEntry() {
        BackStackEntry backStackEntry = new BackStackEntry();
        backStackEntry.position = this.mBookView.getPosition();
        return backStackEntry;
    }

    private boolean popBackStack() {
        if (this.mBackStack.size() == 0 || this.mBookView == null) {
            return false;
        }
        this.mBookView.setPosition(this.mBackStack.pop().position);
        return true;
    }

    private void showPaperPageDialog() {
        View viewInflate = ((LayoutInflater) getSystemService("layout_inflater")).inflate(R.layout.dialog_paper_page_number, (ViewGroup) null);
        final EditText editText = (EditText) viewInflate.findViewById(R.id.page);
        ((TextView) viewInflate.findViewById(R.id.page_count)).setText(getString(R.string.goto_paper_page_dialog_count, new Object[]{Integer.valueOf(this.mBook.getMaxPaperPage())}));
        final AlertDialog alertDialogCreate = new AlertDialog.Builder(this).setTitle(R.string.goto_paper_page_dialog_title).setNegativeButton(R.string.goto_paper_page_dialog_cancel, (DialogInterface.OnClickListener) null).setPositiveButton(R.string.goto_paper_page_dialog_go, new DialogInterface.OnClickListener() { 
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                lambda$showPaperPageDialog$15$ReaderActivity(editText, dialogInterface, i);
            }
        }).setView(viewInflate).create();
        Window window = alertDialogCreate.getWindow();
        if (window != null) {
            window.setSoftInputMode(4);
        }
        editText.setOnEditorActionListener(new TextView.OnEditorActionListener() { 
            @Override // android.widget.TextView.OnEditorActionListener
            public final boolean onEditorAction(TextView textView, int i, KeyEvent keyEvent) {
                return ReaderActivity.lambda$showPaperPageDialog$16(alertDialogCreate, textView, i, keyEvent);
            }
        });
        alertDialogCreate.show();
    }

    public  void lambda$showPaperPageDialog$15$ReaderActivity(EditText editText, DialogInterface dialogInterface, int i) {
        Integer numValueOf = -1;
        try {
            numValueOf = Integer.valueOf(Integer.parseInt(editText.getText().toString()));
        } catch (NumberFormatException unused) {
        }
        if (numValueOf.intValue() > -1) {
            if (this.mBook.getPaperPages().contains(numValueOf)) {
                this.mBookView.jumpToPaperPage(numValueOf.intValue());
            } else {
                Toast.makeText(this, R.string.goto_paper_page_missing, 0).show();
            }
        }
    }

    static  boolean lambda$showPaperPageDialog$16(AlertDialog alertDialog, TextView textView, int i, KeyEvent keyEvent) {
        alertDialog.getButton(-1).callOnClick();
        return true;
    }

    @Override // android.view.View.OnSystemUiVisibilityChangeListener
    public void onSystemUiVisibilityChange(int i) {
        if ((i & 4) == 0) {
            if (this.mPhotoLaunching || isSystemUiLocked()) {
                return;
            }
            setChromeVisible(true);
            return;
        }
        setChromeVisible(false);
    }

    public void setTheme(Theme theme) {
        int color;
        int i = theme != null ? theme.backgroundColor | ViewCompat.MEASURED_STATE_MASK : -1;
        BookView bookView = this.mBookView;
        if (bookView != null) {
            bookView.setTheme(theme);
            this.mBookView.setBackgroundColor(i);
        }
        int iRgb = Color.rgb((int) (Color.red(i) * 0.97f), (int) (Color.green(i) * 0.97f), (int) (Color.blue(i) * 0.97f));
        this.mBookContainerView.setBackgroundColor(iRgb);
        BookView bookView2 = this.mBookView;
        if (bookView2 != null) {
            bookView2.setNonContentBackgroundColor(iRgb);
        }
        if (Build.VERSION.SDK_INT >= 21) {
            if (theme != null) {
                color = theme.textColor | ViewCompat.MEASURED_STATE_MASK;
            } else {
                color = ContextCompat.getColor(this, R.color.black_high);
            }
            this.mLoadingView.getIndeterminateDrawable().setTint(color);
        }
        applyChromeColor();
    }

    @Override // androidx.appcompat.app.AppCompatActivity, android.app.Activity, android.view.KeyEvent.Callback
    public boolean onKeyDown(int i, KeyEvent keyEvent) {
        String string = this.mPrefs.getString("volume_pagination", "disabled");
        BookView bookView = this.mBookView;
        if (bookView != null && bookView.getFlow() == 1 && !"disabled".equals(string)) {
            int i2 = "reversed".equals(string) ? 25 : 24;
            if (i == 24 || i == 25) {
                if (keyEvent.getRepeatCount() > 0) {
                    long jCurrentTimeMillis = System.currentTimeMillis();
                    if (jCurrentTimeMillis - this.mLastPageChangeRepeat < PAGE_REPEAT_MIN_INTERVAL) {
                        return true;
                    }
                    this.mLastPageChangeRepeat = jCurrentTimeMillis;
                }
                advancePage(i == i2 ? 1 : -1);
                return true;
            }
        }
        return super.onKeyDown(i, keyEvent);
    }

    @Override // android.app.Activity, android.view.KeyEvent.Callback
    public boolean onKeyUp(int i, KeyEvent keyEvent) {
        String string = this.mPrefs.getString("volume_pagination", "disabled");
        BookView bookView = this.mBookView;
        if (bookView == null || bookView.getFlow() != 1 || "disabled".equals(string) || !(i == 24 || i == 25)) {
            return super.onKeyUp(i, keyEvent);
        }
        return true;
    }

    
    public void advancePage(int i) {
        if (this.mIsLoading) {
            return;
        }
        this.mBookView.advancePage(i);
    }

    
    public void updateReadingProgress() {
        int flow = this.mBookView.getFlow();
        if (flow == 1 || (flow == 2 && this.mUseBookWidePages)) {
            int page = this.mUseBookWidePages ? this.mBookView.getPage() : this.mBookView.getLegacyPage();
            int pageCount = this.mUseBookWidePages ? this.mBookView.getPageCount() : this.mBookView.getLegacyPageCount();
            if (page == -1) {
                page = pageCount - 1;
            }
            this.mPageNumberView.setText(getString(R.string.page_number_label, new Object[]{Integer.valueOf(page + 1), Integer.valueOf(pageCount)}));
            this.mPageSeekView.setMax(pageCount - 1);
            this.mPageSeekView.setProgress(page);
        } else {
            int iRound = Math.round(this.mBookView.getScrollPosition() * 100.0f);
            this.mPageNumberView.setText(getString(R.string.percent_number_label, new Object[]{Integer.valueOf(iRound)}));
            this.mPageSeekView.setMax(100);
            this.mPageSeekView.setProgress(iRound);
        }
        int paperPage = this.mBookView.getPaperPage();
        if (paperPage != -1) {
            this.mPaperPageNumberView.setVisibility(0);
            this.mPaperPageNumberView.setText(getString(R.string.paper_page_number_label, new Object[]{Integer.valueOf(paperPage)}));
        } else {
            this.mPaperPageNumberView.setVisibility(8);
        }
    }

    
    public void updateBookmarkStatus() {
        this.mBookmarkHere = this.mBookmarkManager.findBookmark(this.mBookId, this.mBookmarkMatcher) != BookmarkManager.NOT_FOUND;
        invalidateOptionsMenu();
    }

    @Override // id.my.rgmtrv.lithium_alt.widget.SearchBarView.SearchBarListener
    public void onSearchBack() {
        hideSearchUi();
    }

    @Override // id.my.rgmtrv.lithium_alt.widget.SearchBarView.SearchBarListener
    public void onSearchVoiceClicked() {
        Intent intent = new Intent("android.speech.action.RECOGNIZE_SPEECH");
        if (intent.resolveActivity(getPackageManager()) == null) {
            Toast.makeText(this, R.string.no_voice_input_app, 0).show();
        } else {
            intent.putExtra("android.speech.extra.LANGUAGE_MODEL", "free_form");
            startActivityForResult(intent, 1);
        }
    }

    @Override // id.my.rgmtrv.lithium_alt.widget.SearchBarView.SearchBarListener
    public void onSearchSubmitted(String str) {
        ReaderSearchResultsAdapter readerSearchResultsAdapter = new ReaderSearchResultsAdapter(this);
        readerSearchResultsAdapter.setOnClickListener(this);
        this.mSearchResultsView.setAdapter(readerSearchResultsAdapter);
        this.mSearchProvider.startSearch(str, this);
        this.mSearchHistoryManager.submitQuery(str);
        hideRecentSearches();
    }

    @Override // id.my.rgmtrv.lithium_alt.book.SearchProvider.Callbacks
    public void onSearchFinished(List<SearchResult> list) {
        if (this.mSearchUiVisible) {
            ((ReaderSearchResultsAdapter) this.mSearchResultsView.getAdapter()).finished(list);
        }
    }

    @Override // id.my.rgmtrv.lithium_alt.widget.SearchBarView.SearchBarListener
    public void onSearchClearHistoryClicked() {
        if (this.mSearchHistoryManager.clearHistory()) {
            this.mRecentSearchesAdapter.setQueries(Collections.emptyList());
            this.mRecentSearchesAdapter.notifyDataSetChanged();
        }
    }

    @Override // id.my.rgmtrv.lithium_alt.ReaderSearchResultsAdapter.OnClickListener
    public void onSearchResultClick(SearchResult searchResult) {
        hideSearchUi();
        pushBackStack();
        this.mBookView.jumpToSearchResult(searchResult);
    }

    @Override // androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        ArrayList<String> stringArrayListExtra;
        super.onActivityResult(i, i2, intent);
        if (i != 1 || i2 != -1 || (stringArrayListExtra = intent.getStringArrayListExtra("android.speech.extra.RESULTS")) == null || stringArrayListExtra.size() <= 0) {
            return;
        }
        this.mSearchBarView.setQueryAndSubmit(stringArrayListExtra.get(0));
    }

    
    public void handleExternalUrl(String str) {
        final Uri uri = Uri.parse(str);
        String scheme = uri.getScheme();
        if (!("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
            handleUnknownExternalUrl(uri);
        } else if (this.mPrefs.getBoolean("warn_external_links", true)) {
            new AlertDialog.Builder(this).setTitle(getString(R.string.book_external_link_warning_title, new Object[]{Uri.parse(str).getHost()})).setMessage(R.string.book_external_link_warning_message).setNegativeButton(R.string.book_external_link_warning_cancel, (DialogInterface.OnClickListener) null).setPositiveButton(R.string.book_external_link_warning_open, new DialogInterface.OnClickListener() { 
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    lambda$handleExternalUrl$17$ReaderActivity(uri, dialogInterface, i);
                }
            }).show();
        } else {
            startActivity(new Intent("android.intent.action.VIEW").setData(uri));
        }
    }

    public  void lambda$handleExternalUrl$17$ReaderActivity(Uri uri, DialogInterface dialogInterface, int i) {
        startActivity(new Intent("android.intent.action.VIEW").setData(uri));
    }

    private void handleUnknownExternalUrl(Uri uri) {
        try {
            startActivity(new Intent("android.intent.action.VIEW").setData(uri));
        } catch (ActivityNotFoundException unused) {
            new AlertDialog.Builder(this).setMessage(getString(R.string.book_external_link_no_app, new Object[]{uri.toString()})).setPositiveButton(R.string.book_external_link_no_app_ok, (DialogInterface.OnClickListener) null).show();
        }
    }

    private void initSelectionToolbarView() {
        this.mSelectionToolbarView = new SelectionToolbarView(this);
        ViewGroup viewGroup = (ViewGroup) findViewById(R.id.selection_toolbar_layout);
        this.mSelectionToolbarView.setVisibility(4);
        viewGroup.addView(this.mSelectionToolbarView);
        this.mAnnotationController.setSelectionToolbarView(this.mSelectionToolbarView);
    }

    @Override // id.my.rgmtrv.lithium_alt.BaseActivity
    protected void onProStateChanged() {
        super.onProStateChanged();
        DisplaySettingsFragment displaySettingsFragment = this.mDisplaySettingsFragment;
        if (displaySettingsFragment != null) {
            displaySettingsFragment.onProStateChanged();
        }
        SelectionToolbarView selectionToolbarView = this.mSelectionToolbarView;
        if (selectionToolbarView != null) {
            selectionToolbarView.onProStateChanged();
        }
    }

    @Override // android.widget.AdapterView.OnItemClickListener
    public void onItemClick(AdapterView<?> adapterView, View view, int i, long j) {
        if (adapterView == this.mRecentSearchesListView) {
            this.mSearchBarView.setQueryAndSubmit(this.mRecentSearchesAdapter.getQuery(i));
        }
    }

    @Override // id.my.rgmtrv.lithium_alt.backup.BackupEvents.Observer
    public void onBackupRestoreEvent() {
        this.mBackupWasRestored = true;
    }

    @Override // androidx.appcompat.app.AppCompatActivity, android.app.Activity, android.view.ContextThemeWrapper, android.content.ContextWrapper
    protected void attachBaseContext(Context context) {
        ThemeManager themeManager = ThemeManager.getInstance(context);
        this.mThemeManager = themeManager;
        Theme theme = themeManager.getTheme();
        this.mTheme = theme;
        if (USE_LOCAL_NIGHT_MODE) {
            getDelegate().setLocalNightMode(theme != null && theme.darkChrome ? 2 : -100);
        }
        super.attachBaseContext(context);
    }

    private static class BackStackEntry implements Serializable {
        String position;

        private BackStackEntry() {
        }
    }

    private static class BackStackTransport implements Serializable {
        Stack<BackStackEntry> entries;

        private BackStackTransport() {
        }
    }

    
    class AnonymousClass6 extends BookView.Callbacks {
        AnonymousClass6() {
        }

        @Override // id.my.rgmtrv.lithium_alt.content.BookView.Callbacks
        public void onReadingProgressChanged() {
            if (ReaderActivity.this.mAnnotationController.isBusy() && ReaderActivity.this.mBookView.getFlow() == 1) {
                ReaderActivity.this.mAnnotationController.cancelMaybe();
            }
            if (ReaderActivity.this.mChromeVisible) {
                ReaderActivity.this.updateReadingProgress();
                if (ReaderActivity.this.mBookView.getFlow() == 1) {
                    ReaderActivity.this.updateBookmarkStatus();
                } else {
                    if (ReaderActivity.this.mBookmarkStatusUpdatePending) {
                        return;
                    }
                    ReaderActivity.this.mHandler.postDelayed(ReaderActivity.this.mUpdateBookmarkStatusRunnable, 150L);
                    ReaderActivity.this.mBookmarkStatusUpdatePending = true;
                }
            }
        }

        @Override // id.my.rgmtrv.lithium_alt.content.BookView.Callbacks
        public void onPositionTouched() {
            ReaderActivity.this.mPositionTouched = true;
        }

        @Override // id.my.rgmtrv.lithium_alt.content.BookView.Callbacks
        public void onTocEntryChanged(TocEntry tocEntry) {
            ReaderActivity.this.updateTocEntry(tocEntry);
        }

        @Override // id.my.rgmtrv.lithium_alt.content.BookView.Callbacks
        public void onInitDone() {
            ReaderActivity.this.mAnnotationController.initRenderer();
        }

        @Override // id.my.rgmtrv.lithium_alt.content.BookView.Callbacks
        public void onLoadStart(boolean z) {
            ReaderActivity.this.mIsLoading = true;
            ReaderActivity.this.mLoadStartTime = System.currentTimeMillis();
            ReaderActivity.this.mLoadingView.animate().cancel();
            ReaderActivity.this.mBookView.animate().cancel();
            ReaderActivity.this.mLoadingView.setAlpha(1.0f);
            ReaderActivity.this.mBookView.setVisibility(4);
            ReaderActivity.this.mLoadingView.setVisibility(0);
            ReaderActivity.this.mShowcasedImageView.setVisibility(8);
            if (ReaderActivity.this.mFootNotePopupView.getVisibility() == 0) {
                ReaderActivity.this.mOverlay.setVisibility(8);
                ReaderActivity.this.mOverlayVisible = false;
                ReaderActivity.this.mFootNotePopupView.setVisibility(8);
                ReaderActivity.this.preloadNextFootNoteView();
            }
        }

        @Override // id.my.rgmtrv.lithium_alt.content.BookView.Callbacks
        public void onLoadDone() {
            ReaderActivity.this.updateReadingProgress();
            ReaderActivity.this.mBookView.setVisibility(0);
            ReaderActivity.this.mBookView.setAlpha(0.0f);
            ReaderActivity.this.mLoadingView.animate().alpha(0.0f).setDuration(80L).setInterpolator(new FastOutLinearInInterpolator()).withEndAction(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$onLoadDone$0$ReaderActivity$6();
                }
            });
            ReaderActivity.this.mIsLoading = false;
            if (!ReaderActivity.this.mUserTrackingPage) {
                ReaderActivity.this.setChromeVisible(false);
            }
            Log.d(ReaderActivity.TAG, "Load done: " + ((System.currentTimeMillis() - ReaderActivity.this.mLoadStartTime) / 1000.0f) + "s");
        }

        public  void lambda$onLoadDone$0$ReaderActivity$6() {
            ReaderActivity.this.mLoadingView.setVisibility(8);
            ReaderActivity.this.mLoadingView.setAlpha(1.0f);
            ReaderActivity.this.mBookView.animate().alpha(1.0f).setDuration(300L).setInterpolator(new LinearOutSlowInInterpolator());
        }

        @Override // id.my.rgmtrv.lithium_alt.content.BookView.Callbacks
        public void onLoadFailed() {
            ReaderActivity.this.showBookFailedToLoadDialog();
        }

        @Override // id.my.rgmtrv.lithium_alt.content.BookView.Callbacks
        public void onScroll() {
            ReaderActivity.this.mAnnotationController.notifyScroll();
        }

        @Override // id.my.rgmtrv.lithium_alt.content.BookView.Callbacks
        public void showFootNote(String str, String str2, final int i, final int i2) {
            int color;
            if (ReaderActivity.this.mFootNoteWebView == null) {
                ReaderActivity.this.preloadNextFootNoteView();
            }
            ReaderActivity.this.setChromeVisible(false);
            ReaderActivity.this.mAnnotationController.cancel();
            ReaderActivity.this.mHandler.removeCallbacks(ReaderActivity.this.mPreloadNextFootNoteRunnable);
            ReaderActivity.this.mFootNoteTitle.setText(str);
            ((CardView) ReaderActivity.this.mFootNotePopupView.findViewById(R.id.footNoteCard)).setCardBackgroundColor(ReaderActivity.this.mTheme != null ? ReaderActivity.this.mTheme.backgroundColor | ViewCompat.MEASURED_STATE_MASK : -1);
            TextView textView = ReaderActivity.this.mFootNoteTitle;
            if (ReaderActivity.this.mTheme != null) {
                color = ReaderActivity.this.mTheme.textColor | ViewCompat.MEASURED_STATE_MASK;
            } else {
                color = ContextCompat.getColor(ReaderActivity.this, R.color.black_high);
            }
            textView.setTextColor(color);
            ReaderActivity.this.mFootNoteWebView.load(str2);
            ReaderActivity.this.mFootNoteWebView.getSettings().setTextZoom(ReaderActivity.this.mPrefs.getInt("textSize", 100));
            ReaderActivity.this.mHandler.postDelayed(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$showFootNote$1$ReaderActivity$6(i2, i);
                }
            }, 100L);
        }

        public  void lambda$showFootNote$1$ReaderActivity$6(int i, int i2) {
            ReaderActivity.this.showOverlay();
            boolean z = i > ReaderActivity.this.mBookView.getHeight() / 2;
            RelativeLayout.LayoutParams layoutParams = (RelativeLayout.LayoutParams) ReaderActivity.this.mFootNotePopupView.getLayoutParams();
            layoutParams.leftMargin = Math.max(0, Math.min(ReaderActivity.this.mBookView.getWidth() - ReaderActivity.this.mFootNotePopupView.getWidth(), i2 - (ReaderActivity.this.mFootNotePopupView.getWidth() / 2)));
            if (z) {
                layoutParams.addRule(12);
                layoutParams.bottomMargin = ReaderActivity.this.mBookView.getHeight() - i;
                layoutParams.topMargin = 0;
            } else {
                layoutParams.addRule(12, 0);
                layoutParams.topMargin = i;
                layoutParams.bottomMargin = 0;
            }
            ReaderActivity.this.mFootNotePopupView.setLayoutParams(layoutParams);
            ReaderActivity.this.mFootNotePopupView.setAlpha(0.0f);
            ReaderActivity.this.mFootNotePopupView.setScaleX(1.0f);
            ReaderActivity.this.mFootNotePopupView.setScaleY(1.0f);
            ReaderActivity.this.mFootNotePopupView.setTranslationY(Utils.dpToPx(ReaderActivity.this, z ? 50 : -50));
            ReaderActivity.this.mFootNotePopupView.animate().alpha(1.0f).translationY(0.0f).setListener(null).setInterpolator(new LinearOutSlowInInterpolator()).setDuration(225L);
            ReaderActivity.this.mFootNotePopupView.setVisibility(0);
        }

        @Override // id.my.rgmtrv.lithium_alt.content.BookView.Callbacks
        public void onPagePress(int i, int i2) {
            if (ReaderActivity.this.mAnnotationController.isBusy()) {
                ReaderActivity.this.mAnnotationController.cancel();
                return;
            }
            if (ReaderActivity.this.mBookView.getFlow() == 1 && !ReaderActivity.this.mIsLoading && ReaderActivity.this.mPrefs.getBoolean("tap_pagination", false)) {
                long jCurrentTimeMillis = System.currentTimeMillis();
                if (jCurrentTimeMillis - ReaderActivity.this.mLastPageChangeRepeat < ReaderActivity.PAGE_REPEAT_MIN_INTERVAL) {
                    return;
                }
                ReaderActivity.this.mLastPageChangeRepeat = jCurrentTimeMillis;
                float width = i / ReaderActivity.this.mBookView.getWidth();
                if (width <= 0.3f) {
                    ReaderActivity.this.advancePage(-1);
                    return;
                } else if (width >= 0.7f) {
                    ReaderActivity.this.advancePage(1);
                    return;
                }
            }
            ReaderActivity readerActivity = ReaderActivity.this;
            readerActivity.setChromeVisible(!readerActivity.mChromeVisible);
        }

        @Override // id.my.rgmtrv.lithium_alt.content.BookView.Callbacks
        public void showPicture(Bitmap bitmap, int i, int i2, int i3, int i4) {
            PhotoActivity.sPhotoCarry = bitmap;
            final Intent intent = new Intent(ReaderActivity.this, (Class<?>) PhotoActivity.class);
            if (Build.VERSION.SDK_INT >= 21) {
                ReaderActivity.this.mShowcasedImageView.setImageBitmap(bitmap);
                ReaderActivity.this.mShowcasedImageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
                ReaderActivity.this.mShowcasedImageView.setVisibility(0);
                ReaderActivity.this.mShowcasedImageView.setTranslationX(i);
                ReaderActivity.this.mShowcasedImageView.setTranslationY(i2);
                ViewGroup.LayoutParams layoutParams = ReaderActivity.this.mShowcasedImageView.getLayoutParams();
                layoutParams.width = i3;
                layoutParams.height = i4;
                ReaderActivity.this.mShowcasedImageView.setLayoutParams(layoutParams);
                ReaderActivity.this.mShowcasedImageView.getParent().requestLayout();
                ReaderActivity.this.mHandler.post(new Runnable() { 
                    @Override // java.lang.Runnable
                    public final void run() {
                        lambda$showPicture$2$ReaderActivity$6(intent);
                    }
                });
            } else {
                ReaderActivity.this.mBookView.restorePictureShowcase(null);
                ReaderActivity.this.startActivity(intent, ActivityOptions.makeScaleUpAnimation(ReaderActivity.this.mShowcasedImageView, i, i2, i3, i4).toBundle());
            }
            ReaderActivity.this.mPhotoLaunching = true;
        }

        public  void lambda$showPicture$2$ReaderActivity$6(Intent intent) {
            ReaderActivity readerActivity = ReaderActivity.this;
            ReaderActivity.this.startActivity(intent, ActivityOptions.makeSceneTransitionAnimation(readerActivity, readerActivity.mShowcasedImageView, "showcased_image").toBundle());
        }

        @Override // id.my.rgmtrv.lithium_alt.content.BookView.Callbacks
        public void loadExternalUrl(String str) {
            ReaderActivity.this.handleExternalUrl(str);
        }

        @Override // id.my.rgmtrv.lithium_alt.content.BookView.Callbacks
        public void pushBackStack() {
            ReaderActivity.this.pushBackStack();
        }

        @Override // id.my.rgmtrv.lithium_alt.content.BookView.Callbacks
        public void onFeaturesChanged() {
            ReaderActivity.this.updateFeaturesForBookView();
        }
    }

    private static class BookLoadTask extends AsyncHelper.Task<BookLoadResult> {
        private String mFilePath;

        public BookLoadTask(String str) {
            this.mFilePath = str;
        }

        
        @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.Task
        public BookLoadResult run() {
            BookLoadResult bookLoadResult = new BookLoadResult();
            try {
                bookLoadResult.book = Book.create(this.mFilePath);
            } catch (BookLoadException e) {
                e.printStackTrace();
                bookLoadResult.exception = e;
            }
            return bookLoadResult;
        }
    }

    
    static class BookLoadResult {
        Book book;
        BookLoadException exception;

        private BookLoadResult() {
        }
    }
}
