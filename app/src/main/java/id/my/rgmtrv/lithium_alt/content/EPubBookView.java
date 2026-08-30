package id.my.rgmtrv.lithium_alt.content;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import id.my.rgmtrv.lithium_alt.R;
import id.my.rgmtrv.lithium_alt.annotations.AnnotationController;
import id.my.rgmtrv.lithium_alt.annotations.AnnotationRenderer;
import id.my.rgmtrv.lithium_alt.book.Book;
import id.my.rgmtrv.lithium_alt.book.EPubBook;
import id.my.rgmtrv.lithium_alt.book.EPubPageMap;
import id.my.rgmtrv.lithium_alt.book.Rendition;
import id.my.rgmtrv.lithium_alt.book.SearchResult;
import id.my.rgmtrv.lithium_alt.book.TocEntry;
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider;
import id.my.rgmtrv.lithium_alt.fonts.Font;
import id.my.rgmtrv.lithium_alt.themes.Theme;
import id.my.rgmtrv.lithium_alt.util.AsyncHelper;
import id.my.rgmtrv.lithium_alt.util.Utils;
import id.my.rgmtrv.lithium_alt.widget.OverScrollView;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.Map;

public class EPubBookView extends BookView implements OverScrollView.Delegate, BookView.FootNoteProvider {
    private static final String TAG = "EPubBookView";
    private AnnotationController mAnnotationController;
    private AsyncHelper mAsync;
    private EPubBook mBook;
    private ContentView.ContentClient mContentClient;
    private ContentView mContentView;
    private Context mContext;
    private int mCvLastTouchX;
    private int mCvLastTouchY;
    private int mFlow;
    private Font mFont;
    private boolean mInitialContentViewLoaded;
    private boolean mIsLoading;
    private float mLineHeight;
    private boolean mLoadAborted;
    private long mLoadStartTime;
    private int mMargin;
    private OverScrollView mOverScrollView;
    private EPubPageMap mPageMap;
    private boolean mRefreshing;
    private Rendition mRendition;
    private int mTextAlign;
    private int mTextSize;
    private Theme mTheme;
    private String mUrl;

    public EPubBookView(Context context, long j, Book book, BookView.Callbacks callbacks) {
        super(context, j, book, callbacks);
        this.mAsync = new AsyncHelper();
        this.mContentClient = new EPubContentClient();
        this.mContext = context;
        this.mBook = (EPubBook) book;
        setFeatures(31);
        OverScrollView overScrollView = new OverScrollView(context, null);
        this.mOverScrollView = overScrollView;
        overScrollView.setDelegate(this);
        addView(this.mOverScrollView);
        loadPageMap(j, book);
    }

    private void loadPageMap(long j, Book book) {
        this.mAsync.run(new PageMapLoadTask(DatabaseProvider.getDatabase(this.mContext), j, book), new AsyncHelper.OnDone() { 
            @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.OnDone
            public final void onTaskDone(Object obj) {
                lambda$loadPageMap$0$EPubBookView((EPubPageMap) obj);
            }
        });
    }

