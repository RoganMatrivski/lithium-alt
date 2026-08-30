package id.my.rgmtrv.lithium_alt.library;

import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Process;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.util.Log;
import androidx.core.content.ContextCompat;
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
            @Override
            public final void run() {
                lambda$run$0$LibraryUpdate(resultRunUpdate);
            }
        });
        synchronized (sCurrentUpdateLock) {
            sCurrentUpdate = null;
        }
    }

    public void lambda$run$0$LibraryUpdate(Result result) {
        this.mListener.onLibraryUpdateDone(result);
    }

    private Result runUpdate() {
        List<LibraryFolder> configuredFolders = LibraryFolderRepository.getFolders(this.mContext);
        if (configuredFolders.isEmpty()) {
            if (Build.VERSION.SDK_INT < 30 && ContextCompat.checkSelfPermission(this.mContext, "android.permission.READ_EXTERNAL_STORAGE") != PackageManager.PERMISSION_GRANTED) {
                return new Result();
            }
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
            if (!exists(next)) {
                it.remove();
                this.mLibrary.clearScanFailure(next);
            }
        }

        this.mResult = new Result();

        if (!configuredFolders.isEmpty()) {
            for (LibraryFolder folder : configuredFolders) {
                if (this.mCancelled) break;
                if (folder.isSaf()) {
                    addBooksFromSafFolder(folder, database);
                } else {
                    File folderFile = new File(folder.getUriOrPath());
                    if (folderFile.exists() && folderFile.isDirectory()) {
                        addBooksFromFolder(folderFile, folder.getUriOrPath(), database);
                    }
                }
            }
        } else {
            if (this.mUseMediaStore) {
                addBooksFromStore("external", database);
            }
            if (!this.mUseMediaStore) {
                String externalStorageState = Environment.getExternalStorageState();
                if ("mounted".equals(externalStorageState) || "mounted_ro".equals(externalStorageState)) {
                    addBooksFromFolder(Environment.getExternalStorageDirectory(), Environment.getExternalStorageDirectory().getAbsolutePath(), database);
                } else {
                    Log.d(TAG, "External storage is not available.");
                }
            }
        }

        String[] strArr = {"_id", "file_path", BooksTable.COLUMN_COVER, BooksTable.COLUMN_TITLE, BooksTable.COLUMN_HASH, "hidden", BooksTable.COLUMN_LIBRARY_VERSION};
        Cursor cursorQuery = database.query(BooksTable.TABLE_NAME, strArr, null, null, null, null, null);
        while (cursorQuery.moveToNext()) {
            if (this.mCancelled) {
                Log.d(TAG, "Library update cancelled.");
                cursorQuery.close();
                return new Result();
            }
            long j = cursorQuery.getLong(0);
            String string = cursorQuery.getString(1);
            int i2 = cursorQuery.getInt(6);
            boolean bookExists = exists(string);
            if (!this.mForced || bookExists) {
                if (i2 < 3 && bookExists) {
                    Log.d(TAG, "Upgrading book " + j + " from library version " + i2);
                    upgradeIfNecessary(database, i2, cursorQuery);
                    ContentValues contentValues = new ContentValues();
                    contentValues.put(BooksTable.COLUMN_LIBRARY_VERSION, 3);
                    database.update(BooksTable.TABLE_NAME, contentValues, "_id=?", new String[]{String.valueOf(j)});
                }
            } else {
                Log.d(TAG, "Deleting " + j + " due to forced refresh and missing book: " + string);
                database.delete(BooksTable.TABLE_NAME, "_id=?", new String[]{Long.toString(j)});
                this.mResult.removedIds.add(j);
            }
        }
        cursorQuery.close();

        if ((this.mForced || this.mResult.successfulCount > 0) && SyncManager.getInstance(this.mContext).isEnabled()) {
            SyncRunner.softSync(this.mContext, database);
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Library update from ");
        sb.append(!configuredFolders.isEmpty() ? "configured folders (" + configuredFolders.size() + ")" : (this.mUseMediaStore ? "media store" : "filesystem"));
        sb.append(" took ");
        sb.append(System.currentTimeMillis() - jCurrentTimeMillis);
        sb.append("ms, ");
        sb.append(this.mResult);
        sb.append(".");
        Log.d(TAG, sb.toString());
        return this.mResult;
    }

    private boolean exists(String str) {
        if (str == null) return false;
        if (str.startsWith("content://")) {
            try (Cursor c = this.mContext.getContentResolver().query(Uri.parse(str), new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID}, null, null, null)) {
                return c != null && c.moveToFirst();
            } catch (Exception e) {
                return false;
            }
        }
        return new File(str).exists();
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
                String folder = file.getParent();
                addBookIfMissing(string, folder, sQLiteDatabase);
            }
        }
        cursorQuery.close();
    }

    private void addBooksFromFolder(File file, String rootFolder, SQLiteDatabase sQLiteDatabase) {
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
                    addBooksFromFolder(file2, rootFolder, sQLiteDatabase);
                } else if (absolutePath.toLowerCase().endsWith(".epub")) {
                    addBookIfMissing(absolutePath, rootFolder, sQLiteDatabase);
                }
            }
        }
    }

    private void addBooksFromSafFolder(final LibraryFolder folder, final SQLiteDatabase database) {
        try {
            Uri treeUri = Uri.parse(folder.getUriOrPath());
            SafTreeScanner.scanTree(this.mContext, treeUri, new SafTreeScanner.DocumentCallback() {
                @Override
                public boolean onDocumentFound(SafTreeScanner.DocumentItem document) {
                    if (LibraryUpdate.this.mCancelled) {
                        return false;
                    }
                    addBookIfMissing(document.uri.toString(), folder.getUriOrPath(), database);
                    return true;
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Failed scanning SAF folder: " + folder.getDisplayName(), e);
        }
    }

    private void addBookIfMissing(String str, String folder, SQLiteDatabase sQLiteDatabase) {
        boolean z;
        if (hasFilePathBeenAdded(str, sQLiteDatabase)) {
            return;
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
            boolean exists = exists(string);
            if (z2 || !exists) {
                ContentValues contentValues = new ContentValues();
                contentValues.put("file_path", str);
                contentValues.put("folder", folder != null ? folder : (str.contains("/") ? str.substring(0, str.lastIndexOf("/")) : str));
                if (z2) {
                    contentValues.put(BooksTable.COLUMN_COPIED, false);
                }
                sQLiteDatabase.update(BooksTable.TABLE_NAME, contentValues, "_id=?", new String[]{String.valueOf(j)});
                if (z2 && !string.startsWith("content://")) {
                    File file = new File(string);
                    if (!file.delete()) {
                        Log.e(TAG, "Failed to delete copied book " + string);
                    }
                }
                cursorQuery.close();
                return;
            }
        }
        cursorQuery.close();
        if (!z) {
            this.mHandler.post(new Runnable() {
                @Override
                public final void run() {
                    lambda$addBookIfMissing$1$LibraryUpdate();
                }
            });
        }
        if (addBookFromFile(str, folder, bookHash)) {
            this.mHandler.post(new Runnable() {
                @Override
                public final void run() {
                    lambda$addBookIfMissing$2$LibraryUpdate();
                }
            });
            this.mResult.successfulCount++;
        } else {
            this.mResult.failedCount++;
        }
    }

    public void lambda$addBookIfMissing$1$LibraryUpdate() {
        this.mListener.onLibraryUpdateFoundBook();
    }

    public void lambda$addBookIfMissing$2$LibraryUpdate() {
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

    private InputStream openStream(String str) throws IOException {
        if (str.startsWith("content://")) {
            return this.mContext.getContentResolver().openInputStream(Uri.parse(str));
        }
        return new FileInputStream(str);
    }

    private String getBookHash(String str) {
        try (InputStream in = openStream(str)) {
            if (in == null) return null;
            return Utils.md5Hex(new BufferedInputStream(in));
        } catch (IOException e) {
            Log.e(TAG, "Failed to compute MD5 hash for: " + str, e);
            return null;
        }
    }

    private boolean addBookFromFile(String str, String folder, String str2) {
        try {
            LibraryManager.ScanResult scanResultScanBook = this.mLibrary.scanBook(str, folder, 0, str2, this.mGroupTime);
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
        public List<Long> removedIds = new ArrayList<>();
        public List<FailedBook> failedBooks = new ArrayList<>();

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
