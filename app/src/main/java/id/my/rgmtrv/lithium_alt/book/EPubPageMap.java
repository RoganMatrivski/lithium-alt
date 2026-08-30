package id.my.rgmtrv.lithium_alt.book;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;
import id.my.rgmtrv.lithium_alt.db.EPubPageMapTable;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

public class EPubPageMap implements Serializable {
    private static final int CHARACTERS_PER_PAGE = 1800;
    private static final String TAG = "EPubPageMap";
    public Map<String, Item> items;
    public int totalPageCount;

    public static class Item implements Serializable {
        public int pageCount;
        public int pageStart;
    }

    public static EPubPageMap generate(EPubBook ePubBook) {
        EPubPageMap ePubPageMap = new EPubPageMap();
        ePubPageMap.items = new HashMap();
        String strNextSpineItem = null;
        while (true) {
            strNextSpineItem = ePubBook.nextSpineItem(strNextSpineItem);
            if (strNextSpineItem == null) {
                return ePubPageMap;
            }
            String mimeType = ePubBook.getMimeType(strNextSpineItem);
            String lowerCase = strNextSpineItem.toLowerCase();
            int iCeil = 1;
            if ("application/xhtml+xml".equalsIgnoreCase(mimeType) || "text/html".equalsIgnoreCase(mimeType) || lowerCase.endsWith(".html") || lowerCase.endsWith(".xhtml") || lowerCase.endsWith(".htm") || lowerCase.endsWith(".xml")) {
                InputStream inputStreamForFile = ePubBook.getInputStreamForFile(strNextSpineItem);
                if (inputStreamForFile == null) {
                    Log.e(TAG, "InputStream for " + strNextSpineItem + " is null!");
                    return null;
                }
                if (!ePubBook.getItemRendition(strNextSpineItem).isFixedLayout()) {
                    try {
                        try {
                            iCeil = (int) Math.ceil(countInputStream(inputStreamForFile) / 1800.0f);
                            try {
                                inputStreamForFile.close();
                            } catch (IOException e) {
                                e.printStackTrace();
                            }
                        } catch (IOException e2) {
                            e2.printStackTrace();
                            try {
                                inputStreamForFile.close();
                            } catch (IOException e3) {
                                e3.printStackTrace();
                            }
                            return null;
                        }
                    } catch (Throwable th) {
                        try {
                            inputStreamForFile.close();
                        } catch (IOException e4) {
                            e4.printStackTrace();
                        }
                        throw th;
                    }
                } else {
                    try {
                        inputStreamForFile.close();
                    } catch (IOException e5) {
                        e5.printStackTrace();
                    }
                }
            }
            Item item = new Item();
            item.pageCount = iCeil;
            item.pageStart = ePubPageMap.totalPageCount;
            ePubPageMap.totalPageCount += iCeil;
            ePubPageMap.items.put(strNextSpineItem, item);
        }
    }

    public static void writeToCache(EPubPageMap ePubPageMap, long j, SQLiteDatabase sQLiteDatabase) {
        sQLiteDatabase.beginTransaction();
        try {
            try {
                sQLiteDatabase.delete(EPubPageMapTable.TABLE_NAME, "book_id=?", new String[]{String.valueOf(j)});
                for (String str : ePubPageMap.items.keySet()) {
                    Item item = ePubPageMap.items.get(str);
                    ContentValues contentValues = new ContentValues();
                    contentValues.put("book_id", Long.valueOf(j));
                    contentValues.put(EPubPageMapTable.COLUMN_SPINE_FILE, str);
                    contentValues.put(EPubPageMapTable.COLUMN_PAGE_START, Integer.valueOf(item.pageStart));
                    contentValues.put(EPubPageMapTable.COLUMN_PAGE_COUNT, Integer.valueOf(item.pageCount));
                    sQLiteDatabase.insertOrThrow(EPubPageMapTable.TABLE_NAME, null, contentValues);
                }
                sQLiteDatabase.setTransactionSuccessful();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        } finally {
            sQLiteDatabase.endTransaction();
        }
    }

    public static EPubPageMap readFromCache(long j, SQLiteDatabase sQLiteDatabase) {
        Cursor cursorQuery = sQLiteDatabase.query(EPubPageMapTable.TABLE_NAME, new String[]{"_id", EPubPageMapTable.COLUMN_SPINE_FILE, EPubPageMapTable.COLUMN_PAGE_START, EPubPageMapTable.COLUMN_PAGE_COUNT}, "book_id=?", new String[]{String.valueOf(j)}, null, null, null);
        if (cursorQuery.getCount() == 0) {
            cursorQuery.close();
            return null;
        }
        EPubPageMap ePubPageMap = new EPubPageMap();
        ePubPageMap.items = new HashMap();
        while (cursorQuery.moveToNext()) {
            String string = cursorQuery.getString(1);
            Item item = new Item();
            item.pageStart = cursorQuery.getInt(2);
            item.pageCount = cursorQuery.getInt(3);
            ePubPageMap.totalPageCount += item.pageCount;
            ePubPageMap.items.put(string, item);
        }
        cursorQuery.close();
        return ePubPageMap;
    }

    public static int countInputStream(InputStream inputStream) throws IOException {
        BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream, "UTF-8"));
        int i = 0;
        while (true) {
            boolean z = false;
            while (true) {
                int i2 = bufferedReader.read();
                if (i2 < 0) {
                    return i;
                }
                if (!z && i2 == 60) {
                    z = true;
                } else if (!z || i2 != 62) {
                    if (!z) {
                        i++;
                    }
                }
            }
        }
    }
}
