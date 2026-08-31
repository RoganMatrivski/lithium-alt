package id.my.rgmtrv.lithium_alt.backup

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import androidx.collection.LongSparseArray
import id.my.rgmtrv.lithium_alt.BuildConfig
import id.my.rgmtrv.lithium_alt.db.AnnotationsTable
import id.my.rgmtrv.lithium_alt.db.BookCategoryLinksTable
import id.my.rgmtrv.lithium_alt.db.BookmarksTable
import id.my.rgmtrv.lithium_alt.db.BooksTable
import id.my.rgmtrv.lithium_alt.db.CategoriesTable
import id.my.rgmtrv.lithium_alt.db.SyncBaseColumns
import id.my.rgmtrv.lithium_alt.db.SyncDeletionsTable
import id.my.rgmtrv.lithium_alt.db.ThemesTable
import id.my.rgmtrv.lithium_alt.sync.SyncUtils
import id.my.rgmtrv.lithium_alt.themes.ThemeManager
import java.io.BufferedOutputStream
import java.io.IOException
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

object Backups {
    const val OK = 0
    const val ERR_TOO_NEW = 1
    const val ERR_INVALID = 2
    const val ERR_GENERIC = 3
    private const val TAG = "Backups"

    private fun emptyIfNull(str: String?): String = str ?: ""

    @JvmStatic
    fun createBackup(sQLiteDatabase: SQLiteDatabase, outputStream: OutputStream): Boolean {
        val builderNewBuilder = BackupProtos.Root.newBuilder()
        builderNewBuilder.setVersionCode(93)
        builderNewBuilder.setVersionName(BuildConfig.VERSION_NAME)
        val longSparseArray = LongSparseArray<String>()
        backupBooks(sQLiteDatabase, builderNewBuilder, longSparseArray)
        backupThemes(sQLiteDatabase, builderNewBuilder)
        backupCategories(sQLiteDatabase, builderNewBuilder, longSparseArray)
        val rootBuild = builderNewBuilder.build()
        return try {
            ZipOutputStream(BufferedOutputStream(outputStream)).use { zipOutputStream ->
                zipOutputStream.putNextEntry(ZipEntry("data"))
                zipOutputStream.write(rootBuild.toByteArray())
                zipOutputStream.closeEntry()
            }
            true
        } catch (e: IOException) {
            Log.e(TAG, "Failed to create backup", e)
            false
        }
    }

    @JvmStatic
    fun restoreBackup(path: String, sQLiteDatabase: SQLiteDatabase, restoreThemes: Boolean): Int {
        return try {
            val zipFile = ZipFile(path)
            val entry = zipFile.getEntry("data")
            if (entry == null) {
                Log.e(TAG, "Backup missing data entry.")
                try {
                    zipFile.close()
                } catch (e: IOException) {
                    e.printStackTrace()
                }
                return ERR_INVALID
            }
            val inputStream = zipFile.getInputStream(entry)
            if (inputStream == null) {
                Log.e(TAG, "Data stream was null")
                try {
                    zipFile.close()
                } catch (e: IOException) {
                    e.printStackTrace()
                }
                return ERR_GENERIC
            }
            val from: BackupProtos.Root = try {
                BackupProtos.Root.parseFrom(inputStream)
            } catch (e2: IOException) {
                Log.e(TAG, "Failed to parse data buffer.", e2)
                return ERR_INVALID
            } finally {
                try {
                    zipFile.close()
                } catch (e: IOException) {
                    e.printStackTrace()
                }
            }
            restoreBackup(from, sQLiteDatabase, restoreThemes)
        } catch (e4: ZipException) {
            e4.printStackTrace()
            ERR_INVALID
        } catch (e5: IOException) {
            e5.printStackTrace()
            ERR_GENERIC
        }
    }

