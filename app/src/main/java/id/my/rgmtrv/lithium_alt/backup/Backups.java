package id.my.rgmtrv.lithium_alt.backup;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;
import android.util.LongSparseArray;
import id.my.rgmtrv.lithium_alt.BuildConfig;
import id.my.rgmtrv.lithium_alt.db.AnnotationsTable;
import id.my.rgmtrv.lithium_alt.db.BookCategoryLinksTable;
import id.my.rgmtrv.lithium_alt.db.BookmarksTable;
import id.my.rgmtrv.lithium_alt.db.BooksTable;
import id.my.rgmtrv.lithium_alt.db.CategoriesTable;
import id.my.rgmtrv.lithium_alt.db.SyncBaseColumns;
import id.my.rgmtrv.lithium_alt.db.SyncDeletionsTable;
import id.my.rgmtrv.lithium_alt.db.ThemesTable;
import id.my.rgmtrv.lithium_alt.sync.SyncUtils;
import id.my.rgmtrv.lithium_alt.themes.ThemeManager;
import java.io.BufferedOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

public class Backups {
    public static final int ERR_GENERIC = 3;
    public static final int ERR_INVALID = 2;
    public static final int ERR_TOO_NEW = 1;
    public static final int OK = 0;
    private static final String TAG = "Backups";

    private static String emptyIfNull(String str) {
        return str != null ? str : "";
    }

    public static boolean createBackup(SQLiteDatabase sQLiteDatabase, OutputStream outputStream) {
        BackupProtos.Root.Builder builderNewBuilder = BackupProtos.Root.newBuilder();
        builderNewBuilder.setVersionCode(93);
        builderNewBuilder.setVersionName(BuildConfig.VERSION_NAME);
        LongSparseArray longSparseArray = new LongSparseArray();
        backupBooks(sQLiteDatabase, builderNewBuilder, longSparseArray);
        backupThemes(sQLiteDatabase, builderNewBuilder);
        backupCategories(sQLiteDatabase, builderNewBuilder, longSparseArray);
        BackupProtos.Root rootBuild = builderNewBuilder.build();
        try (ZipOutputStream zipOutputStream = new ZipOutputStream(new BufferedOutputStream(outputStream))) {
            zipOutputStream.putNextEntry(new ZipEntry("data"));
            zipOutputStream.write(rootBuild.toByteArray());
            zipOutputStream.closeEntry();
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Failed to create backup", e);
            return false;
        }
    }

