package id.my.rgmtrv.lithium_alt.library;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Process;
import android.provider.MediaStore;
import android.util.Log;
import androidx.core.content.ContextCompat;
import androidx.core.os.EnvironmentCompat;
import id.my.rgmtrv.lithium_alt.db.BooksTable;
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider;
import id.my.rgmtrv.lithium_alt.exceptions.BookLoadException;
import id.my.rgmtrv.lithium_alt.sync.SyncManager;
import id.my.rgmtrv.lithium_alt.sync.SyncRunner;
import id.my.rgmtrv.lithium_alt.util.Utils;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class LibraryUpdate extends Thread {
    private static final String TAG = "LibraryUpdate";
    private static LibraryUpdate sCurrentUpdate;
    private static final Object sCurrentUpdateLock = new Object();
    private boolean mCancelled;
    private Context mContext;
    private boolean mForced;
    private long mGroupTime;
    private Handler mHandler;
    private LibraryManager mLibrary;
    private File mLibraryFolder;
    private Listener mListener;
    private Result mResult;
    private Map<String, Boolean> mScanFailureRetryMap;
    private boolean mUseMediaStore;

    public interface Listener {
        void onLibraryUpdateAddedBook();

        void onLibraryUpdateDone(Result result);

        void onLibraryUpdateFoundBook();
    }

    private LibraryUpdate(Context context, Listener listener, boolean z) {
        super(TAG);
        this.mContext = context;
        this.mHandler = new Handler();
        this.mUseMediaStore = !z;
        this.mForced = z;
        this.mListener = listener;
    }

    @Override // java.lang.Thread, java.lang.Runnable
    public void run() {
        Process.setThreadPriority(10);
        final Result resultRunUpdate = runUpdate();
        this.mHandler.post(new Runnable() { 
            @Override // java.lang.Runnable
            public final void run() {
                lambda$run$0$LibraryUpdate(resultRunUpdate);
            }
        });
        synchronized (sCurrentUpdateLock) {
            sCurrentUpdate = null;
        }
    }

    public  void lambda$run$0$LibraryUpdate(Result result) {
        this.mListener.onLibraryUpdateDone(result);
    }

    private Result runUpdate() {
        String str;
        if (Build.VERSION.SDK_INT >= 30 && !Environment.isExternalStorageLegacy()) {
            if (!Environment.isExternalStorageManager()) {
                return new Result();
            }
        } else if (ContextCompat.checkSelfPermission(this.mContext, "android.permission.READ_EXTERNAL_STORAGE") == -1) {
            return new Result();
        }
        SQLiteDatabase database = DatabaseProvider.getDatabase(this.mContext);
        long jCurrentTimeMillis = System.currentTimeMillis();
        this.mGroupTime = jCurrentTimeMillis;
        LibraryManager libraryManager = new LibraryManager(this.mContext, database);
        this.mLibrary = libraryManager;
        Map<String, Boolean> scanFailureRetryMap = libraryManager.getScanFailureRetryMap();
        this.mScanFailureRetryMap = scanFailureRetryMap;
        Iterator<String> it = scanFailureRetryMap.keySet().iterator();
        while (it.hasNext()) {
            String next = it.next();
            if (!new File(next).exists()) {
                it.remove();
                this.mLibrary.clearScanFailure(next);
            }
        }
        String libraryPath = getLibraryPath(database);
        if (libraryPath != null) {
            try {
                this.mLibraryFolder = new File(libraryPath).getCanonicalFile();
            } catch (IOException e) {
                e.printStackTrace();
                return new Result();
            }
        }
        this.mResult = new Result();
        if (this.mUseMediaStore) {
            addBooksFromStore("external", database);
        }
        if (!this.mUseMediaStore) {
            File file = this.mLibraryFolder;
            if (file != null) {
                addBooksFromFolder(file, database);
            } else {
                String externalStorageState = Environment.getExternalStorageState();
                if ("mounted".equals(externalStorageState) || "mounted_ro".equals(externalStorageState)) {
                    addBooksFromFolder(Environment.getExternalStorageDirectory(), database);
                } else {
                    Log.d(TAG, "External storage is not available.");
                }
            }
        }
        int i = 0;
        String[] strArr = {"_id", "file_path", BooksTable.COLUMN_COVER, BooksTable.COLUMN_TITLE, BooksTable.COLUMN_HASH, "hidden", BooksTable.COLUMN_LIBRARY_VERSION};
        String str2 = BooksTable.COLUMN_LIBRARY_VERSION;
        Cursor cursorQuery = database.query(BooksTable.TABLE_NAME, strArr, null, null, null, null, null);
        while (cursorQuery.moveToNext()) {
            if (this.mCancelled) {
                Log.d(TAG, "Library update cancelled.");
                cursorQuery.close();
                return new Result();
            }
            long j = cursorQuery.getLong(i);
            String string = cursorQuery.getString(1);
            int i2 = cursorQuery.getInt(6);
            File file2 = new File(string);
            String storageState = EnvironmentCompat.getStorageState(file2);
            if ("mounted".equals(storageState) || "mounted_ro".equals(storageState)) {
                if (!this.mForced || file2.exists()) {
                    if (i2 < 3) {
                        Log.d(TAG, "Upgrading book " + j + " from library version " + i2);
                        upgradeIfNecessary(database, i2, cursorQuery);
                        ContentValues contentValues = new ContentValues();
                        str = str2;
                        contentValues.put(str, (Integer) 3);
                        database.update(BooksTable.TABLE_NAME, contentValues, "_id=?", new String[]{String.valueOf(j)});
                    } else {
                        str = str2;
                    }
                    str2 = str;
                } else {
                    Log.d(TAG, "Deleting " + j + " due to forced refresh and missing book. (Vol state: " + storageState + ")");
                    database.delete(BooksTable.TABLE_NAME, "_id=?", new String[]{Long.toString(j)});
                }
                i = 0;
            }
        }
        cursorQuery.close();
        if ((this.mForced || this.mResult.successfulCount > 0) && SyncManager.getInstance(this.mContext).isEnabled()) {
            SyncRunner.softSync(this.mContext, database);
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Library update from ");
        sb.append(this.mUseMediaStore ? "media store" : "filesystem");
        sb.append(" took ");
        sb.append(System.currentTimeMillis() - jCurrentTimeMillis);
        sb.append("ms, ");
        sb.append(this.mResult);
        sb.append(".");
        Log.d(TAG, sb.toString());
        return this.mResult;
    }

    private String getLibraryPath(SQLiteDatabase sQLiteDatabase) {
        Cursor cursorRawQuery = sQLiteDatabase.rawQuery("SELECT folder FROM library_folders", null);
        try {
            if (cursorRawQuery.moveToFirst()) {
                return cursorRawQuery.getString(0);
            }
            return null;
        } finally {
            cursorRawQuery.close();
        }
    }

    private void upgradeIfNecessary(SQLiteDatabase sQLiteDatabase, int i, Cursor cursor) {
        long j = cursor.getLong(0);
        String string = cursor.getString(1);
        String string2 = cursor.getString(2);
        String string3 = cursor.getString(4);
        if (i < 1) {
            if (string3 == null) {
                Log.d(TAG, "Computing missing hash for book '" + cursor.getString(3) + "'");
                string3 = getBookHash(string);
                if (string3 != null) {
                    ContentValues contentValues = new ContentValues();
                    contentValues.put(BooksTable.COLUMN_HASH, string3);
                    sQLiteDatabase.update(BooksTable.TABLE_NAME, contentValues, "_id=?", new String[]{Long.toString(j)});
                }
            }
            if (string2 != null) {
                if (!new File(string2).exists()) {
                    Log.d(TAG, "Missing cover for book '" + cursor.getString(3) + "', regenerating...");
                    this.mLibrary.updateBookCover(string, string3);
                } else {
                    String absolutePath = this.mContext.getCacheDir().getAbsolutePath();
                    if (string2.startsWith(absolutePath)) {
                        String strSubstring = string2.substring(absolutePath.length() + 1);
                        File file = new File(string2);
                        File file2 = new File(this.mContext.getFilesDir(), strSubstring);
                        if (Utils.copyFile(file, file2)) {
                            ContentValues contentValues2 = new ContentValues();
                            contentValues2.put(BooksTable.COLUMN_COVER, file2.getAbsolutePath());
                            sQLiteDatabase.update(BooksTable.TABLE_NAME, contentValues2, "_id=?", new String[]{String.valueOf(j)});
                            file.delete();
                        } else {
                            Log.e(TAG, "Failed to copy " + file.getAbsolutePath() + " to " + file2.getAbsolutePath());
                        }
                    }
                }
            }
        }
        if (i >= 3 || string2 != null) {
            return;
        }
        this.mLibrary.updateBookCover(string, string3);
    }

    public void cancel() {
        this.mCancelled = true;
    }

    private void addBooksFromStore(String str, SQLiteDatabase sQLiteDatabase) {
        Cursor cursorQuery = this.mContext.getContentResolver().query(MediaStore.Files.getContentUri(str), new String[]{"_data"}, "_data LIKE ?", new String[]{"%.epub"}, null);
        if (cursorQuery == null) {
            Log.e(TAG, "Media store query returned null. Reverting to filesystem.");
            this.mUseMediaStore = false;
            return;
        }
        while (cursorQuery.moveToNext()) {
            if (this.mCancelled) {
                cursorQuery.close();
                return;
            }
            String string = cursorQuery.getString(0);
            File file = new File(string);
            if (file.exists() && !file.isDirectory()) {
                addBookIfMissing(string, sQLiteDatabase);
            }
        }
        cursorQuery.close();
    }

    private void addBooksFromFolder(File file, SQLiteDatabase sQLiteDatabase) {
        File[] fileArrListFiles = file.listFiles();
        if (fileArrListFiles == null) {
            return;
        }
        for (File file2 : fileArrListFiles) {
            if (this.mCancelled) {
                return;
            }
            if (file2.canRead()) {
                String absolutePath = file2.getAbsolutePath();
                if (file2.isDirectory()) {
                    addBooksFromFolder(file2, sQLiteDatabase);
                } else if (absolutePath.toLowerCase().endsWith(".epub")) {
                    addBookIfMissing(absolutePath, sQLiteDatabase);
                }
            }
        }
    }

    private void addBookIfMissing(String str, SQLiteDatabase sQLiteDatabase) {
        boolean z;
        if (hasFilePathBeenAdded(str, sQLiteDatabase)) {
            return;
        }
        if (this.mLibraryFolder != null) {
            try {
                String canonicalPath = new File(str).getCanonicalPath();
                String absolutePath = this.mLibraryFolder.getAbsolutePath();
                if (!absolutePath.endsWith(File.separator)) {
                    absolutePath = absolutePath + File.separator;
                }
                if (!canonicalPath.startsWith(absolutePath)) {
                    return;
                }
            } catch (IOException e) {
                e.printStackTrace();
                return;
            }
        }
        if (!this.mScanFailureRetryMap.containsKey(str) || this.mForced) {
            z = false;
        } else {
            if (!this.mScanFailureRetryMap.get(str).booleanValue()) {
                return;
            }
            Log.d(TAG, "Silently retrying " + str + ".");
            z = true;
        }
        String bookHash = getBookHash(str);
        if (bookHash == null) {
            Log.e(TAG, "Hash failed for path: " + str);
            return;
        }
        Cursor cursorQuery = sQLiteDatabase.query(BooksTable.TABLE_NAME, new String[]{"_id", BooksTable.COLUMN_COPIED, "file_path"}, "hash=?", new String[]{bookHash}, null, null, null);
        if (cursorQuery.moveToFirst()) {
            long j = cursorQuery.getLong(0);
            boolean z2 = cursorQuery.getInt(1) > 0;
            String string = cursorQuery.getString(2);
            File file = new File(string);
            if (z2 || !file.exists()) {
                ContentValues contentValues = new ContentValues();
                contentValues.put("file_path", str);
                contentValues.put("folder", str.substring(0, str.lastIndexOf("/")));
                if (z2) {
                    contentValues.put(BooksTable.COLUMN_COPIED, (Boolean) false);
                }
                sQLiteDatabase.update(BooksTable.TABLE_NAME, contentValues, "_id=?", new String[]{String.valueOf(j)});
                if (z2 && !file.delete()) {
                    Log.e(TAG, "Failed to delete copied book " + string);
                }
                cursorQuery.close();
                return;
            }
        }
        cursorQuery.close();
        if (!z) {
            this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$addBookIfMissing$1$LibraryUpdate();
                }
            });
        }
        if (addBookFromFile(str, bookHash)) {
            this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$addBookIfMissing$2$LibraryUpdate();
                }
            });
            this.mResult.successfulCount++;
        } else {
            this.mResult.failedCount++;
        }
    }

    public  void lambda$addBookIfMissing$1$LibraryUpdate() {
        this.mListener.onLibraryUpdateFoundBook();
    }

    public  void lambda$addBookIfMissing$2$LibraryUpdate() {
        this.mListener.onLibraryUpdateAddedBook();
    }

    private boolean hasFilePathBeenAdded(String str, SQLiteDatabase sQLiteDatabase) {
        Cursor cursorQuery = sQLiteDatabase.query(BooksTable.TABLE_NAME, new String[]{"_id"}, "file_path=?", new String[]{str}, null, null, null);
        if (cursorQuery.getCount() > 0) {
            cursorQuery.close();
            return true;
        }
        cursorQuery.close();
        return false;
    }

    
    
    
    
    
    
    
    private String getBookHash(String str) {
        try (InputStream in = new BufferedInputStream(new FileInputStream(str))) {
            return Utils.md5Hex(in);
        } catch (IOException e) {
            Log.e(TAG, "Failed to compute MD5 hash for: " + str, e);
            return null;
        }
    }

    private boolean addBookFromFile(String str, String str2) {
        try {
            LibraryManager.ScanResult scanResultScanBook = this.mLibrary.scanBook(str, 0, str2, this.mGroupTime);
            if (scanResultScanBook.exception == null) {
                return true;
            }
            this.mResult.failedBooks.add(new FailedBook(str, scanResultScanBook.exception));
            return false;
        } catch (RuntimeException e) {
            this.mLibrary.reportScanFailed(str);
            throw e;
        }
    }

    public static LibraryUpdate run(Context context, Listener listener, boolean z) {
        LibraryUpdate libraryUpdate = new LibraryUpdate(context, listener, z);
        synchronized (sCurrentUpdateLock) {
            sCurrentUpdate = libraryUpdate;
        }
        libraryUpdate.start();
        return libraryUpdate;
    }

    public static void cancelCurrentUpdate() {
        synchronized (sCurrentUpdateLock) {
            LibraryUpdate libraryUpdate = sCurrentUpdate;
            if (libraryUpdate != null) {
                libraryUpdate.cancel();
            }
        }
    }

    public static class Result implements Serializable {
        public int failedCount;
        public int successfulCount;
        public List<Long> removedIds = new ArrayList();
        public List<FailedBook> failedBooks = new ArrayList();

        public String toString() {
            return this.successfulCount + " added, " + this.failedCount + " failed";
        }
    }

    public static class FailedBook implements Serializable {
        public BookLoadException exception;
        public String filename;

        public FailedBook(String str, BookLoadException bookLoadException) {
            this.filename = str;
            this.exception = bookLoadException;
        }
    }
}
