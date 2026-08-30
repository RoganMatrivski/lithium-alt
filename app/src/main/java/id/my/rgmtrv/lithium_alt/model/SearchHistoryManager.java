package id.my.rgmtrv.lithium_alt.model;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import id.my.rgmtrv.lithium_alt.db.SearchHistoryTable;
import java.util.ArrayList;
import java.util.List;

public class SearchHistoryManager {
    private SQLiteDatabase mDb;
    private String mField;

    public SearchHistoryManager(SQLiteDatabase sQLiteDatabase, String str) {
        this.mDb = sQLiteDatabase;
        this.mField = str;
    }

    public void submitQuery(String str) {
        Cursor cursorQuery = this.mDb.query(SearchHistoryTable.TABLE_NAME, new String[]{"_id"}, "query=? AND field=?", new String[]{str, this.mField}, null, null, null);
        if (cursorQuery.moveToNext()) {
            long j = cursorQuery.getLong(0);
            ContentValues contentValues = new ContentValues();
            contentValues.put(SearchHistoryTable.COLUMN_LAST_SEARCH, Long.valueOf(System.currentTimeMillis()));
            this.mDb.update(SearchHistoryTable.TABLE_NAME, contentValues, "_id=?", new String[]{String.valueOf(j)});
            cursorQuery.close();
            return;
        }
        cursorQuery.close();
        ContentValues contentValues2 = new ContentValues();
        contentValues2.put("query", str);
        contentValues2.put(SearchHistoryTable.COLUMN_FIELD, this.mField);
        contentValues2.put(SearchHistoryTable.COLUMN_LAST_SEARCH, Long.valueOf(System.currentTimeMillis()));
        this.mDb.insert(SearchHistoryTable.TABLE_NAME, null, contentValues2);
    }

    public List<String> getQueries() {
        ArrayList arrayList = new ArrayList();
        Cursor cursorQuery = this.mDb.query(SearchHistoryTable.TABLE_NAME, new String[]{"query"}, "field=?", new String[]{this.mField}, null, null, "last_search DESC");
        while (cursorQuery.moveToNext()) {
            arrayList.add(cursorQuery.getString(0));
        }
        cursorQuery.close();
        return arrayList;
    }

    public boolean clearHistory() {
        return this.mDb.delete(SearchHistoryTable.TABLE_NAME, "field=?", new String[]{this.mField}) > 0;
    }
}
