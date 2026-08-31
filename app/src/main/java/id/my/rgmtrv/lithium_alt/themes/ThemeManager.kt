package id.my.rgmtrv.lithium_alt.themes

import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.preference.PreferenceManager
import id.my.rgmtrv.lithium_alt.R
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider
import id.my.rgmtrv.lithium_alt.db.SyncBaseColumns
import id.my.rgmtrv.lithium_alt.db.ThemesTable
import id.my.rgmtrv.lithium_alt.sync.SyncUtils

class ThemeManager(
    context: Context,
    private val mDb: SQLiteDatabase
) {
    private val mContext: Context = context.applicationContext
    private val mPrefs: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)

    annotation class ColorField

    val themes: List<Theme>
        get() {
            val cursor = mDb.query(ThemesTable.TABLE_NAME, SELECTION, "hidden=0", null, null, null, "position ASC, created_date ASC")
            val arrayList = ArrayList<Theme>()
            cursor.use {
                while (it.moveToNext()) {
                    arrayList.add(buildThemeFromCursor(it))
                }
            }
            return arrayList
        }

    fun getTheme(id: Long): Theme? {
        if (id == 0L) {
            return null
        }
        val cursor = mDb.query(ThemesTable.TABLE_NAME, SELECTION, "_id=?", arrayOf(id.toString()), null, null, null)
        val theme = cursor.use {
            if (it.moveToFirst()) buildThemeFromCursor(it) else null
        }
        return theme
    }

    val theme: Theme?
        get() = getTheme(themeId)

    fun setTheme(themeId: Long) {
        mPrefs.edit().putLong("current_theme", themeId).apply()
    }

    val themeId: Long
        get() = mPrefs.getLong("current_theme", 0L)

    fun updateThemeColor(id: Long, colorField: Int, color: Int) {
        val colName: String
        val colTimestamp: String
        if (colorField == TEXT_COLOR) {
            colName = ThemesTable.COLUMN_TEXT_COLOR
            colTimestamp = ThemesTable.COLUMN_TEXT_COLOR_TIMESTAMP
        } else if (colorField != LINK_COLOR) {
            colName = ThemesTable.COLUMN_BG_COLOR
            colTimestamp = ThemesTable.COLUMN_BG_COLOR_TIMESTAMP
        } else {
            colName = ThemesTable.COLUMN_LINK_COLOR
            colTimestamp = ThemesTable.COLUMN_LINK_COLOR_TIMESTAMP
        }
        val currentTimeMillis = System.currentTimeMillis()
        val contentValues = ContentValues().apply {
            put(colName, color)
            put(colTimestamp, currentTimeMillis)
            put("modified_date", currentTimeMillis)
        }
        mDb.update(ThemesTable.TABLE_NAME, contentValues, "_id=?", arrayOf(id.toString()))
    }

    fun updateThemeName(id: Long, name: String) {
        val contentValues = ContentValues().apply {
            put("name", name)
            put("modified_date", System.currentTimeMillis())
        }
        mDb.update(ThemesTable.TABLE_NAME, contentValues, "_id=?", arrayOf(id.toString()))
    }

    fun updateThemeDarkChrome(id: Long, useDark: Boolean) {
        val currentTimeMillis = System.currentTimeMillis()
        val contentValues = ContentValues().apply {
            put(ThemesTable.COLUMN_USE_DARK_CHROME, useDark)
            put(ThemesTable.COLUMN_USE_DARK_CHROME_TIMESTAMP, currentTimeMillis)
            put("modified_date", currentTimeMillis)
        }
        mDb.update(ThemesTable.TABLE_NAME, contentValues, "_id=?", arrayOf(id.toString()))
    }

    private fun buildThemeFromCursor(cursor: Cursor): Theme {
        val theme = Theme().apply {
            id = cursor.getLong(0)
            name = cursor.getString(1)
            builtin = cursor.getInt(2) == 1
            backgroundColor = cursor.getInt(3)
            textColor = cursor.getInt(4)
            linkColor = cursor.getInt(5)
            darkChrome = cursor.getInt(6) == 1
            bgIsDark = ColorUtils.calculateLuminance(backgroundColor or ViewCompat.MEASURED_STATE_MASK) < 0.5
        }
        if (theme.builtin) {
            when (theme.name) {
                "night" -> theme.name = mContext.getString(R.string.theme_builtin_name_night)
                "night_amoled" -> theme.name = mContext.getString(R.string.theme_builtin_name_night_amoled)
                "sepia" -> theme.name = mContext.getString(R.string.theme_builtin_name_sepia)
            }
        }
        return theme
    }

    fun newThemeCloned(theme: Theme, name: String): Long {
        return newTheme(name, theme.backgroundColor, theme.textColor, theme.linkColor, theme.darkChrome)
    }

    fun newTheme(name: String, bgColor: Int, textColor: Int, linkColor: Int, darkChrome: Boolean): Long {
        val cursor = mDb.query(ThemesTable.TABLE_NAME, arrayOf("position"), null, null, null, null, "position DESC LIMIT 1")
        val nextPosition = cursor.use {
            if (it.moveToFirst()) it.getInt(0) + 1 else 0
        }
        val contentValues = ContentValues().apply {
            put("name", name)
            put("created_date", System.currentTimeMillis())
            put(ThemesTable.COLUMN_BUILTIN, false)
            put("position", nextPosition)
            put(ThemesTable.COLUMN_BG_COLOR, bgColor)
            put(ThemesTable.COLUMN_TEXT_COLOR, textColor)
            put(ThemesTable.COLUMN_LINK_COLOR, linkColor)
            put(ThemesTable.COLUMN_USE_DARK_CHROME, darkChrome)
            put(SyncBaseColumns._SYNC_ID, SyncUtils.newSyncId())
        }
        return mDb.insert(ThemesTable.TABLE_NAME, null, contentValues)
    }

    fun deleteTheme(id: Long): Boolean {
        val cursor = mDb.query(ThemesTable.TABLE_NAME, arrayOf(ThemesTable.COLUMN_BUILTIN, SyncBaseColumns._SYNC_ID), "_id=?", arrayOf(id.toString()), null, null, null)
        val (isBuiltin, syncId) = cursor.use {
            if (!it.moveToFirst()) return false
            Pair(it.getInt(0) == 1, it.getString(1))
        }

        if (isBuiltin) {
            if (!deleteBuiltinTheme(id)) {
                return false
            }
        } else {
            mDb.beginTransaction()
            try {
                if (mDb.delete(ThemesTable.TABLE_NAME, "_id=?", arrayOf(id.toString())) != 0) {
                    SyncUtils.markDeletion(mDb, ThemesTable.TABLE_NAME, syncId)
                    mDb.setTransactionSuccessful()
                    mDb.endTransaction()
                } else {
                    mDb.endTransaction()
                    return false
                }
            } catch (th: Throwable) {
                mDb.endTransaction()
                throw th
            }
        }
        if (themeId == id) {
            setTheme(0L)
        }
        return true
    }

    private fun deleteBuiltinTheme(id: Long): Boolean {
        val contentValues = ContentValues().apply {
            put("hidden", 1)
            put("modified_date", System.currentTimeMillis())
        }
        return mDb.update(ThemesTable.TABLE_NAME, contentValues, "_id=?", arrayOf(id.toString())) > 0
    }

    private fun dumpPositions() {
        mDb.query(ThemesTable.TABLE_NAME, arrayOf("_id", "name", "position"), null, null, null, null, "position ASC").use { cursor ->
            Log.d(TAG, "Dumping positions:")
            while (cursor.moveToNext()) {
                val j = cursor.getLong(0)
                val str = cursor.getString(1)
                Log.d(TAG, "${cursor.getInt(2)}: $str ($j)")
            }
        }
    }

    fun resetToDefaults(markDeletions: Boolean) {
        mDb.beginTransaction()
        try {
            if (markDeletions) {
                mDb.rawQuery("SELECT _sync_id FROM themes WHERE builtin=0", null).use { cursor ->
                    while (cursor.moveToNext()) {
                        SyncUtils.markDeletion(mDb, ThemesTable.TABLE_NAME, cursor.getString(0))
                    }
                }
            }
            mDb.delete(ThemesTable.TABLE_NAME, "1", null)
            createBuiltinThemes(mDb, markDeletions)
            mDb.setTransactionSuccessful()
        } finally {
            mDb.endTransaction()
        }
        setTheme(0L)
    }

    companion object {
        const val BACKGROUND_COLOR = 0
        const val TEXT_COLOR = 1
        const val LINK_COLOR = 2
        private const val TAG = "ThemeManager"
        private val SELECTION = arrayOf(
            "_id",
            "name",
            ThemesTable.COLUMN_BUILTIN,
            ThemesTable.COLUMN_BG_COLOR,
            ThemesTable.COLUMN_TEXT_COLOR,
            ThemesTable.COLUMN_LINK_COLOR,
            ThemesTable.COLUMN_USE_DARK_CHROME
        )

        @Volatile
        private var sInstance: ThemeManager? = null
        private val sInstanceLock = Any()

        @JvmStatic
        fun getInstance(context: Context): ThemeManager {
            return sInstance ?: synchronized(sInstanceLock) {
                sInstance ?: ThemeManager(context, DatabaseProvider.getDatabase(context)).also { sInstance = it }
            }
        }

        @JvmStatic
        fun createManagerForTest(context: Context, sQLiteDatabase: SQLiteDatabase): ThemeManager {
            return ThemeManager(context, sQLiteDatabase)
        }

        private fun createBuiltinTheme(
            sQLiteDatabase: SQLiteDatabase,
            name: String,
            syncId: String,
            bgColor: Int,
            textColor: Int,
            linkColor: Int,
            darkChrome: Boolean,
            position: Int,
            setTimestamps: Boolean
        ) {
            val currentTimeMillis = System.currentTimeMillis()
            val contentValues = ContentValues().apply {
                put(SyncBaseColumns._SYNC_ID, syncId)
                put("name", name)
                put("created_date", currentTimeMillis)
                put(ThemesTable.COLUMN_BUILTIN, true)
                put("hidden", false)
                put("position", position)
                put(ThemesTable.COLUMN_BG_COLOR, bgColor)
                put(ThemesTable.COLUMN_TEXT_COLOR, textColor)
                put(ThemesTable.COLUMN_LINK_COLOR, linkColor)
                put(ThemesTable.COLUMN_USE_DARK_CHROME, darkChrome)
                if (setTimestamps) {
                    put("modified_date", currentTimeMillis)
                    put(ThemesTable.COLUMN_BG_COLOR_TIMESTAMP, currentTimeMillis)
                    put(ThemesTable.COLUMN_TEXT_COLOR_TIMESTAMP, currentTimeMillis)
                    put(ThemesTable.COLUMN_LINK_COLOR_TIMESTAMP, currentTimeMillis)
                    put(ThemesTable.COLUMN_USE_DARK_CHROME_TIMESTAMP, currentTimeMillis)
                }
            }
            sQLiteDatabase.insert(ThemesTable.TABLE_NAME, null, contentValues)
        }

        private fun createBuiltinThemeAsHidden(
            sQLiteDatabase: SQLiteDatabase,
            name: String,
            syncId: String,
            bgColor: Int,
            textColor: Int,
            linkColor: Int,
            darkChrome: Boolean,
            position: Int
        ) {
            val currentTimeMillis = System.currentTimeMillis()
            val contentValues = ContentValues().apply {
                put(SyncBaseColumns._SYNC_ID, syncId)
                put("name", name)
                put("created_date", currentTimeMillis)
                put("modified_date", currentTimeMillis)
                put(ThemesTable.COLUMN_BUILTIN, true)
                put("hidden", true)
                put("position", position)
                put(ThemesTable.COLUMN_BG_COLOR, bgColor)
                put(ThemesTable.COLUMN_TEXT_COLOR, textColor)
                put(ThemesTable.COLUMN_LINK_COLOR, linkColor)
                put(ThemesTable.COLUMN_USE_DARK_CHROME, darkChrome)
            }
            sQLiteDatabase.insert(ThemesTable.TABLE_NAME, null, contentValues)
        }

        @JvmStatic
        fun createBuiltinThemes(sQLiteDatabase: SQLiteDatabase, setTimestamps: Boolean) {
            sQLiteDatabase.beginTransaction()
            try {
                createBuiltinTheme(sQLiteDatabase, "night_amoled", ThemesTable.NIGHT_AMOLED_SYNC_ID, 0, 14737632, 15785577, true, 1, setTimestamps)
                createBuiltinTheme(sQLiteDatabase, "night", ThemesTable.NIGHT_SYNC_ID, 3881787, ViewCompat.MEASURED_SIZE_MASK, 15785577, true, 0, setTimestamps)
                createBuiltinTheme(sQLiteDatabase, "sepia", ThemesTable.SEPIA_SYNC_ID, 16113331, 0, 0, false, 2, setTimestamps)
                sQLiteDatabase.setTransactionSuccessful()
            } finally {
                sQLiteDatabase.endTransaction()
            }
        }

        @JvmStatic
        fun addBuiltinThemesAsHidden(sQLiteDatabase: SQLiteDatabase, nightAmoled: Boolean, night: Boolean, sepia: Boolean) {
            if (nightAmoled) {
                createBuiltinThemeAsHidden(sQLiteDatabase, "night_amoled", ThemesTable.NIGHT_AMOLED_SYNC_ID, 0, 14737632, 15785577, true, 1)
            }
            if (night) {
                createBuiltinThemeAsHidden(sQLiteDatabase, "night", ThemesTable.NIGHT_SYNC_ID, 3881787, ViewCompat.MEASURED_SIZE_MASK, 15785577, true, 0)
            }
            if (sepia) {
                createBuiltinThemeAsHidden(sQLiteDatabase, "sepia", ThemesTable.SEPIA_SYNC_ID, 16113331, 0, 0, false, 2)
            }
        }

        @JvmStatic
        fun removeDuplicatedBuiltinThemes(sQLiteDatabase: SQLiteDatabase) {
            val cursorRawQuery = sQLiteDatabase.rawQuery("SELECT _id,_sync_id FROM themes WHERE builtin=1 ORDER BY _id ASC", null)
            if (cursorRawQuery.count == 3) {
                cursorRawQuery.close()
                return
            }
            var seenNightAmoled = false
            var seenNight = false
            var seenSepia = false
            while (cursorRawQuery.moveToNext()) {
                val id = cursorRawQuery.getLong(0)
                val syncId = cursorRawQuery.getString(1)
                var duplicate = false
                when (syncId) {
                    ThemesTable.NIGHT_AMOLED_SYNC_ID -> {
                        if (seenNightAmoled) duplicate = true else seenNightAmoled = true
                    }
                    ThemesTable.NIGHT_SYNC_ID -> {
                        if (seenNight) duplicate = true else seenNight = true
                    }
                    ThemesTable.SEPIA_SYNC_ID -> {
                        if (seenSepia) duplicate = true else seenSepia = true
                    }
                }
                if (duplicate) {
                    sQLiteDatabase.delete(ThemesTable.TABLE_NAME, "_id=?", arrayOf(id.toString()))
                }
            }
            cursorRawQuery.close()
        }
    }
}