    public static int restoreBackup(String str, SQLiteDatabase sQLiteDatabase, boolean z) {
        try {
            ZipFile zipFile = new ZipFile(str);
            ZipEntry entry = zipFile.getEntry("data");
            if (entry == null) {
                Log.e(TAG, "Backup missing data entry.");
                return 2;
            }
            try {
                InputStream inputStream = zipFile.getInputStream(entry);
                if (inputStream == null) {
                    Log.e(TAG, "Data stream was null");
                    return 3;
                }
                try {
                    BackupProtos.Root from = BackupProtos.Root.parseFrom(inputStream);
                    try {
                        zipFile.close();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                    return restoreBackup(from, sQLiteDatabase, z);
                } catch (IOException e2) {
                    Log.e(TAG, "Failed to parse data buffer.", e2);
                    return 2;
                }
            } catch (IOException e3) {
                e3.printStackTrace();
                return 3;
            }
        } catch (ZipException e4) {
            e4.printStackTrace();
            return 2;
        } catch (IOException e5) {
            e5.printStackTrace();
            return 3;
        }
    }

    public static int restoreBackup(BackupProtos.Root root, SQLiteDatabase sQLiteDatabase, boolean z) {
        if (root.getVersionCode() > 93) {
            return 1;
        }
        sQLiteDatabase.beginTransaction();
        try {
            HashMap map = new HashMap();
            if (!restoreBooks(sQLiteDatabase, root, map)) {
                return 3;
            }
            if (z && !restoreThemes(sQLiteDatabase, root)) {
                return 3;
            }
            if (!restoreCategories(sQLiteDatabase, root, map)) {
                return 3;
            }
            sQLiteDatabase.setTransactionSuccessful();
            return 0;
        } finally {
            sQLiteDatabase.endTransaction();
        }
    }

    private static void backupBooks(SQLiteDatabase sQLiteDatabase, BackupProtos.Root.Builder builder, LongSparseArray<String> longSparseArray) {
        Cursor cursorRawQuery = sQLiteDatabase.rawQuery("SELECT * FROM books", null);
        while (cursorRawQuery.moveToNext()) {
            long j = cursorRawQuery.getLong(cursorRawQuery.getColumnIndexOrThrow("_id"));
            BackupProtos.Book.Builder builderNewBuilder = BackupProtos.Book.newBuilder();
            builderNewBuilder.setHash(cursorRawQuery.getString(cursorRawQuery.getColumnIndexOrThrow(BooksTable.COLUMN_HASH)));
            builderNewBuilder.setCurrentPosition(emptyIfNull(cursorRawQuery.getString(cursorRawQuery.getColumnIndexOrThrow(BooksTable.COLUMN_CURRENT_POSITION))));
            boolean z = true;
            if (cursorRawQuery.getInt(cursorRawQuery.getColumnIndexOrThrow("hidden")) != 1) {
                z = false;
            }
            builderNewBuilder.setHidden(z);
            builderNewBuilder.setAddedDate(cursorRawQuery.getLong(cursorRawQuery.getColumnIndexOrThrow("added_date")));
            builderNewBuilder.setGroupAddedDate(cursorRawQuery.getLong(cursorRawQuery.getColumnIndexOrThrow(BooksTable.COLUMN_GROUP_ADDED_DATE)));
            builderNewBuilder.setLastOpenDate(cursorRawQuery.getLong(cursorRawQuery.getColumnIndexOrThrow(BooksTable.COLUMN_LAST_OPEN_DATE)));
            builderNewBuilder.setLibraryVersion(cursorRawQuery.getInt(cursorRawQuery.getColumnIndexOrThrow(BooksTable.COLUMN_LIBRARY_VERSION)));
            backupAnnotations(sQLiteDatabase, j, builderNewBuilder);
            backupBookmarks(sQLiteDatabase, j, builderNewBuilder);
            longSparseArray.put(j, builderNewBuilder.getHash());
            builder.addBook(builderNewBuilder);
        }
        cursorRawQuery.close();
    }

    private static boolean restoreBooks(SQLiteDatabase sQLiteDatabase, BackupProtos.Root root, Map<String, Long> map) {
        ArrayList<BackupProtos.Book> arrayList = new ArrayList(root.getBookList());
        Collections.sort(arrayList, new Comparator() { 
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return Backups.lambda$restoreBooks$0((BackupProtos.Book) obj, (BackupProtos.Book) obj2);
            }
        });
        for (BackupProtos.Book book : arrayList) {
            String hash = book.getHash();
            Cursor cursorQuery = sQLiteDatabase.query(BooksTable.TABLE_NAME, new String[]{"_id"}, "hash=?", new String[]{hash}, null, null, null);
            if (!cursorQuery.moveToNext()) {
                cursorQuery.close();
            } else {
                long j = cursorQuery.getLong(0);
                ContentValues contentValues = new ContentValues();
                contentValues.put(BooksTable.COLUMN_CURRENT_POSITION, nullIfEmpty(book.getCurrentPosition()));
                contentValues.put("hidden", Boolean.valueOf(book.getHidden()));
                contentValues.put("added_date", Long.valueOf(book.getAddedDate()));
                if (book.hasGroupAddedDate()) {
                    contentValues.put(BooksTable.COLUMN_GROUP_ADDED_DATE, Long.valueOf(book.getGroupAddedDate()));
                } else {
                    contentValues.put(BooksTable.COLUMN_GROUP_ADDED_DATE, Long.valueOf(book.getAddedDate()));
                }
                contentValues.put(BooksTable.COLUMN_LAST_OPEN_DATE, Long.valueOf(book.getLastOpenDate()));
                sQLiteDatabase.update(BooksTable.TABLE_NAME, contentValues, "_id=?", new String[]{Long.toString(j)});
                cursorQuery.close();
                boolean zContainsKey = true ^ map.containsKey(hash);
                if (!restoreAnnotations(sQLiteDatabase, j, book, zContainsKey) || !restoreBookmarks(sQLiteDatabase, j, book, zContainsKey)) {
                    return false;
                }
                map.put(hash, Long.valueOf(j));
            }
        }
        return true;
    }