    @JvmStatic
    fun restoreBackup(root: BackupProtos.Root, sQLiteDatabase: SQLiteDatabase, restoreThemesFlag: Boolean): Int {
        if (root.versionCode > 93) {
            return ERR_TOO_NEW
        }
        sQLiteDatabase.beginTransaction()
        return try {
            val map = HashMap<String, Long>()
            if (!restoreBooks(sQLiteDatabase, root, map)) {
                return ERR_GENERIC
            }
            if (restoreThemesFlag && !restoreThemes(sQLiteDatabase, root)) {
                return ERR_GENERIC
            }
            if (!restoreCategories(sQLiteDatabase, root, map)) {
                return ERR_GENERIC
            }
            sQLiteDatabase.setTransactionSuccessful()
            OK
        } finally {
            sQLiteDatabase.endTransaction()
        }
    }

    private fun backupBooks(sQLiteDatabase: SQLiteDatabase, builder: BackupProtos.Root.Builder, longSparseArray: LongSparseArray<String>) {
        sQLiteDatabase.rawQuery("SELECT * FROM books", null).use { cursorRawQuery ->
            while (cursorRawQuery.moveToNext()) {
                val j = cursorRawQuery.getLong(cursorRawQuery.getColumnIndexOrThrow("_id"))
                val builderNewBuilder = BackupProtos.Book.newBuilder()
                builderNewBuilder.setHash(cursorRawQuery.getString(cursorRawQuery.getColumnIndexOrThrow(BooksTable.COLUMN_HASH)))
                builderNewBuilder.setCurrentPosition(emptyIfNull(cursorRawQuery.getString(cursorRawQuery.getColumnIndexOrThrow(BooksTable.COLUMN_CURRENT_POSITION))))
                val z = cursorRawQuery.getInt(cursorRawQuery.getColumnIndexOrThrow("hidden")) == 1
                builderNewBuilder.setHidden(z)
                builderNewBuilder.setAddedDate(cursorRawQuery.getLong(cursorRawQuery.getColumnIndexOrThrow("added_date")))
                builderNewBuilder.setGroupAddedDate(cursorRawQuery.getLong(cursorRawQuery.getColumnIndexOrThrow(BooksTable.COLUMN_GROUP_ADDED_DATE)))
                builderNewBuilder.setLastOpenDate(cursorRawQuery.getLong(cursorRawQuery.getColumnIndexOrThrow(BooksTable.COLUMN_LAST_OPEN_DATE)))
                builderNewBuilder.setLibraryVersion(cursorRawQuery.getInt(cursorRawQuery.getColumnIndexOrThrow(BooksTable.COLUMN_LIBRARY_VERSION)))
                backupAnnotations(sQLiteDatabase, j, builderNewBuilder)
                backupBookmarks(sQLiteDatabase, j, builderNewBuilder)
                longSparseArray.put(j, builderNewBuilder.hash)
                builder.addBook(builderNewBuilder)
            }
        }
    }

    private fun restoreBooks(sQLiteDatabase: SQLiteDatabase, root: BackupProtos.Root, map: MutableMap<String, Long>): Boolean {
        val arrayList = ArrayList(root.bookList)
        arrayList.sortWith { b1, b2 ->
            b1.lastOpenDate.compareTo(b2.lastOpenDate)
        }
        for (book in arrayList) {
            val hash = book.hash
            val cursorQuery = sQLiteDatabase.query(BooksTable.TABLE_NAME, arrayOf("_id"), "hash=?", arrayOf(hash), null, null, null)
            if (!cursorQuery.moveToNext()) {
                cursorQuery.close()
            } else {
                val j = cursorQuery.getLong(0)
                cursorQuery.close()
                val contentValues = ContentValues().apply {
                    put(BooksTable.COLUMN_CURRENT_POSITION, nullIfEmpty(book.currentPosition))
                    put("hidden", book.hidden)
                    put("added_date", book.addedDate)
                    if (book.hasGroupAddedDate()) {
                        put(BooksTable.COLUMN_GROUP_ADDED_DATE, book.groupAddedDate)
                    } else {
                        put(BooksTable.COLUMN_GROUP_ADDED_DATE, book.addedDate)
                    }
                    put(BooksTable.COLUMN_LAST_OPEN_DATE, book.lastOpenDate)
                }
                sQLiteDatabase.update(BooksTable.TABLE_NAME, contentValues, "_id=?", arrayOf(j.toString()))
                val zContainsKey = !map.containsKey(hash)
                if (!restoreAnnotations(sQLiteDatabase, j, book, zContainsKey) || !restoreBookmarks(sQLiteDatabase, j, book, zContainsKey)) {
                    return false
                }
                map[hash] = j
            }
        }
        return true
    }

