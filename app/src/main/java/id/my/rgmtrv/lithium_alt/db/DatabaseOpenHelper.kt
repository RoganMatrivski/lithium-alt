package id.my.rgmtrv.lithium_alt.db

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import id.my.rgmtrv.lithium_alt.content.EPubBookView
import id.my.rgmtrv.lithium_alt.sync.SyncUtils
import id.my.rgmtrv.lithium_alt.themes.ThemeManager

class DatabaseOpenHelper @JvmOverloads constructor(
    context: Context,
    name: String? = DATABASE_NAME
) : SQLiteOpenHelper(context, name, null, DATABASE_VERSION) {

    override fun onCreate(sQLiteDatabase: SQLiteDatabase) {
        sQLiteDatabase.execSQL(SQL_CREATE_TABLE_BOOKS)
        sQLiteDatabase.execSQL(SQL_CREATE_TABLE_HIGHLIGHTS)
        sQLiteDatabase.execSQL(SQL_CREATE_INDEX_HIGHLIGHTS_BOOK_ID)
        sQLiteDatabase.execSQL(SQL_CREATE_INDEX_HIGHLIGHTS_URL)
        sQLiteDatabase.execSQL(SQL_CREATE_TABLE_CATEGORIES)
        sQLiteDatabase.execSQL(SQL_CREATE_TABLE_BOOK_CATEGORY_LINKS)
        sQLiteDatabase.execSQL(SQL_CREATE_INDEX_BOOK_CATEGORY_LINKS_BOOK_ID)
        sQLiteDatabase.execSQL(SQL_CREATE_INDEX_BOOK_CATEGORY_LINKS_CATEGORY_ID)
        sQLiteDatabase.execSQL(SQL_CREATE_TRIGGER_DELETE_CATEGORY)
        sQLiteDatabase.execSQL(SQL_CREATE_TABLE_BOOKMARKS)
        sQLiteDatabase.execSQL(SQL_CREATE_TABLE_EPUB_PAGE_MAP)
        sQLiteDatabase.execSQL(SQL_CREATE_TABLE_SCAN_FAILURES)
        sQLiteDatabase.execSQL(SQL_CREATE_TABLE_THEMES)
        sQLiteDatabase.execSQL(SQL_CREATE_TABLE_SEARCH_HISTORY)
        sQLiteDatabase.execSQL(SQL_CREATE_TABLE_SYNC_DEVICES)
        sQLiteDatabase.execSQL(SQL_CREATE_TABLE_SYNC_DELETIONS)
        sQLiteDatabase.execSQL(SQL_CREATE_INDEX_SYNC_DELETIONS_SYNC_ID)
        sQLiteDatabase.execSQL(SQL_CREATE_TABLE_LIBRARY_FOLDERS)
        sQLiteDatabase.execSQL(SQL_CREATE_TABLE_CLOUD_STORAGE_CONFIGS)
        ThemeManager.createBuiltinThemes(sQLiteDatabase, false)
        addSyncIdIndex(sQLiteDatabase, AnnotationsTable.TABLE_NAME)
        addSyncIdIndex(sQLiteDatabase, BookmarksTable.TABLE_NAME)
        addSyncIdIndex(sQLiteDatabase, CategoriesTable.TABLE_NAME)
        addSyncIdIndex(sQLiteDatabase, BookCategoryLinksTable.TABLE_NAME)
    }

    override fun onUpgrade(sQLiteDatabase: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 4) {
            sQLiteDatabase.execSQL(SQL_CREATE_TABLE_HIGHLIGHTS)
            sQLiteDatabase.execSQL(SQL_CREATE_INDEX_HIGHLIGHTS_BOOK_ID)
            sQLiteDatabase.execSQL(SQL_CREATE_INDEX_HIGHLIGHTS_URL)
        }
        if (oldVersion < 6) {
            sQLiteDatabase.execSQL("ALTER TABLE books ADD COLUMN added_date integer")
            sQLiteDatabase.execSQL("ALTER TABLE books ADD COLUMN last_open_date integer default 0")
        }
        if (oldVersion < 8) {
            sQLiteDatabase.execSQL(SQL_CREATE_TABLE_CATEGORIES)
            sQLiteDatabase.execSQL(SQL_CREATE_TABLE_BOOK_CATEGORY_LINKS)
            sQLiteDatabase.execSQL(SQL_CREATE_INDEX_BOOK_CATEGORY_LINKS_BOOK_ID)
            sQLiteDatabase.execSQL(SQL_CREATE_INDEX_BOOK_CATEGORY_LINKS_CATEGORY_ID)
        }
        if (oldVersion < 9) {
            sQLiteDatabase.execSQL("ALTER TABLE books ADD COLUMN current_progress integer default 0")
        }
        if (oldVersion < 10) {
            sQLiteDatabase.execSQL(SQL_CREATE_TRIGGER_DELETE_CATEGORY)
        }
        if (oldVersion < 11) {
            sQLiteDatabase.execSQL("ALTER TABLE books ADD COLUMN hash text default null")
        }
        if (oldVersion < 12) {
            sQLiteDatabase.execSQL("ALTER TABLE books ADD COLUMN copied integer default 0")
        }
        if (oldVersion < 13) {
            sQLiteDatabase.execSQL("UPDATE highlights SET type=1,color=16219260 WHERE color=-1")
        }
        if (oldVersion < 14) {
            sQLiteDatabase.execSQL("ALTER TABLE books ADD COLUMN folder text default null")
            sQLiteDatabase.rawQuery("SELECT _id,file_path FROM books", null).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    val filePath = cursor.getString(1)
                    val folder = filePath.substring(0, filePath.lastIndexOf("/"))
                    val cv = ContentValues().apply { put("folder", folder) }
                    sQLiteDatabase.update(BooksTable.TABLE_NAME, cv, "_id=?", arrayOf(id.toString()))
                }
            }
        }
        if (oldVersion < 15) {
            sQLiteDatabase.execSQL("ALTER TABLE books ADD COLUMN current_position text")
            sQLiteDatabase.query(
                BooksTable.TABLE_NAME,
                arrayOf("_id", BooksTable.Deprecated.COLUMN_CURRENT_FILE, BooksTable.Deprecated.COLUMN_CURRENT_PROGRESS),
                null, null, null, null, null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    val file = cursor.getString(1)
                    val progress = cursor.getFloat(2)
                    if (file != null) {
                        val cv = ContentValues().apply {
                            put(BooksTable.COLUMN_CURRENT_POSITION, EPubBookView.convertOldPosition(file, progress))
                        }
                        sQLiteDatabase.update(BooksTable.TABLE_NAME, cv, "_id=?", arrayOf(id.toString()))
                    }
                }
            }
        }
        if (oldVersion < 16) {
            sQLiteDatabase.execSQL(SQL_CREATE_TABLE_BOOKMARKS)
        }
        if (oldVersion < 17) {
            sQLiteDatabase.execSQL(SQL_CREATE_TABLE_EPUB_PAGE_MAP)
        }
        if (oldVersion in 16..17) {
            sQLiteDatabase.execSQL("ALTER TABLE bookmarks ADD COLUMN page integer default -1")
        }
        if (oldVersion in 4..18) {
            sQLiteDatabase.execSQL("ALTER TABLE highlights ADD COLUMN selected_text text default null")
            sQLiteDatabase.execSQL("ALTER TABLE highlights ADD COLUMN section_title text default null")
        }
        if (oldVersion < 20) {
            sQLiteDatabase.query(
                BooksTable.TABLE_NAME,
                arrayOf("_id", BooksTable.COLUMN_TITLE, "file_path"),
                null, null, null, null, null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    if (cursor.getString(1).trim().isEmpty()) {
                        val filePath = cursor.getString(2)
                        val fileName = filePath.substring(filePath.lastIndexOf("/") + 1)
                        val title = fileName.substring(0, fileName.lastIndexOf(".epub"))
                        val cv = ContentValues().apply { put(BooksTable.COLUMN_TITLE, title) }
                        sQLiteDatabase.update(BooksTable.TABLE_NAME, cv, "_id=?", arrayOf(id.toString()))
                    }
                }
            }
        }
        if (oldVersion < 21) {
            sQLiteDatabase.execSQL(SQL_CREATE_TABLE_SCAN_FAILURES)
        }
        if (oldVersion < 22) {
            sQLiteDatabase.execSQL("ALTER TABLE books ADD COLUMN library_version integer default 3")
            val cv = ContentValues().apply { put(BooksTable.COLUMN_LIBRARY_VERSION, 0) }
            sQLiteDatabase.update(BooksTable.TABLE_NAME, cv, null, null)
        }
        if (oldVersion < 23) {
            sQLiteDatabase.execSQL(SQL_CREATE_TABLE_THEMES)
            ThemeManager.createBuiltinThemes(sQLiteDatabase, false)
        }
        if (oldVersion < 24) {
            sQLiteDatabase.execSQL(SQL_CREATE_TABLE_SEARCH_HISTORY)
        }
        if (oldVersion < 25) {
            sQLiteDatabase.execSQL("ALTER TABLE books ADD COLUMN group_added_date integer default 0")
            sQLiteDatabase.execSQL("UPDATE books SET group_added_date = added_date WHERE group_added_date = 0")
        }
        if (oldVersion < 26) {
            sQLiteDatabase.execSQL(SQL_CREATE_TABLE_SYNC_DEVICES)
            sQLiteDatabase.execSQL(SQL_CREATE_TABLE_SYNC_DELETIONS)
            sQLiteDatabase.execSQL(SQL_CREATE_INDEX_SYNC_DELETIONS_SYNC_ID)
        }
        if (oldVersion in 4..26) {
            sQLiteDatabase.beginTransaction()
            try {
                makeTableSyncable(sQLiteDatabase, AnnotationsTable.TABLE_NAME)
                sQLiteDatabase.execSQL("ALTER TABLE highlights ADD COLUMN type_timestamp integer default 0")
                sQLiteDatabase.execSQL("ALTER TABLE highlights ADD COLUMN color_timestamp integer default 0")
                sQLiteDatabase.execSQL("ALTER TABLE highlights ADD COLUMN note_timestamp integer default 0")
                sQLiteDatabase.setTransactionSuccessful()
            } finally {
                sQLiteDatabase.endTransaction()
            }
        }
        if (oldVersion in 16..27) {
            makeTableSyncable(sQLiteDatabase, BookmarksTable.TABLE_NAME)
        }
        if (oldVersion in 8..28) {
            sQLiteDatabase.beginTransaction()
            try {
                makeTableSyncable(sQLiteDatabase, CategoriesTable.TABLE_NAME)
                makeTableSyncable(sQLiteDatabase, BookCategoryLinksTable.TABLE_NAME)
                sQLiteDatabase.execSQL("ALTER TABLE categories ADD COLUMN modified_date integer default 0")
                sQLiteDatabase.setTransactionSuccessful()
            } finally {
                sQLiteDatabase.endTransaction()
            }
        }
        if (oldVersion in 23..29) {
            sQLiteDatabase.beginTransaction()
            try {
                sQLiteDatabase.execSQL("ALTER TABLE themes ADD COLUMN _sync_id text")
                sQLiteDatabase.execSQL("ALTER TABLE themes ADD COLUMN bg_color_timestamp integer default 0")
                sQLiteDatabase.execSQL("ALTER TABLE themes ADD COLUMN text_color_timestamp integer default 0")
                sQLiteDatabase.execSQL("ALTER TABLE themes ADD COLUMN link_color_timestamp integer default 0")
                sQLiteDatabase.execSQL("ALTER TABLE themes ADD COLUMN use_dark_chrome_timestamp integer default 0")
                addSyncIdIndex(sQLiteDatabase, ThemesTable.TABLE_NAME)

                var amoledMissing = true
                var nightMissing = true
                var sepiaMissing = true
                var builtinCount = 0

                sQLiteDatabase.rawQuery("SELECT _id,builtin FROM themes ORDER BY _id ASC", null).use { cursor ->
                    val cv = ContentValues()
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(0)
                        val isBuiltin = cursor.getInt(1) == 1
                        val syncId: String
                        if (!isBuiltin) {
                            syncId = SyncUtils.newSyncId()
                        } else {
                            builtinCount++
                            syncId = when (builtinCount) {
                                1 -> {
                                    amoledMissing = false
                                    ThemesTable.NIGHT_AMOLED_SYNC_ID
                                }
                                2 -> {
                                    nightMissing = false
                                    ThemesTable.NIGHT_SYNC_ID
                                }
                                else -> {
                                    sepiaMissing = false
                                    ThemesTable.SEPIA_SYNC_ID
                                }
                            }
                        }
                        cv.put(SyncBaseColumns._SYNC_ID, syncId)
                        sQLiteDatabase.update(ThemesTable.TABLE_NAME, cv, "_id=?", arrayOf(id.toString()))
                        cv.clear()
                    }
                }
                ThemeManager.addBuiltinThemesAsHidden(sQLiteDatabase, amoledMissing, nightMissing, sepiaMissing)
                sQLiteDatabase.setTransactionSuccessful()
            } finally {
                sQLiteDatabase.endTransaction()
            }
        }
        if (oldVersion < 31) {
            sQLiteDatabase.beginTransaction()
            try {
                sQLiteDatabase.execSQL("ALTER TABLE books ADD COLUMN current_position_timestamp integer default 0")
                sQLiteDatabase.execSQL("UPDATE books SET current_position_timestamp = last_open_date")
                sQLiteDatabase.setTransactionSuccessful()
            } finally {
                sQLiteDatabase.endTransaction()
            }
        }
        if (oldVersion < 32) {
            sQLiteDatabase.execSQL("UPDATE sync_devices SET last_timestamp=0")
        }
        if (oldVersion < 33) {
            ThemeManager.removeDuplicatedBuiltinThemes(sQLiteDatabase)
        }
        if (oldVersion < 34) {
            sQLiteDatabase.execSQL(SQL_CREATE_TABLE_LIBRARY_FOLDERS)
        }
        if (oldVersion < 35) {
            sQLiteDatabase.execSQL(SQL_CREATE_TABLE_CLOUD_STORAGE_CONFIGS)
        }
    }

    companion object {
        private const val DATABASE_NAME = "lithium.db"
        const val DATABASE_VERSION = 35
        private const val SQL_CREATE_INDEX_BOOK_CATEGORY_LINKS_BOOK_ID = "CREATE INDEX index_catlinks_book_id ON book_category_links (book_id);"
        private const val SQL_CREATE_INDEX_BOOK_CATEGORY_LINKS_CATEGORY_ID = "CREATE INDEX index_catlinks_category_id ON book_category_links (category_id);"
        private const val SQL_CREATE_INDEX_HIGHLIGHTS_BOOK_ID = "CREATE INDEX index_anno_book_id ON highlights (book_id);"
        private const val SQL_CREATE_INDEX_HIGHLIGHTS_URL = "CREATE INDEX index_anno_url ON highlights (url);"
        private const val SQL_CREATE_INDEX_SYNC_DELETIONS_SYNC_ID = "CREATE INDEX index_sync_deletions_sync_id ON sync_deletions (sync_id);"
        private const val SQL_CREATE_TABLE_BOOKMARKS = "CREATE TABLE bookmarks (_id integer primary key,_sync_id text,book_id integer,position text,section_title text,page integer,timestamp integer);"
        private const val SQL_CREATE_TABLE_BOOKS = "CREATE TABLE books (_id integer primary key,file_path text,folder text,title text,creator text,cover text,current_position text,current_position_timestamp integer default 0,cover_bg integer default -2,hidden integer default 0,added_date integer,group_added_date integer,last_open_date integer default 0,hash text default null,copied integer default 0,library_version integer default 3);"
        private const val SQL_CREATE_TABLE_BOOK_CATEGORY_LINKS = "CREATE TABLE book_category_links (_id integer primary key,_sync_id text,book_id integer,category_id integer);"
        private const val SQL_CREATE_TABLE_CATEGORIES = "CREATE TABLE categories (_id integer primary key,_sync_id text,name text,created_date integer,modified_date integer);"
        private const val SQL_CREATE_TABLE_CLOUD_STORAGE_CONFIGS = "CREATE TABLE cloud_storage_configs (_id integer primary key,name text,type text,endpoint text,region text,bucket text,prefix text,access_key text,secret_key text,path_style integer default 0,created_date integer,last_sync_date integer default 0);"
        private const val SQL_CREATE_TABLE_EPUB_PAGE_MAP = "CREATE TABLE epub_page_map (_id integer primary key,book_id integer,spine_file text,page_start integer,page_count integer);"
        private const val SQL_CREATE_TABLE_HIGHLIGHTS = "CREATE TABLE highlights (_id integer primary key,_sync_id text,book_id integer,url text,range text,type integer,type_timestamp integer,selected_text text,section_title text,color integer,color_timestamp integer,note text default null,note_timestamp integer,created_date integer,edited_date integer default 0);"
        private const val SQL_CREATE_TABLE_LIBRARY_FOLDERS = "CREATE TABLE library_folders (_id integer primary key,folder text);"
        private const val SQL_CREATE_TABLE_SCAN_FAILURES = "CREATE TABLE scan_failures (_id integer primary key,file_path text,last_attempt_ver integer);"
        private const val SQL_CREATE_TABLE_SEARCH_HISTORY = "CREATE TABLE search_history (_id integer primary key,query text,field text,last_search integer);"
        private const val SQL_CREATE_TABLE_SYNC_DELETIONS = "CREATE TABLE sync_deletions (_id integer primary key,table_name text,sync_id text,device_id text,timestamp integer);"
        private const val SQL_CREATE_TABLE_SYNC_DEVICES = "CREATE TABLE sync_devices (_id integer primary key,device_id text,model text,added_date integer,last_timestamp integer);"
        private const val SQL_CREATE_TABLE_THEMES = "CREATE TABLE themes (_id integer primary key,_sync_id text,name text,created_date integer,modified_date integer,builtin integer default 0,hidden integer default 0,position integer,bg_color integer,bg_color_timestamp integer,text_color integer,text_color_timestamp integer,link_color integer,link_color_timestamp integer,use_dark_chrome integer,use_dark_chrome_timestamp integer);"
        private const val SQL_CREATE_TRIGGER_DELETE_CATEGORY = "CREATE TRIGGER delete_category_clear_books AFTER DELETE ON categories FOR EACH ROW BEGIN DELETE FROM book_category_links WHERE category_id = OLD._id; END"

        @JvmStatic
        fun makeTableSyncable(sQLiteDatabase: SQLiteDatabase, tableName: String) {
            sQLiteDatabase.beginTransaction()
            try {
                sQLiteDatabase.execSQL("ALTER TABLE $tableName ADD COLUMN ${SyncBaseColumns._SYNC_ID} text")
                addSyncIdIndex(sQLiteDatabase, tableName)
                sQLiteDatabase.rawQuery("SELECT _id FROM $tableName", null).use { cursor ->
                    val cv = ContentValues()
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(0)
                        cv.put(SyncBaseColumns._SYNC_ID, SyncUtils.newSyncId())
                        sQLiteDatabase.update(tableName, cv, "_id=?", arrayOf(id.toString()))
                        cv.clear()
                    }
                }
                sQLiteDatabase.setTransactionSuccessful()
            } finally {
                sQLiteDatabase.endTransaction()
            }
        }

        @JvmStatic
        fun addSyncIdIndex(sQLiteDatabase: SQLiteDatabase, tableName: String) {
            sQLiteDatabase.execSQL("CREATE INDEX index_${tableName}_sync_id ON $tableName (${SyncBaseColumns._SYNC_ID})")
        }
    }
}