    public  void lambda$loadPageMap$0$EPubBookView(EPubPageMap ePubPageMap) {
        if (ePubPageMap == null) {
            this.mLoadAborted = true;
            this.mCallbacks.onLoadFailed();
        } else {
            this.mPageMap = ePubPageMap;
            if (this.mInitialContentViewLoaded) {
                doLoadDone();
            }
        }
    }

    
    public void loadUrl(String str, boolean z) {
        this.mOverScrollView.cancel();
        String strNormalizePath = Utils.normalizePath(str);
        String strStripHashFromUrl = Utils.stripHashFromUrl(strNormalizePath);
        if (this.mContentView != null) {
            if (z) {
                this.mCallbacks.pushBackStack();
            }
            if (strStripHashFromUrl.equals(this.mUrl) && !this.mRefreshing) {
                this.mContentView.loadUrl(strNormalizePath);
                return;
            }
        }
        this.mRendition = createRendition(strStripHashFromUrl, null);
        ContentView contentView = this.mContentView;
        if (contentView != null) {
            this.mOverScrollView.removeView(contentView);
            this.mContentView.release();
        }
        if (this.mBook.containsFile(strStripHashFromUrl)) {
            String mimeType = this.mBook.getMimeType(strStripHashFromUrl);
            if (mimeType != null) {
                this.mContentView = createViewForMimeType(mimeType);
            } else {
                String extensionFromUrl = Utils.getExtensionFromUrl(strStripHashFromUrl);
                if (extensionFromUrl == null) {
                    extensionFromUrl = "html";
                }
                this.mContentView = createViewForMimeType(guessMimeFromExtension(extensionFromUrl));
            }
            if (this.mContentView == null) {
                this.mContentView = new ErrorContentView(this.mContext, this.mBook, this.mContentClient, R.layout.error_unsupported_content_view);
            }
        } else {
            this.mContentView = new ErrorContentView(this.mContext, this.mBook, this.mContentClient, R.layout.error_missing_content_view);
        }
        this.mContentView.setOnTouchListener(new View.OnTouchListener() { 
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return lambda$loadUrl$1$EPubBookView(view, motionEvent);
            }
        });
        this.mContentView.setOnClickListener(new View.OnClickListener() { 
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                lambda$loadUrl$2$EPubBookView(view);
            }
        });
        this.mContentView.setSoundEffectsEnabled(false);
        this.mOverScrollView.addView(this.mContentView);
        this.mContentView.init();
        this.mContentView.setRendition(this.mRendition);
        setFeatures(this.mContentView.getSupportedFeatures());
        if (this.mContentView.supportsFeature(1)) {
            this.mContentView.setTextSize(this.mTextSize);
        }
        this.mContentView.setMargin(this.mMargin);
        if (!this.mRendition.isFixedLayout()) {
            this.mContentView.setTheme(this.mTheme);
        }
        TocEntry tocEntryFindTocEntry = this.mBook.findTocEntry(strNormalizePath);
        if (tocEntryFindTocEntry == null) {
            tocEntryFindTocEntry = this.mBook.findTocEntry(strStripHashFromUrl);
        }
        this.mCallbacks.onTocEntryChanged(tocEntryFindTocEntry);
        this.mUrl = strStripHashFromUrl;
        this.mLoadStartTime = System.currentTimeMillis();
        this.mIsLoading = true;
        Log.d(TAG, "Begin loading " + strStripHashFromUrl + " (" + strNormalizePath + ")");
        this.mCallbacks.onLoadStart(this.mRefreshing);
        this.mCallbacks.onFeaturesChanged();
        this.mRefreshing = false;
        this.mContentView.loadUrl(strNormalizePath);
    }

    public  boolean lambda$loadUrl$1$EPubBookView(View view, MotionEvent motionEvent) {
        if (motionEvent.getAction() != 0) {
            return false;
        }
        this.mCvLastTouchX = (int) motionEvent.getX();
        this.mCvLastTouchY = (int) motionEvent.getY();
        return false;
    }

    public  void lambda$loadUrl$2$EPubBookView(View view) {
        this.mCallbacks.onPagePress(this.mCvLastTouchX, this.mCvLastTouchY);
    }

    private ContentView createViewForMimeType(String str) {
        if (str == null) {
            return null;
        }
        str.hashCode();
        switch (str) {
            case "image/jpeg":
            case "image/bmp":
            case "image/png":
                return new BitmapContentView(this.mContext, this.mBook, this.mContentClient);
            case "text/html":
            case "application/xhtml+xml":
                return new HtmlContentView(this.mContext, this.mBook, this.mContentClient);
            default:
                return null;
        }
    }

    public static String guessMimeFromExtension(String str) {
        str.hashCode();
        switch (str) {
            case "bmp":
                return "image/bmp";
            case "htm":
            case "xml":
            case "html":
            case "xhtml":
                return "application/xhtml+xml";
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "png":
                return "image/png";
            default:
                return null;
        }
    }

    private Rendition createRendition(String str, Rendition rendition) {
        Rendition rendition2 = new Rendition(1, 1);
        if (rendition == null) {
            rendition = this.mBook.getItemRendition(str);
        }
        rendition2.extend(rendition);
        int i = this.mFlow;
        if (i == 1) {
            rendition2.extend(Rendition.withFlowStyle(1));
        } else if (i == 2) {
            rendition2.extend(Rendition.withFlowStyle(2));
        }
        return rendition2;
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public String getPosition() {
        PositionObject positionObject = new PositionObject();
        positionObject.url = this.mUrl;
        positionObject.position = this.mContentView.getReadingProgress();
        return new Gson().toJson(positionObject);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public void setPosition(String str) {
        if (str == null) {
            loadUrl(this.mBook.nextSpineItem(null), false);
            return;
        }
        PositionObject positionObject = (PositionObject) new Gson().fromJson(str, PositionObject.class);
        loadUrl(positionObject.url, false);
        this.mContentView.setReadingProgress(positionObject.position, false);
        this.mCallbacks.onReadingProgressChanged();
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public boolean isAtPosition(String str) {
        if (this.mContentView == null) {
            return false;
        }
        PositionObject positionObject = (PositionObject) new Gson().fromJson(str, PositionObject.class);
        return positionObject.url.equals(this.mUrl) && this.mContentView.isPositionInView(positionObject.position);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public String getContextString() {
        return this.mUrl;
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public void restorePictureShowcase(BookView.PictureRestoreCallback pictureRestoreCallback) {
        this.mContentView.restoreShowcasedPicture(pictureRestoreCallback);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public AnnotationRenderer createAnnotationRenderer(AnnotationController annotationController) {
        this.mAnnotationController = annotationController;
        return this.mContentView.createAnnotationRenderer(annotationController);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public void setTextSize(int i) {
        this.mTextSize = i;
        ContentView contentView = this.mContentView;
        if (contentView != null) {
            contentView.setTextSize(i);
        }
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public void setMargin(int i) {
        this.mMargin = i;
        ContentView contentView = this.mContentView;
        if (contentView != null) {
            contentView.setMargin(i);
        }
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public void setFont(Font font) {
        this.mFont = font;
        ContentView contentView = this.mContentView;
        if (contentView != null) {
            contentView.setFont(font);
        }
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public void setTheme(Theme theme) {
        this.mTheme = theme;
        ContentView contentView = this.mContentView;
        if (contentView != null) {
            contentView.setTheme(theme);
        }
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public void setLineSpacing(float f) {
        this.mLineHeight = f;
        ContentView contentView = this.mContentView;
        if (contentView != null) {
            contentView.setLineHeight(f);
        }
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public void setTextAlign(int i) {
        this.mTextAlign = i;
        ContentView contentView = this.mContentView;
        if (contentView != null) {
            contentView.setTextAlign(i);
        }
    }

    @Override // id.my.rgmtrv.lithium_alt.widget.OverScrollView.Delegate
    public boolean canOverScroll(int i) {
        ContentView contentView = this.mContentView;
        if (contentView == null || this.mIsLoading || !contentView.canOverScroll() || this.mAnnotationController.isBusy()) {
            return false;
        }
        if (i == -1) {
            return this.mBook.previousSpineItem(this.mUrl) != null;
        }
        return this.mBook.nextSpineItem(this.mUrl) != null;
    }

    @Override // id.my.rgmtrv.lithium_alt.widget.OverScrollView.Delegate
    public void onOverScroll(int i) {
        String strNextSpineItem;
        float f;
        if (i == -1) {
            strNextSpineItem = this.mBook.previousSpineItem(this.mUrl);
            f = 1.0f;
        } else {
            strNextSpineItem = this.mBook.nextSpineItem(this.mUrl);
            f = 0.0f;
        }
        loadUrl(strNextSpineItem, false);
        this.mContentView.setReadingProgress(f, false);
        this.mCallbacks.onReadingProgressChanged();
        this.mCallbacks.onPositionTouched();
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public boolean isFixedLayout() {
        Rendition rendition = this.mRendition;
        return rendition != null && rendition.isFixedLayout();
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public int getPage() {
        EPubPageMap ePubPageMap = this.mPageMap;
        if (ePubPageMap == null) {
            return 0;
        }
        EPubPageMap.Item item = ePubPageMap.items.get(this.mUrl);
        if (item == null) {
            return -1;
        }
        return item.pageStart + Math.round((item.pageCount - 1) * this.mContentView.getReadingProgress());
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public int getPageCount() {
        EPubPageMap ePubPageMap = this.mPageMap;
        if (ePubPageMap == null) {
            return 1;
        }
        return ePubPageMap.totalPageCount;
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public void setPage(int i, boolean z) {
        float f;
        String next;
        Iterator<String> it = this.mPageMap.items.keySet().iterator();
        while (true) {
            f = 0.0f;
            if (!it.hasNext()) {
                next = null;
                break;
            }
            next = it.next();
            EPubPageMap.Item item = this.mPageMap.items.get(next);
            if (i >= item.pageStart && i - item.pageStart < item.pageCount) {
                if (item.pageCount <= 0) {
                    break;
                }
                f = (i - item.pageStart) / (item.pageCount - 1);
                break;
            }
        }
        loadUrl(next, false);
        this.mContentView.setReadingProgress(f, false);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public int getLegacyPage() {
        if (this.mIsLoading) {
            return -1;
        }
        return this.mContentView.getPage();
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public int getLegacyPageCount() {
        return this.mContentView.getPageCount();
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public void setLegacyPage(int i, boolean z) {
        this.mContentView.setPage(i, z);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public void advancePage(int i) {
        ContentView contentView = this.mContentView;
        if (contentView == null || this.mIsLoading) {
            return;
        }
        int page = contentView.getPage();
        if (page != (i > 0 ? this.mContentView.getPageCount() - 1 : 0)) {
            this.mContentView.setPage(page + i, true);
            return;
        }
        if (this.mContentView.canOverScroll()) {
            if (i == -1 && this.mBook.previousSpineItem(this.mUrl) != null) {
                this.mOverScrollView.doOverScroll(-1);
            } else {
                if (i != 1 || this.mBook.nextSpineItem(this.mUrl) == null) {
                    return;
                }
                this.mOverScrollView.doOverScroll(1);
            }
        }
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public int getPaperPage() {
        return this.mContentView.getPaperPage();
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public int getFlow() {
        return this.mRendition.flowStyle != 2 ? 1 : 2;
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public void setPreferredFlow(int i) {
        this.mFlow = i;
        ContentView contentView = this.mContentView;
        if (contentView != null) {
            String str = this.mUrl;
            float readingProgress = contentView.getReadingProgress();
            this.mRefreshing = true;
            loadUrl(str, false);
            this.mContentView.setReadingProgress(readingProgress, false);
        }
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public void setScrollPosition(float f, boolean z) {
        this.mContentView.setReadingProgress(f, z);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public float getScrollPosition() {
        return this.mContentView.getReadingProgress();
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public void setNonContentBackgroundColor(int i) {
        this.mOverScrollView.setBackgroundColor(i);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public void jumpToToc(String str) {
        loadUrl(str, true);
        this.mCallbacks.onReadingProgressChanged();
        this.mCallbacks.onPositionTouched();
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public void jumpToPaperPage(int i) {
        Map<Integer, String> paperPageMap = this.mBook.getPaperPageMap();
        if (!paperPageMap.containsKey(Integer.valueOf(i))) {
            Log.e(TAG, "jumpToPaperPage called with invalid page number: " + i);
            return;
        }
        loadUrl(paperPageMap.get(Integer.valueOf(i)), true);
        this.mCallbacks.onReadingProgressChanged();
        this.mCallbacks.onPositionTouched();
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public void jumpToAnnotation(long j, String str, String str2) {
        if (!str.equals(this.mUrl)) {
            loadUrl(str, false);
        }
        this.mContentView.jumpToAnnotation(j);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public void jumpToSearchResult(SearchResult searchResult) {
        if (searchResult.type == 1) {
            loadUrl(searchResult.position, false);
            return;
        }
        JsonObject asJsonObject = new JsonParser().parse(searchResult.position).getAsJsonObject();
        String asString = asJsonObject.get("filename").getAsString();
        int asInt = asJsonObject.get("start").getAsInt();
        int asInt2 = asJsonObject.get("end").getAsInt();
        if (!asString.equals(this.mUrl)) {
            loadUrl(asString, false);
        }
        this.mContentView.jumpToSearchResult(asInt, asInt2);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public void release() {
        this.mOverScrollView.cancel();
        if (this.mContentView != null) {
            this.mOverScrollView.removeAllViews();
            this.mContentView.release();
        }
        this.mAsync.release();
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView
    public String getTitle() {
        return this.mContentView.getTitle();
    }

    public static String convertOldPosition(String str, float f) {
        Gson gson = new Gson();
        PositionObject positionObject = new PositionObject();
        positionObject.url = str;
        positionObject.position = f;
        return gson.toJson(positionObject);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView.FootNoteProvider
    public String getFootNoteBaseUrl() {
        return "file:///" + this.mUrl;
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView.FootNoteProvider
    public InputStream getFootNoteResource(String str) {
        return this.mBook.getInputStreamForFile(str);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView.FootNoteProvider
    public String getFootNoteResourceMimeType(String str) {
        return this.mBook.getMimeType(str);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.BookView.FootNoteProvider
    public void onFootNoteNavigation(String str) {
        if (str.startsWith("file:///")) {
            str = str.substring(8);
        }
        loadUrl(str, true);
    }

    
    public void doLoadDone() {
        this.mIsLoading = false;
        this.mOverScrollView.setVerticalRestricted(getFlow() == 2);
        this.mCallbacks.onLoadDone();
    }

    
    class EPubContentClient extends ContentView.ContentClient {
        EPubContentClient() {
        }

        @Override // id.my.rgmtrv.lithium_alt.content.ContentView.ContentClient
        public void showFootNote(String str, String str2, int i, int i2) {
            EPubBookView.this.mCallbacks.showFootNote(str, str2, i, i2);
        }

        @Override // id.my.rgmtrv.lithium_alt.content.ContentView.ContentClient
        public void showPicture(final String str, final int i, final int i2, final int i3, final int i4) {
            InputStream inputStreamForFile = EPubBookView.this.mBook.getInputStreamForFile(str);
            if (inputStreamForFile == null) {
                return;
            }
            EPubBookView.this.mAsync.run(new PictureLoadTask(inputStreamForFile), (AsyncHelper.OnDone) obj -> {
                Bitmap bitmap = (Bitmap) obj;
                if (bitmap != null) {
                    EPubBookView.this.mContentView.hideShowcasedPicture();
                    EPubBookView.this.mCallbacks.showPicture(bitmap, i, i2, i3, i4);
                } else {
                    Log.e(EPubBookView.TAG, "Failed to decode photo " + str);
                }
            });
        }

        @Override // id.my.rgmtrv.lithium_alt.content.ContentView.ContentClient
        public void loadUrl(String str, boolean z) {
            EPubBookView.this.loadUrl(str, z);
        }

        @Override // id.my.rgmtrv.lithium_alt.content.ContentView.ContentClient
        public void loadExternalUrl(String str) {
            EPubBookView.this.mCallbacks.loadExternalUrl(str);
        }

        @Override // id.my.rgmtrv.lithium_alt.content.ContentView.ContentClient
        public void onInitDone() {
            EPubBookView.this.mCallbacks.onInitDone();
        }

        @Override // id.my.rgmtrv.lithium_alt.content.ContentView.ContentClient
        public void onLoadDone() {
            if (EPubBookView.this.mLoadAborted) {
                return;
            }
            EPubBookView.this.mInitialContentViewLoaded = true;
            if (EPubBookView.this.mPageMap != null) {
                EPubBookView.this.doLoadDone();
            }
        }

        @Override // id.my.rgmtrv.lithium_alt.content.ContentView.ContentClient
        public void onReadingProgressChanged(float f, int i) {
            EPubBookView.this.mCallbacks.onReadingProgressChanged();
        }

        @Override // id.my.rgmtrv.lithium_alt.content.ContentView.ContentClient
        public void onPositionTouched() {
            EPubBookView.this.mCallbacks.onPositionTouched();
        }

        @Override // id.my.rgmtrv.lithium_alt.content.ContentView.ContentClient
        public void onTocEntryChanged(TocEntry tocEntry) {
            EPubBookView.this.mCallbacks.onTocEntryChanged(tocEntry);
        }

        @Override // id.my.rgmtrv.lithium_alt.content.ContentView.ContentClient
        public void onPagePress(int i, int i2) {
            EPubBookView.this.mCallbacks.onPagePress(i, i2);
        }

        @Override // id.my.rgmtrv.lithium_alt.content.ContentView.ContentClient
        public void onScroll() {
            EPubBookView.this.mCallbacks.onScroll();
        }
    }

    private static class PositionObject {
        float position;
        String url;

        PositionObject() {
        }
    }

    private static class PictureLoadTask extends AsyncHelper.Task<Bitmap> {
        private InputStream mIs;

        public PictureLoadTask(InputStream inputStream) {
            this.mIs = inputStream;
        }

        
        @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.Task
        public Bitmap run() {
            try {
                return BitmapFactory.decodeStream(this.mIs);
            } finally {
                try {
                    this.mIs.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private static class PageMapLoadTask extends AsyncHelper.Task<EPubPageMap> {
        private Book mBook;
        private long mBookId;
        private SQLiteDatabase mDatabase;

        public PageMapLoadTask(SQLiteDatabase sQLiteDatabase, long j, Book book) {
            this.mDatabase = sQLiteDatabase;
            this.mBookId = j;
            this.mBook = book;
        }

        
        @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.Task
        public EPubPageMap run() {
            EPubPageMap fromCache = EPubPageMap.readFromCache(this.mBookId, this.mDatabase);
            if (fromCache == null) {
                fromCache = EPubPageMap.generate((EPubBook) this.mBook);
                if (fromCache == null) {
                    return null;
                }
                EPubPageMap.writeToCache(fromCache, this.mBookId, this.mDatabase);
            }
            return fromCache;
        }
    }
}