    private fun backupAnnotations(sQLiteDatabase: SQLiteDatabase, j: Long, builder: BackupProtos.Book.Builder) {
        sQLiteDatabase.query(AnnotationsTable.TABLE_NAME, null, "book_id=?", arrayOf(j.toString()), null, null, null).use { cursorQuery ->
            while (cursorQuery.moveToNext()) {
                val builderNewBuilder = BackupProtos.Annotation.newBuilder().apply {
                    setSyncId(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow(SyncBaseColumns._SYNC_ID)))
                    setUrl(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow("url")))
                    setRange(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow(AnnotationsTable.COLUMN_RANGE)))
                    setType(cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow(AnnotationsTable.COLUMN_TYPE)))
                    setTypeTimestamp(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(AnnotationsTable.COLUMN_TYPE_TIMESTAMP)))
                    setText(emptyIfNull(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow(AnnotationsTable.COLUMN_TEXT))))
                    setSectionTitle(emptyIfNull(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow("section_title"))))
                    setColor(cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow(AnnotationsTable.COLUMN_COLOR)))
                    setColorTimestamp(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(AnnotationsTable.COLUMN_COLOR_TIMESTAMP)))
                    setNote(emptyIfNull(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow(AnnotationsTable.COLUMN_NOTE))))
                    setNoteTimestamp(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(AnnotationsTable.COLUMN_NOTE_TIMESTAMP)))
                    setCreatedDate(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("created_date")))
                    setEditedDate(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(AnnotationsTable.COLUMN_EDITED_DATE)))
                }
                builder.addAnnotation(builderNewBuilder)
            }
        }
    }

    private fun restoreAnnotations(sQLiteDatabase: SQLiteDatabase, j: Long, book: BackupProtos.Book, z: Boolean): Boolean {
        if (z) {
            SyncUtils.deleteAndMark(sQLiteDatabase, AnnotationsTable.TABLE_NAME, "book_id=?", arrayOf(j.toString()))
        }
        for (annotation in book.annotationList) {
            val contentValues = ContentValues().apply {
                put(SyncBaseColumns._SYNC_ID, newSyncIdIfNull(annotation.syncId))
                put("book_id", j)
                put("url", annotation.url)
                put(AnnotationsTable.COLUMN_RANGE, annotation.range)
                put(AnnotationsTable.COLUMN_TYPE, annotation.type)
                put(AnnotationsTable.COLUMN_TYPE_TIMESTAMP, annotation.typeTimestamp)
                put(AnnotationsTable.COLUMN_TEXT, nullIfEmpty(annotation.text))
                put("section_title", nullIfEmpty(annotation.sectionTitle))
                put(AnnotationsTable.COLUMN_COLOR, annotation.color)
                put(AnnotationsTable.COLUMN_COLOR_TIMESTAMP, annotation.colorTimestamp)
                put(AnnotationsTable.COLUMN_NOTE, nullIfEmpty(annotation.note))
                put(AnnotationsTable.COLUMN_NOTE_TIMESTAMP, annotation.noteTimestamp)
                put("created_date", annotation.createdDate)
                put(AnnotationsTable.COLUMN_EDITED_DATE, annotation.editedDate)
            }
            removeSyncIdDeletion(sQLiteDatabase, annotation.syncId)
            if (sQLiteDatabase.insert(AnnotationsTable.TABLE_NAME, null, contentValues) == -1L) {
                return false
            }
        }
        return true
    }

    private fun backupBookmarks(sQLiteDatabase: SQLiteDatabase, j: Long, builder: BackupProtos.Book.Builder) {
        sQLiteDatabase.query(BookmarksTable.TABLE_NAME, null, "book_id=?", arrayOf(j.toString()), null, null, null).use { cursorQuery ->
            while (cursorQuery.moveToNext()) {
                val builderNewBuilder = BackupProtos.Bookmark.newBuilder().apply {
                    setSyncId(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow(SyncBaseColumns._SYNC_ID)))
                    setPosition(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow("position")))
                    setSectionTitle(emptyIfNull(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow("section_title"))))
                    setPage(cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow(BookmarksTable.COLUMN_PAGE)))
                    setTimestamp(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("timestamp")))
                }
                builder.addBookmark(builderNewBuilder)
            }
        }
    }

    private fun restoreBookmarks(sQLiteDatabase: SQLiteDatabase, j: Long, book: BackupProtos.Book, z: Boolean): Boolean {
        if (z) {
            SyncUtils.deleteAndMark(sQLiteDatabase, BookmarksTable.TABLE_NAME, "book_id=?", arrayOf(j.toString()))
        }
        for (bookmark in book.bookmarkList) {
            val contentValues = ContentValues().apply {
                put(SyncBaseColumns._SYNC_ID, newSyncIdIfNull(bookmark.syncId))
                put("book_id", j)
                put("position", bookmark.position)
                put("section_title", nullIfEmpty(bookmark.sectionTitle))
                put(BookmarksTable.COLUMN_PAGE, bookmark.page)
                put("timestamp", bookmark.timestamp)
            }
            removeSyncIdDeletion(sQLiteDatabase, bookmark.syncId)
            if (sQLiteDatabase.insert(BookmarksTable.TABLE_NAME, null, contentValues) == -1L) {
                return false
            }
        }
        return true
    }

    private fun backupThemes(sQLiteDatabase: SQLiteDatabase, builder: BackupProtos.Root.Builder) {
        sQLiteDatabase.query(ThemesTable.TABLE_NAME, null, null, null, null, null, null).use { cursorQuery ->
            while (cursorQuery.moveToNext()) {
                val builderNewBuilder = BackupProtos.Theme.newBuilder().apply {
                    setSyncId(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow(SyncBaseColumns._SYNC_ID)))
                    setName(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow("name")))
                    setCreatedDate(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("created_date")))
                    setModifiedDate(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("modified_date")))
                    setBuiltin(cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow(ThemesTable.COLUMN_BUILTIN)) == 1)
                    setHidden(cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow("hidden")) == 1)
                    setPosition(cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow("position")))
                    setBgColor(cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow(ThemesTable.COLUMN_BG_COLOR)))
                    setBgColorTimestamp(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(ThemesTable.COLUMN_BG_COLOR_TIMESTAMP)))
                    setTextColor(cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow(ThemesTable.COLUMN_TEXT_COLOR)))
                    setTextColorTimestamp(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(ThemesTable.COLUMN_TEXT_COLOR_TIMESTAMP)))
                    setLinkColor(cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow(ThemesTable.COLUMN_LINK_COLOR)))
                    setLinkColorTimestamp(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(ThemesTable.COLUMN_LINK_COLOR_TIMESTAMP)))
                    setUseDarkChrome(cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow(ThemesTable.COLUMN_USE_DARK_CHROME)) == 1)
                    setUseDarkChromeTimestamp(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow(ThemesTable.COLUMN_USE_DARK_CHROME_TIMESTAMP)))
                }
                builder.addTheme(builderNewBuilder)
            }
        }
    }

    private fun restoreThemes(sQLiteDatabase: SQLiteDatabase, root: BackupProtos.Root): Boolean {
        SyncUtils.deleteAndMark(sQLiteDatabase, ThemesTable.TABLE_NAME, "builtin=0", null)
        sQLiteDatabase.delete(ThemesTable.TABLE_NAME, "builtin=1", null)
        var z = true
        var z2 = true
        var z3 = true
        var i = 0
        for (theme in root.themeList) {
            val contentValues = ContentValues()
            if (!theme.builtin) {
                if (theme.hasSyncId()) {
                    contentValues.put(SyncBaseColumns._SYNC_ID, theme.syncId)
                } else {
                    contentValues.put(SyncBaseColumns._SYNC_ID, SyncUtils.newSyncId())
                }
            } else {
                val zHasSyncId = theme.hasSyncId()
                var str = ThemesTable.SEPIA_SYNC_ID
                if (zHasSyncId) {
                    val syncId = theme.syncId
                    if (ThemesTable.NIGHT_AMOLED_SYNC_ID == syncId) {
                        z = false
                    } else if (ThemesTable.NIGHT_SYNC_ID == syncId) {
                        z2 = false
                    } else if (ThemesTable.SEPIA_SYNC_ID == syncId) {
                        z3 = false
                    }
                    contentValues.put(SyncBaseColumns._SYNC_ID, theme.syncId)
                } else {
                    i++
                    if (i == 1) {
                        str = ThemesTable.NIGHT_AMOLED_SYNC_ID
                        z = false
                    } else if (i == 2) {
                        str = ThemesTable.NIGHT_SYNC_ID
                        z2 = false
                    } else {
                        z3 = false
                    }
                    contentValues.put(SyncBaseColumns._SYNC_ID, str)
                }
            }
            contentValues.put("name", theme.name)
            contentValues.put("created_date", theme.createdDate)
            contentValues.put("modified_date", theme.modifiedDate)
            contentValues.put(ThemesTable.COLUMN_BUILTIN, theme.builtin)
            contentValues.put("hidden", theme.hidden)
            contentValues.put("position", theme.position)
            contentValues.put(ThemesTable.COLUMN_BG_COLOR, theme.bgColor)
            contentValues.put(ThemesTable.COLUMN_BG_COLOR_TIMESTAMP, theme.bgColorTimestamp)
            contentValues.put(ThemesTable.COLUMN_TEXT_COLOR, theme.textColor)
            contentValues.put(ThemesTable.COLUMN_TEXT_COLOR_TIMESTAMP, theme.textColorTimestamp)
            contentValues.put(ThemesTable.COLUMN_LINK_COLOR, theme.linkColor)
            contentValues.put(ThemesTable.COLUMN_LINK_COLOR_TIMESTAMP, theme.linkColorTimestamp)
            contentValues.put(ThemesTable.COLUMN_USE_DARK_CHROME, theme.useDarkChrome)
            contentValues.put(ThemesTable.COLUMN_USE_DARK_CHROME_TIMESTAMP, theme.useDarkChromeTimestamp)
            if (!theme.builtin) {
                removeSyncIdDeletion(sQLiteDatabase, theme.syncId)
            }
            if (sQLiteDatabase.insert(ThemesTable.TABLE_NAME, null, contentValues) == -1L) {
                return false
            }
        }
        if (root.versionCode <= 82) {
            ThemeManager.removeDuplicatedBuiltinThemes(sQLiteDatabase)
        }
        ThemeManager.addBuiltinThemesAsHidden(sQLiteDatabase, z, z2, z3)
        return true
    }

    private fun backupCategories(sQLiteDatabase: SQLiteDatabase, builder: BackupProtos.Root.Builder, longSparseArray: LongSparseArray<String>) {
        sQLiteDatabase.query(CategoriesTable.TABLE_NAME, null, null, null, null, null, null).use { cursorQuery ->
            while (cursorQuery.moveToNext()) {
                val j = cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("_id"))
                val builderNewBuilder = BackupProtos.Category.newBuilder().apply {
                    setSyncId(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow(SyncBaseColumns._SYNC_ID)))
                    setName(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow("name")))
                    setCreatedDate(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("created_date")))
                    setModifiedDate(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("modified_date")))
                }
                sQLiteDatabase.query(BookCategoryLinksTable.TABLE_NAME, null, "category_id=?", arrayOf(j.toString()), null, null, null).use { cursorQuery2 ->
                    while (cursorQuery2.moveToNext()) {
                        val string = cursorQuery2.getString(cursorQuery2.getColumnIndexOrThrow(SyncBaseColumns._SYNC_ID))
                        val bookId = cursorQuery2.getLong(cursorQuery2.getColumnIndexOrThrow("book_id"))
                        val str = longSparseArray.get(bookId)
                        if (str != null) {
                            builderNewBuilder.addBookLink(BackupProtos.BookCategoryLink.newBuilder().setSyncId(string).setBookHash(str).build())
                        }
                    }
                }
                builder.addCategory(builderNewBuilder)
            }
        }
    }

    private fun restoreCategories(sQLiteDatabase: SQLiteDatabase, root: BackupProtos.Root, map: Map<String, Long>): Boolean {
        SyncUtils.deleteAndMark(sQLiteDatabase, CategoriesTable.TABLE_NAME, null, null)
        SyncUtils.deleteAndMark(sQLiteDatabase, BookCategoryLinksTable.TABLE_NAME, null, null)
        for (category in root.categoryList) {
            val contentValues = ContentValues().apply {
                put(SyncBaseColumns._SYNC_ID, newSyncIdIfNull(category.syncId))
                put("name", category.name)
                put("created_date", category.createdDate)
                put("modified_date", category.modifiedDate)
            }
            removeSyncIdDeletion(sQLiteDatabase, category.syncId)
            val jInsert = sQLiteDatabase.insert(CategoriesTable.TABLE_NAME, null, contentValues)
            if (jInsert == -1L) {
                return false
            }
            for (bookCategoryLink in category.bookLinkList) {
                contentValues.clear()
                contentValues.put(SyncBaseColumns._SYNC_ID, bookCategoryLink.syncId)
                contentValues.put(BookCategoryLinksTable.COLUMN_CATEGORY_ID, jInsert)
                contentValues.put("book_id", map[bookCategoryLink.bookHash])
                removeSyncIdDeletion(sQLiteDatabase, bookCategoryLink.syncId)
                if (sQLiteDatabase.insert(BookCategoryLinksTable.TABLE_NAME, null, contentValues) == -1L) {
                    return false
                }
            }
            for (str in category.bookHashList) {
                contentValues.clear()
                contentValues.put(SyncBaseColumns._SYNC_ID, SyncUtils.newSyncId())
                contentValues.put(BookCategoryLinksTable.COLUMN_CATEGORY_ID, jInsert)
                contentValues.put("book_id", map[str])
                if (sQLiteDatabase.insert(BookCategoryLinksTable.TABLE_NAME, null, contentValues) == -1L) {
                    return false
                }
            }
        }
        return true
    }

    private fun nullIfEmpty(str: String?): String? {
        if (str == null || str.isEmpty()) {
            return null
        }
        return str
    }

    private fun newSyncIdIfNull(str: String?): String {
        return str ?: SyncUtils.newSyncId()
    }

    private fun removeSyncIdDeletion(sQLiteDatabase: SQLiteDatabase, str: String?) {
        if (str == null) {
            return
        }
        sQLiteDatabase.delete(SyncDeletionsTable.TABLE_NAME, "sync_id=?", arrayOf(str))
    }
}
