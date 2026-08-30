package id.my.rgmtrv.lithium_alt.model;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import id.my.rgmtrv.lithium_alt.db.BookmarksTable;
import id.my.rgmtrv.lithium_alt.db.SyncBaseColumns;
import id.my.rgmtrv.lithium_alt.sync.SyncUtils;

public class BookmarkManager {
    public static long NOT_FOUND = -1;
    private SQLiteDatabase mDb;

    public interface BookmarkMatcher {
        boolean matches(String str);
    }

    public BookmarkManager(SQLiteDatabase sQLiteDatabase) {
        this.mDb = sQLiteDatabase;
    }

    public long findBookmark(long j, BookmarkMatcher bookmarkMatcher) {
        Cursor cursorQuery = this.mDb.query(BookmarksTable.TABLE_NAME, new String[]{"_id", "position"}, "book_id=?", new String[]{String.valueOf(j)}, null, null, null);
        long j2 = NOT_FOUND;
        while (cursorQuery.moveToNext()) {
            long j3 = cursorQuery.getLong(0);
            if (bookmarkMatcher.matches(cursorQuery.getString(1))) {
                j2 = j3;
                break;
            }
        }
        cursorQuery.close();
        return j2;
    }

    public long insertBookmark(long j, String str, String str2, int i) {
        ContentValues contentValues = new ContentValues();
        contentValues.put("book_id", Long.valueOf(j));
        contentValues.put("position", str);
        contentValues.put("section_title", str2);
        contentValues.put(BookmarksTable.COLUMN_PAGE, Integer.valueOf(i));
        contentValues.put("timestamp", Long.valueOf(System.currentTimeMillis()));
        contentValues.put(SyncBaseColumns._SYNC_ID, SyncUtils.newSyncId());
        return this.mDb.insert(BookmarksTable.TABLE_NAME, null, contentValues);
    }

    public void deleteBookmark(long j, BookmarkMatcher bookmarkMatcher) {
        Cursor cursorQuery = this.mDb.query(BookmarksTable.TABLE_NAME, new String[]{"_id", "position"}, "book_id=?", new String[]{String.valueOf(j)}, null, null, null);
        while (cursorQuery.moveToNext()) {
            long j2 = cursorQuery.getLong(0);
            if (bookmarkMatcher.matches(cursorQuery.getString(1))) {
                deleteBookmark(j2);
            }
        }
        cursorQuery.close();
    }

    public void deleteBookmark(long j) {
        SyncUtils.deleteAndMark(this.mDb, BookmarksTable.TABLE_NAME, "_id=?", new String[]{String.valueOf(j)});
    }
}
