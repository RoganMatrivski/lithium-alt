package id.my.rgmtrv.lithium_alt.library;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.util.Log;
import androidx.palette.graphics.Palette;
import id.my.rgmtrv.lithium_alt.book.Book;
import id.my.rgmtrv.lithium_alt.book.EPubBook;
import id.my.rgmtrv.lithium_alt.book.EPubPageMap;
import id.my.rgmtrv.lithium_alt.db.BooksTable;
import id.my.rgmtrv.lithium_alt.db.ScanFailuresTable;
import id.my.rgmtrv.lithium_alt.exceptions.BookLoadException;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class LibraryManager {
    public static final int FLAG_COPIED = 1;
    private static final String TAG = "LibraryManager";
    private Context mContext;
    private SQLiteDatabase mDb;

    public LibraryManager(Context context, SQLiteDatabase sQLiteDatabase) {
        this.mContext = context;
        this.mDb = sQLiteDatabase;
    }

    public ScanResult scanBook(String str, int i, String str2, long j) {
        String folder = str.contains("/") ? str.substring(0, str.lastIndexOf("/")) : str;
        return scanBook(str, folder, i, str2, j);
    }

    public ScanResult scanBook(String str, String folder, int i, String str2, long j) {
        ScanResult scanResultScanBookInternal = scanBookInternal(str, folder, i, str2, j);
        if (scanResultScanBookInternal.exception != null && !(scanResultScanBookInternal.exception instanceof DatabaseError)) {
            reportScanFailed(str);
        } else {
            clearScanFailure(str);
        }
        return scanResultScanBookInternal;
    }

    private ScanResult scanBookInternal(String str, String folder, int i, String str2, long j) {
        EPubPageMap ePubPageMapGenerate;
        try {
            Book bookCreate = Book.create(str);
            Bitmap coverBitmap = bookCreate.getCoverBitmap(this.mContext);
            long jCurrentTimeMillis = System.currentTimeMillis();
            ContentValues contentValues = new ContentValues();
            contentValues.put("file_path", str);
            contentValues.put("folder", folder != null ? folder : (str.contains("/") ? str.substring(0, str.lastIndexOf("/")) : str));
            contentValues.put(BooksTable.COLUMN_TITLE, bookCreate.getTitle());
            contentValues.put(BooksTable.COLUMN_CREATOR, bookCreate.getCreator());
            if (coverBitmap != null) {
                String newCoverPath = getNewCoverPath(str2);
                saveBitmapToPath(coverBitmap, newCoverPath);
                contentValues.put(BooksTable.COLUMN_COVER, newCoverPath);
                contentValues.put(BooksTable.COLUMN_COVER_BACKGROUND, Integer.valueOf(getCoverBackgroundColor(coverBitmap)));
                coverBitmap.recycle();
            } else {
                contentValues.put(BooksTable.COLUMN_COVER_BACKGROUND, (Integer) 0);
            }
            contentValues.put("added_date", Long.valueOf(jCurrentTimeMillis));
            contentValues.put(BooksTable.COLUMN_GROUP_ADDED_DATE, Long.valueOf(j));
            contentValues.put(BooksTable.COLUMN_COPIED, Boolean.valueOf((i & 1) > 0));
            contentValues.put(BooksTable.COLUMN_HASH, str2);
            if (bookCreate instanceof EPubBook) {
                ePubPageMapGenerate = EPubPageMap.generate((EPubBook) bookCreate);
                if (ePubPageMapGenerate == null) {
                    Log.e(TAG, "Page map generation failed!");
                    bookCreate.close();
                    return new ScanResult(new PageMapGenerationFailedException());
                }
            } else {
                ePubPageMapGenerate = null;
            }
            bookCreate.close();
            long jInsert = this.mDb.insert(BooksTable.TABLE_NAME, null, contentValues);
            if (jInsert > -1 && ePubPageMapGenerate != null) {
                EPubPageMap.writeToCache(ePubPageMapGenerate, jInsert, this.mDb);
            }
            if (jInsert == -1) {
                return new ScanResult(new DatabaseError());
            }
            return new ScanResult(jInsert);
        } catch (BookLoadException e) {
            e.printStackTrace();
            return new ScanResult(e);
        }
    }

    public void updateBookCover(String str, String str2) {
        try {
            Bitmap coverBitmap = Book.create(str).getCoverBitmap(this.mContext);
            String newCoverPath = null;
            if (coverBitmap != null) {
                newCoverPath = getNewCoverPath(str2);
                saveBitmapToPath(coverBitmap, newCoverPath);
            }
            ContentValues contentValues = new ContentValues();
            contentValues.put(BooksTable.COLUMN_COVER, newCoverPath);
            contentValues.put(BooksTable.COLUMN_COVER_BACKGROUND, Integer.valueOf(coverBitmap != null ? getCoverBackgroundColor(coverBitmap) : 0));
            this.mDb.update(BooksTable.TABLE_NAME, contentValues, "file_path=?", new String[]{String.valueOf(str)});
            if (coverBitmap != null) {
                coverBitmap.recycle();
            }
        } catch (BookLoadException e) {
            e.printStackTrace();
        }
    }

    private int getCoverBackgroundColor(Bitmap bitmap) {
        Palette paletteGenerate = Palette.from(bitmap).generate();
        int darkVibrantColor = paletteGenerate.getDarkVibrantColor(0);
        return darkVibrantColor == 0 ? paletteGenerate.getDarkMutedColor(0) : darkVibrantColor;
    }

    public Map<String, Boolean> getScanFailureRetryMap() {
        HashMap map = new HashMap();
        Cursor cursorQuery = this.mDb.query(ScanFailuresTable.TABLE_NAME, new String[]{"file_path", ScanFailuresTable.COLUMN_LAST_ATTEMPT_VER}, null, null, null, null, null);
        while (cursorQuery.moveToNext()) {
            map.put(cursorQuery.getString(0), Boolean.valueOf(cursorQuery.getInt(1) < 93));
        }
        cursorQuery.close();
        return map;
    }

    public void reportScanFailed(String str) {
        Cursor cursorQuery = this.mDb.query(ScanFailuresTable.TABLE_NAME, new String[]{"_id"}, "file_path=?", new String[]{str}, null, null, null);
        if (cursorQuery.moveToFirst()) {
            ContentValues contentValues = new ContentValues();
            contentValues.put(ScanFailuresTable.COLUMN_LAST_ATTEMPT_VER, (Integer) 93);
            this.mDb.update(ScanFailuresTable.TABLE_NAME, contentValues, "_id=?", new String[]{String.valueOf(cursorQuery.getLong(0))});
        } else {
            ContentValues contentValues2 = new ContentValues();
            contentValues2.put("file_path", str);
            contentValues2.put(ScanFailuresTable.COLUMN_LAST_ATTEMPT_VER, (Integer) 93);
            this.mDb.insert(ScanFailuresTable.TABLE_NAME, null, contentValues2);
        }
        cursorQuery.close();
    }

    public void clearScanFailure(String str) {
        this.mDb.delete(ScanFailuresTable.TABLE_NAME, "file_path=?", new String[]{str});
    }

    private String getNewCoverPath(String str) {
        String str2 = UUID.randomUUID().toString() + "." + System.currentTimeMillis();
        return new File(this.mContext.getFilesDir(), str + "_" + str2 + ".jpg").getAbsolutePath();
    }

    private boolean saveBitmapToPath(Bitmap bitmap, String str) {
        try {
            FileOutputStream fileOutputStream = new FileOutputStream(str);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fileOutputStream);
            try {
                fileOutputStream.close();
                return true;
            } catch (IOException e) {
                e.printStackTrace();
                return true;
            }
        } catch (IOException e2) {
            e2.printStackTrace();
            return false;
        }
    }

    public class ScanResult {
        public BookLoadException exception;
        public long id;

        public ScanResult(long j) {
            this.id = j;
        }

        public ScanResult(BookLoadException bookLoadException) {
            this.exception = bookLoadException;
        }
    }

    private static class DatabaseError extends BookLoadException {
        private DatabaseError() {
        }
    }

    private static class PageMapGenerationFailedException extends BookLoadException {
        private PageMapGenerationFailedException() {
        }
    }
}