    static  int lambda$restoreBooks$0(BackupProtos.Book book, BackupProtos.Book book2) {
        long lastOpenDate = book.getLastOpenDate();
        long lastOpenDate2 = book2.getLastOpenDate();
        if (lastOpenDate > lastOpenDate2) {
            return 1;
        }
        return lastOpenDate < lastOpenDate2 ? -1 : 0;
    }

    private static void backupAnnotations(SQLiteDatabase sQLiteDatabase, long j, BackupProtos.Book.Builder builder) {
        Cursor cursorQuery = sQLiteDatabase.query(AnnotationsTable.TABLE_NAME, null, "book_id=?", new String[]{Long.toString(j)}, null, null, null);
        while (cursorQuery.moveToNext()) {
            BackupProtos.Annotation.Builder builderNewBuilder = BackupProtos.Annotation.newBuilder();
            builderNewBuilder.setSyncId(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow(SyncBaseColumns._SYNC_ID)));
            builderNewBuilder.setUrl(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow("url")));
            builderNewBuilder.setRange(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow(AnnotationsTable.COLUMN_RANGE)));
            builderNewBuilder.setType(cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow(AnnotationsTable.COLUMN_TYPE)));
            builderNewBuilder.setTypeTimestamp(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(AnnotationsTable.COLUMN_TYPE_TIMESTAMP)));
            builderNewBuilder.setText(emptyIfNull(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow(AnnotationsTable.COLUMN_TEXT))));
            builderNewBuilder.setSectionTitle(emptyIfNull(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow("section_title"))));
            builderNewBuilder.setColor(cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow(AnnotationsTable.COLUMN_COLOR)));
            builderNewBuilder.setColorTimestamp(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(AnnotationsTable.COLUMN_COLOR_TIMESTAMP)));
            builderNewBuilder.setNote(emptyIfNull(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow(AnnotationsTable.COLUMN_NOTE))));
            builderNewBuilder.setNoteTimestamp(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(AnnotationsTable.COLUMN_NOTE_TIMESTAMP)));
            builderNewBuilder.setCreatedDate(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("created_date")));
            builderNewBuilder.setEditedDate(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(AnnotationsTable.COLUMN_EDITED_DATE)));
            builder.addAnnotation(builderNewBuilder);
        }
        cursorQuery.close();
    }

    private static boolean restoreAnnotations(SQLiteDatabase sQLiteDatabase, long j, BackupProtos.Book book, boolean z) {
        if (z) {
            SyncUtils.deleteAndMark(sQLiteDatabase, AnnotationsTable.TABLE_NAME, "book_id=?", new String[]{Long.toString(j)});
        }
        for (BackupProtos.Annotation annotation : book.getAnnotationList()) {
            ContentValues contentValues = new ContentValues();
            contentValues.put(SyncBaseColumns._SYNC_ID, newSyncIdIfNull(annotation.getSyncId()));
            contentValues.put("book_id", Long.valueOf(j));
            contentValues.put("url", annotation.getUrl());
            contentValues.put(AnnotationsTable.COLUMN_RANGE, annotation.getRange());
            contentValues.put(AnnotationsTable.COLUMN_TYPE, Integer.valueOf(annotation.getType()));
            contentValues.put(AnnotationsTable.COLUMN_TYPE_TIMESTAMP, Long.valueOf(annotation.getTypeTimestamp()));
            contentValues.put(AnnotationsTable.COLUMN_TEXT, nullIfEmpty(annotation.getText()));
            contentValues.put("section_title", nullIfEmpty(annotation.getSectionTitle()));
            contentValues.put(AnnotationsTable.COLUMN_COLOR, Integer.valueOf(annotation.getColor()));
            contentValues.put(AnnotationsTable.COLUMN_COLOR_TIMESTAMP, Long.valueOf(annotation.getColorTimestamp()));
            contentValues.put(AnnotationsTable.COLUMN_NOTE, nullIfEmpty(annotation.getNote()));
            contentValues.put(AnnotationsTable.COLUMN_NOTE_TIMESTAMP, Long.valueOf(annotation.getNoteTimestamp()));
            contentValues.put("created_date", Long.valueOf(annotation.getCreatedDate()));
            contentValues.put(AnnotationsTable.COLUMN_EDITED_DATE, Long.valueOf(annotation.getEditedDate()));
            removeSyncIdDeletion(sQLiteDatabase, annotation.getSyncId());
            if (sQLiteDatabase.insert(AnnotationsTable.TABLE_NAME, null, contentValues) == -1) {
                return false;
            }
        }
        return true;
    }

    private static void backupBookmarks(SQLiteDatabase sQLiteDatabase, long j, BackupProtos.Book.Builder builder) {
        Cursor cursorQuery = sQLiteDatabase.query(BookmarksTable.TABLE_NAME, null, "book_id=?", new String[]{Long.toString(j)}, null, null, null);
        while (cursorQuery.moveToNext()) {
            BackupProtos.Bookmark.Builder builderNewBuilder = BackupProtos.Bookmark.newBuilder();
            builderNewBuilder.setSyncId(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow(SyncBaseColumns._SYNC_ID)));
            builderNewBuilder.setPosition(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow("position")));
            builderNewBuilder.setSectionTitle(emptyIfNull(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow("section_title"))));
            builderNewBuilder.setPage(cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow(BookmarksTable.COLUMN_PAGE)));
            builderNewBuilder.setTimestamp(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("timestamp")));
            builder.addBookmark(builderNewBuilder);
        }
        cursorQuery.close();
    }

    private static boolean restoreBookmarks(SQLiteDatabase sQLiteDatabase, long j, BackupProtos.Book book, boolean z) {
        if (z) {
            SyncUtils.deleteAndMark(sQLiteDatabase, BookmarksTable.TABLE_NAME, "book_id=?", new String[]{Long.toString(j)});
        }
        for (BackupProtos.Bookmark bookmark : book.getBookmarkList()) {
            ContentValues contentValues = new ContentValues();
            contentValues.put(SyncBaseColumns._SYNC_ID, newSyncIdIfNull(bookmark.getSyncId()));
            contentValues.put("book_id", Long.valueOf(j));
            contentValues.put("position", bookmark.getPosition());
            contentValues.put("section_title", nullIfEmpty(bookmark.getSectionTitle()));
            contentValues.put(BookmarksTable.COLUMN_PAGE, Integer.valueOf(bookmark.getPage()));
            contentValues.put("timestamp", Long.valueOf(bookmark.getTimestamp()));
            removeSyncIdDeletion(sQLiteDatabase, bookmark.getSyncId());
            if (sQLiteDatabase.insert(BookmarksTable.TABLE_NAME, null, contentValues) == -1) {
                return false;
            }
        }
        return true;
    }

    private static void backupThemes(SQLiteDatabase sQLiteDatabase, BackupProtos.Root.Builder builder) {
        Cursor cursorQuery = sQLiteDatabase.query(ThemesTable.TABLE_NAME, null, null, null, null, null, null);
        while (cursorQuery.moveToNext()) {
            BackupProtos.Theme.Builder builderNewBuilder = BackupProtos.Theme.newBuilder();
            builderNewBuilder.setSyncId(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow(SyncBaseColumns._SYNC_ID)));
            builderNewBuilder.setName(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow("name")));
            builderNewBuilder.setCreatedDate(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("created_date")));
            builderNewBuilder.setModifiedDate(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("modified_date")));
            boolean z = false;
            builderNewBuilder.setBuiltin(cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow(ThemesTable.COLUMN_BUILTIN)) == 1);
            builderNewBuilder.setHidden(cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow("hidden")) == 1);
            builderNewBuilder.setPosition(cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow("position")));
            builderNewBuilder.setBgColor(cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow(ThemesTable.COLUMN_BG_COLOR)));
            builderNewBuilder.setBgColorTimestamp(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(ThemesTable.COLUMN_BG_COLOR_TIMESTAMP)));
            builderNewBuilder.setTextColor(cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow(ThemesTable.COLUMN_TEXT_COLOR)));
            builderNewBuilder.setTextColorTimestamp(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(ThemesTable.COLUMN_TEXT_COLOR_TIMESTAMP)));
            builderNewBuilder.setLinkColor(cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow(ThemesTable.COLUMN_LINK_COLOR)));
            builderNewBuilder.setLinkColorTimestamp(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(ThemesTable.COLUMN_LINK_COLOR_TIMESTAMP)));
            if (cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow(ThemesTable.COLUMN_USE_DARK_CHROME)) == 1) {
                z = true;
            }
            builderNewBuilder.setUseDarkChrome(z);
            builderNewBuilder.setUseDarkChromeTimestamp(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(ThemesTable.COLUMN_USE_DARK_CHROME_TIMESTAMP)));
            builder.addTheme(builderNewBuilder);
        }
        cursorQuery.close();
    }

    private static boolean restoreThemes(SQLiteDatabase sQLiteDatabase, BackupProtos.Root root) {
        SyncUtils.deleteAndMark(sQLiteDatabase, ThemesTable.TABLE_NAME, "builtin=0", null);
        sQLiteDatabase.delete(ThemesTable.TABLE_NAME, "builtin=1", null);
        boolean z = true;
        boolean z2 = true;
        boolean z3 = true;
        int i = 0;
        for (BackupProtos.Theme theme : root.getThemeList()) {
            ContentValues contentValues = new ContentValues();
            if (!theme.getBuiltin()) {
                if (theme.hasSyncId()) {
                    contentValues.put(SyncBaseColumns._SYNC_ID, theme.getSyncId());
                } else {
                    contentValues.put(SyncBaseColumns._SYNC_ID, SyncUtils.newSyncId());
                }
            } else {
                boolean zHasSyncId = theme.hasSyncId();
                String str = ThemesTable.SEPIA_SYNC_ID;
                if (zHasSyncId) {
                    String syncId = theme.getSyncId();
                    if (ThemesTable.NIGHT_AMOLED_SYNC_ID.equals(syncId)) {
                        z = false;
                    } else if (ThemesTable.NIGHT_SYNC_ID.equals(syncId)) {
                        z2 = false;
                    } else if (ThemesTable.SEPIA_SYNC_ID.equals(syncId)) {
                        z3 = false;
                    }
                    contentValues.put(SyncBaseColumns._SYNC_ID, theme.getSyncId());
                } else {
                    i++;
                    if (i == 1) {
                        str = ThemesTable.NIGHT_AMOLED_SYNC_ID;
                        z = false;
                    } else if (i == 2) {
                        str = ThemesTable.NIGHT_SYNC_ID;
                        z2 = false;
                    } else {
                        z3 = false;
                    }
                    contentValues.put(SyncBaseColumns._SYNC_ID, str);
                }
            }
            contentValues.put("name", theme.getName());
            contentValues.put("created_date", Long.valueOf(theme.getCreatedDate()));
            contentValues.put("modified_date", Long.valueOf(theme.getModifiedDate()));
            contentValues.put(ThemesTable.COLUMN_BUILTIN, Boolean.valueOf(theme.getBuiltin()));
            contentValues.put("hidden", Boolean.valueOf(theme.getHidden()));
            contentValues.put("position", Integer.valueOf(theme.getPosition()));
            contentValues.put(ThemesTable.COLUMN_BG_COLOR, Integer.valueOf(theme.getBgColor()));
            contentValues.put(ThemesTable.COLUMN_BG_COLOR_TIMESTAMP, Long.valueOf(theme.getBgColorTimestamp()));
            contentValues.put(ThemesTable.COLUMN_TEXT_COLOR, Integer.valueOf(theme.getTextColor()));
            contentValues.put(ThemesTable.COLUMN_TEXT_COLOR_TIMESTAMP, Long.valueOf(theme.getTextColorTimestamp()));
            contentValues.put(ThemesTable.COLUMN_LINK_COLOR, Integer.valueOf(theme.getLinkColor()));
            contentValues.put(ThemesTable.COLUMN_LINK_COLOR_TIMESTAMP, Long.valueOf(theme.getLinkColorTimestamp()));
            contentValues.put(ThemesTable.COLUMN_USE_DARK_CHROME, Boolean.valueOf(theme.getUseDarkChrome()));
            contentValues.put(ThemesTable.COLUMN_USE_DARK_CHROME_TIMESTAMP, Long.valueOf(theme.getUseDarkChromeTimestamp()));
            if (!theme.getBuiltin()) {
                removeSyncIdDeletion(sQLiteDatabase, theme.getSyncId());
            }
            if (sQLiteDatabase.insert(ThemesTable.TABLE_NAME, null, contentValues) == -1) {
                return false;
            }
        }
        if (root.getVersionCode() <= 82) {
            ThemeManager.removeDuplicatedBuiltinThemes(sQLiteDatabase);
        }
        ThemeManager.addBuiltinThemesAsHidden(sQLiteDatabase, z, z2, z3);
        return true;
    }

    private static void backupCategories(SQLiteDatabase sQLiteDatabase, BackupProtos.Root.Builder builder, LongSparseArray<String> longSparseArray) {
        Cursor cursorQuery = sQLiteDatabase.query(CategoriesTable.TABLE_NAME, null, null, null, null, null, null);
        while (cursorQuery.moveToNext()) {
            long j = cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("_id"));
            BackupProtos.Category.Builder builderNewBuilder = BackupProtos.Category.newBuilder();
            builderNewBuilder.setSyncId(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow(SyncBaseColumns._SYNC_ID)));
            builderNewBuilder.setName(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow("name")));
            builderNewBuilder.setCreatedDate(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("created_date")));
            builderNewBuilder.setModifiedDate(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("modified_date")));
            Cursor cursorQuery2 = sQLiteDatabase.query(BookCategoryLinksTable.TABLE_NAME, null, "category_id=?", new String[]{Long.toString(j)}, null, null, null);
            while (cursorQuery2.moveToNext()) {
                String string = cursorQuery2.getString(cursorQuery2.getColumnIndexOrThrow(SyncBaseColumns._SYNC_ID));
                String str = longSparseArray.get(cursorQuery2.getLong(cursorQuery2.getColumnIndexOrThrow("book_id")));
                if (str != null) {
                    builderNewBuilder.addBookLink(BackupProtos.BookCategoryLink.newBuilder().setSyncId(string).setBookHash(str).build());
                }
            }
            cursorQuery2.close();
            builder.addCategory(builderNewBuilder);
        }
        cursorQuery.close();
    }

    private static boolean restoreCategories(SQLiteDatabase sQLiteDatabase, BackupProtos.Root root, Map<String, Long> map) {
        SyncUtils.deleteAndMark(sQLiteDatabase, CategoriesTable.TABLE_NAME, null, null);
        SyncUtils.deleteAndMark(sQLiteDatabase, BookCategoryLinksTable.TABLE_NAME, null, null);
        for (BackupProtos.Category category : root.getCategoryList()) {
            ContentValues contentValues = new ContentValues();
            contentValues.put(SyncBaseColumns._SYNC_ID, newSyncIdIfNull(category.getSyncId()));
            contentValues.put("name", category.getName());
            contentValues.put("created_date", Long.valueOf(category.getCreatedDate()));
            contentValues.put("modified_date", Long.valueOf(category.getModifiedDate()));
            removeSyncIdDeletion(sQLiteDatabase, category.getSyncId());
            long jInsert = sQLiteDatabase.insert(CategoriesTable.TABLE_NAME, null, contentValues);
            if (jInsert == -1) {
                return false;
            }
            for (BackupProtos.BookCategoryLink bookCategoryLink : category.getBookLinkList()) {
                contentValues.clear();
                contentValues.put(SyncBaseColumns._SYNC_ID, bookCategoryLink.getSyncId());
                contentValues.put(BookCategoryLinksTable.COLUMN_CATEGORY_ID, Long.valueOf(jInsert));
                contentValues.put("book_id", map.get(bookCategoryLink.getBookHash()));
                removeSyncIdDeletion(sQLiteDatabase, bookCategoryLink.getSyncId());
                if (sQLiteDatabase.insert(BookCategoryLinksTable.TABLE_NAME, null, contentValues) == -1) {
                    return false;
                }
            }
            for (String str : category.getBookHashList()) {
                contentValues.clear();
                contentValues.put(SyncBaseColumns._SYNC_ID, SyncUtils.newSyncId());
                contentValues.put(BookCategoryLinksTable.COLUMN_CATEGORY_ID, Long.valueOf(jInsert));
                contentValues.put("book_id", map.get(str));
                if (sQLiteDatabase.insert(BookCategoryLinksTable.TABLE_NAME, null, contentValues) == -1) {
                    return false;
                }
            }
        }
        return true;
    }

    private static String nullIfEmpty(String str) {
        if (str.isEmpty()) {
            return null;
        }
        return str;
    }

    private static String newSyncIdIfNull(String str) {
        return str != null ? str : SyncUtils.newSyncId();
    }

    private static void removeSyncIdDeletion(SQLiteDatabase sQLiteDatabase, String str) {
        if (str == null) {
            return;
        }
        sQLiteDatabase.delete(SyncDeletionsTable.TABLE_NAME, "sync_id=?", new String[]{str});
    }
}
