package id.my.rgmtrv.lithium_alt.themes;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import androidx.preference.PreferenceManager;
import android.util.Log;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.ViewCompat;
import id.my.rgmtrv.lithium_alt.R;
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider;
import id.my.rgmtrv.lithium_alt.db.SyncBaseColumns;
import id.my.rgmtrv.lithium_alt.db.ThemesTable;
import id.my.rgmtrv.lithium_alt.sync.SyncUtils;
import java.util.ArrayList;
import java.util.List;

public class ThemeManager {
    public static final int BACKGROUND_COLOR = 0;
    public static final int LINK_COLOR = 2;
    private static final String TAG = "ThemeManager";
    public static final int TEXT_COLOR = 1;
    private static ThemeManager sInstance;
    private Context mContext;
    private SQLiteDatabase mDb;
    private SharedPreferences mPrefs;
    private static final String[] SELECTION = {"_id", "name", ThemesTable.COLUMN_BUILTIN, ThemesTable.COLUMN_BG_COLOR, ThemesTable.COLUMN_TEXT_COLOR, ThemesTable.COLUMN_LINK_COLOR, ThemesTable.COLUMN_USE_DARK_CHROME};
    private static final Object sInstanceLock = new Object();

    public @interface ColorField {
    }

    private ThemeManager(Context context, SQLiteDatabase sQLiteDatabase) {
        this.mContext = context.getApplicationContext();
        this.mPrefs = PreferenceManager.getDefaultSharedPreferences(context);
        this.mDb = sQLiteDatabase;
    }

    public List<Theme> getThemes() {
        Cursor cursorQuery = this.mDb.query(ThemesTable.TABLE_NAME, SELECTION, "hidden=0", null, null, null, "position ASC, created_date ASC");
        ArrayList arrayList = new ArrayList();
        while (cursorQuery.moveToNext()) {
            arrayList.add(buildThemeFromCursor(cursorQuery));
        }
        cursorQuery.close();
        return arrayList;
    }

    public Theme getTheme(long j) {
        if (j == 0) {
            return null;
        }
        Cursor cursorQuery = this.mDb.query(ThemesTable.TABLE_NAME, SELECTION, "_id=?", new String[]{String.valueOf(j)}, null, null, null);
        Theme themeBuildThemeFromCursor = cursorQuery.moveToFirst() ? buildThemeFromCursor(cursorQuery) : null;
        cursorQuery.close();
        return themeBuildThemeFromCursor;
    }

    public Theme getTheme() {
        return getTheme(getThemeId());
    }

    public void setTheme(long j) {
        this.mPrefs.edit().putLong("current_theme", j).apply();
    }

    public long getThemeId() {
        return this.mPrefs.getLong("current_theme", 0L);
    }

    public void updateThemeColor(long j, int i, int i2) {
        String str;
        String str2;
        ContentValues contentValues = new ContentValues();
        if (i == 1) {
            str = ThemesTable.COLUMN_TEXT_COLOR;
            str2 = ThemesTable.COLUMN_TEXT_COLOR_TIMESTAMP;
        } else if (i != 2) {
            str = ThemesTable.COLUMN_BG_COLOR;
            str2 = ThemesTable.COLUMN_BG_COLOR_TIMESTAMP;
        } else {
            str = ThemesTable.COLUMN_LINK_COLOR;
            str2 = ThemesTable.COLUMN_LINK_COLOR_TIMESTAMP;
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        contentValues.put(str, Integer.valueOf(i2));
        contentValues.put(str2, Long.valueOf(jCurrentTimeMillis));
        contentValues.put("modified_date", Long.valueOf(jCurrentTimeMillis));
        this.mDb.update(ThemesTable.TABLE_NAME, contentValues, "_id=?", new String[]{String.valueOf(j)});
    }

    public void updateThemeName(long j, String str) {
        ContentValues contentValues = new ContentValues();
        contentValues.put("name", str);
        contentValues.put("modified_date", Long.valueOf(System.currentTimeMillis()));
        this.mDb.update(ThemesTable.TABLE_NAME, contentValues, "_id=?", new String[]{String.valueOf(j)});
    }

    public void updateThemeDarkChrome(long j, boolean z) {
        ContentValues contentValues = new ContentValues();
        long jCurrentTimeMillis = System.currentTimeMillis();
        contentValues.put(ThemesTable.COLUMN_USE_DARK_CHROME, Boolean.valueOf(z));
        contentValues.put(ThemesTable.COLUMN_USE_DARK_CHROME_TIMESTAMP, Long.valueOf(jCurrentTimeMillis));
        contentValues.put("modified_date", Long.valueOf(jCurrentTimeMillis));
        this.mDb.update(ThemesTable.TABLE_NAME, contentValues, "_id=?", new String[]{String.valueOf(j)});
    }

    private Theme buildThemeFromCursor(Cursor cursor) {
        Theme theme = new Theme();
        theme.id = cursor.getLong(0);
        theme.name = cursor.getString(1);
        theme.builtin = cursor.getInt(2) == 1;
        theme.backgroundColor = cursor.getInt(3);
        theme.textColor = cursor.getInt(4);
        theme.linkColor = cursor.getInt(5);
        theme.darkChrome = cursor.getInt(6) == 1;
        theme.bgIsDark = ColorUtils.calculateLuminance(theme.backgroundColor | ViewCompat.MEASURED_STATE_MASK) < 0.5d;
        if (theme.builtin) {
            if ("night".equals(theme.name)) {
                theme.name = this.mContext.getString(R.string.theme_builtin_name_night);
            } else if ("night_amoled".equals(theme.name)) {
                theme.name = this.mContext.getString(R.string.theme_builtin_name_night_amoled);
            } else if ("sepia".equals(theme.name)) {
                theme.name = this.mContext.getString(R.string.theme_builtin_name_sepia);
            }
        }
        return theme;
    }

    public long newThemeCloned(Theme theme, String str) {
        return newTheme(str, theme.backgroundColor, theme.textColor, theme.linkColor, theme.darkChrome);
    }

    public long newTheme(String str, int i, int i2, int i3, boolean z) {
        Cursor cursorQuery = this.mDb.query(ThemesTable.TABLE_NAME, new String[]{"position"}, null, null, null, null, "position DESC LIMIT 1");
        int i4 = cursorQuery.moveToFirst() ? cursorQuery.getInt(0) + 1 : 0;
        cursorQuery.close();
        ContentValues contentValues = new ContentValues();
        contentValues.put("name", str);
        contentValues.put("created_date", Long.valueOf(System.currentTimeMillis()));
        contentValues.put(ThemesTable.COLUMN_BUILTIN, (Boolean) false);
        contentValues.put("position", Integer.valueOf(i4));
        contentValues.put(ThemesTable.COLUMN_BG_COLOR, Integer.valueOf(i));
        contentValues.put(ThemesTable.COLUMN_TEXT_COLOR, Integer.valueOf(i2));
        contentValues.put(ThemesTable.COLUMN_LINK_COLOR, Integer.valueOf(i3));
        contentValues.put(ThemesTable.COLUMN_USE_DARK_CHROME, Boolean.valueOf(z));
        contentValues.put(SyncBaseColumns._SYNC_ID, SyncUtils.newSyncId());
        return this.mDb.insert(ThemesTable.TABLE_NAME, null, contentValues);
    }

    public boolean deleteTheme(long j) {
        Cursor cursorQuery = this.mDb.query(ThemesTable.TABLE_NAME, new String[]{ThemesTable.COLUMN_BUILTIN, SyncBaseColumns._SYNC_ID}, "_id=?", new String[]{String.valueOf(j)}, null, null, null);
        if (!cursorQuery.moveToFirst()) {
            cursorQuery.close();
            return false;
        }
        boolean z = cursorQuery.getInt(0) == 1;
        String string = cursorQuery.getString(0);
        cursorQuery.close();
        if (z) {
            if (!deleteBuiltinTheme(j)) {
                return false;
            }
        } else {
            this.mDb.beginTransaction();
            try {
                if (this.mDb.delete(ThemesTable.TABLE_NAME, "_id=?", new String[]{String.valueOf(j)}) != 0) {
                    SyncUtils.markDeletion(this.mDb, ThemesTable.TABLE_NAME, string);
                    this.mDb.setTransactionSuccessful();
                    this.mDb.endTransaction();
                } else {
                    this.mDb.endTransaction();
                    return false;
                }
            } catch (Throwable th) {
                this.mDb.endTransaction();
                throw th;
            }
        }
        if (getThemeId() == j) {
            setTheme(0L);
        }
        return true;
    }

    private boolean deleteBuiltinTheme(long j) {
        ContentValues contentValues = new ContentValues();
        contentValues.put("hidden", (Integer) 1);
        contentValues.put("modified_date", Long.valueOf(System.currentTimeMillis()));
        return this.mDb.update(ThemesTable.TABLE_NAME, contentValues, "_id=?", new String[]{String.valueOf(j)}) > 0;
    }

    private void dumpPositions() {
        Cursor cursorQuery = this.mDb.query(ThemesTable.TABLE_NAME, new String[]{"_id", "name", "position"}, null, null, null, null, "position ASC");
        Log.d(TAG, "Dumping positions:");
        while (cursorQuery.moveToNext()) {
            long j = cursorQuery.getLong(0);
            String string = cursorQuery.getString(1);
            Log.d(TAG, cursorQuery.getInt(2) + ": " + string + " (" + j + ")");
        }
        cursorQuery.close();
    }

    public void resetToDefaults(boolean z) {
        this.mDb.beginTransaction();
        if (z) {
            try {
                Cursor cursorRawQuery = this.mDb.rawQuery("SELECT _sync_id FROM themes  WHERE builtin=0", null);
                while (cursorRawQuery.moveToNext()) {
                    SyncUtils.markDeletion(this.mDb, ThemesTable.TABLE_NAME, cursorRawQuery.getString(0));
                }
                cursorRawQuery.close();
            } catch (Throwable th) {
                this.mDb.endTransaction();
                throw th;
            }
        }
        this.mDb.delete(ThemesTable.TABLE_NAME, "1", null);
        createBuiltinThemes(this.mDb, z);
        this.mDb.setTransactionSuccessful();
        this.mDb.endTransaction();
        setTheme(0L);
    }

    private static void createBuiltinTheme(SQLiteDatabase sQLiteDatabase, String str, String str2, int i, int i2, int i3, boolean z, int i4, boolean z2) {
        long jCurrentTimeMillis = System.currentTimeMillis();
        ContentValues contentValues = new ContentValues();
        contentValues.put(SyncBaseColumns._SYNC_ID, str2);
        contentValues.put("name", str);
        contentValues.put("created_date", Long.valueOf(jCurrentTimeMillis));
        contentValues.put(ThemesTable.COLUMN_BUILTIN, (Boolean) true);
        contentValues.put("hidden", (Boolean) false);
        contentValues.put("position", Integer.valueOf(i4));
        contentValues.put(ThemesTable.COLUMN_BG_COLOR, Integer.valueOf(i));
        contentValues.put(ThemesTable.COLUMN_TEXT_COLOR, Integer.valueOf(i2));
        contentValues.put(ThemesTable.COLUMN_LINK_COLOR, Integer.valueOf(i3));
        contentValues.put(ThemesTable.COLUMN_USE_DARK_CHROME, Boolean.valueOf(z));
        if (z2) {
            contentValues.put("modified_date", Long.valueOf(jCurrentTimeMillis));
            contentValues.put(ThemesTable.COLUMN_BG_COLOR_TIMESTAMP, Long.valueOf(jCurrentTimeMillis));
            contentValues.put(ThemesTable.COLUMN_TEXT_COLOR_TIMESTAMP, Long.valueOf(jCurrentTimeMillis));
            contentValues.put(ThemesTable.COLUMN_LINK_COLOR_TIMESTAMP, Long.valueOf(jCurrentTimeMillis));
            contentValues.put(ThemesTable.COLUMN_USE_DARK_CHROME_TIMESTAMP, Long.valueOf(jCurrentTimeMillis));
        }
        sQLiteDatabase.insert(ThemesTable.TABLE_NAME, null, contentValues);
    }

    private static void createBuiltinThemeAsHidden(SQLiteDatabase sQLiteDatabase, String str, String str2, int i, int i2, int i3, boolean z, int i4) {
        long jCurrentTimeMillis = System.currentTimeMillis();
        ContentValues contentValues = new ContentValues();
        contentValues.put(SyncBaseColumns._SYNC_ID, str2);
        contentValues.put("name", str);
        contentValues.put("created_date", Long.valueOf(jCurrentTimeMillis));
        contentValues.put("modified_date", Long.valueOf(jCurrentTimeMillis));
        contentValues.put(ThemesTable.COLUMN_BUILTIN, (Boolean) true);
        contentValues.put("hidden", (Boolean) true);
        contentValues.put("position", Integer.valueOf(i4));
        contentValues.put(ThemesTable.COLUMN_BG_COLOR, Integer.valueOf(i));
        contentValues.put(ThemesTable.COLUMN_TEXT_COLOR, Integer.valueOf(i2));
        contentValues.put(ThemesTable.COLUMN_LINK_COLOR, Integer.valueOf(i3));
        contentValues.put(ThemesTable.COLUMN_USE_DARK_CHROME, Boolean.valueOf(z));
        sQLiteDatabase.insert(ThemesTable.TABLE_NAME, null, contentValues);
    }

    public static void createBuiltinThemes(SQLiteDatabase sQLiteDatabase, boolean z) {
        sQLiteDatabase.beginTransaction();
        try {
            createBuiltinTheme(sQLiteDatabase, "night_amoled", ThemesTable.NIGHT_AMOLED_SYNC_ID, 0, 14737632, 15785577, true, 1, z);
            createBuiltinTheme(sQLiteDatabase, "night", ThemesTable.NIGHT_SYNC_ID, 3881787, ViewCompat.MEASURED_SIZE_MASK, 15785577, true, 0, z);
            createBuiltinTheme(sQLiteDatabase, "sepia", ThemesTable.SEPIA_SYNC_ID, 16113331, 0, 0, false, 2, z);
            sQLiteDatabase.setTransactionSuccessful();
        } finally {
            sQLiteDatabase.endTransaction();
        }
    }

    public static void addBuiltinThemesAsHidden(SQLiteDatabase sQLiteDatabase, boolean z, boolean z2, boolean z3) {
        if (z) {
            createBuiltinThemeAsHidden(sQLiteDatabase, "night_amoled", ThemesTable.NIGHT_AMOLED_SYNC_ID, 0, 14737632, 15785577, true, 1);
        }
        if (z2) {
            createBuiltinThemeAsHidden(sQLiteDatabase, "night", ThemesTable.NIGHT_SYNC_ID, 3881787, ViewCompat.MEASURED_SIZE_MASK, 15785577, true, 0);
        }
        if (z3) {
            createBuiltinThemeAsHidden(sQLiteDatabase, "sepia", ThemesTable.SEPIA_SYNC_ID, 16113331, 0, 0, false, 2);
        }
    }

    public static void removeDuplicatedBuiltinThemes(SQLiteDatabase sQLiteDatabase) {
        boolean z;
        boolean z2;
        boolean z3;
        Cursor cursorRawQuery = sQLiteDatabase.rawQuery("SELECT _id,_sync_id FROM themes WHERE builtin=1 ORDER BY _id ASC", null);
        if (cursorRawQuery.getCount() == 3) {
            cursorRawQuery.close();
            return;
        }
        boolean z4 = false;
        boolean z5 = false;
        boolean z6 = false;
        while (cursorRawQuery.moveToNext()) {
            long j = cursorRawQuery.getLong(0);
            String string = cursorRawQuery.getString(1);
            if (ThemesTable.NIGHT_AMOLED_SYNC_ID.equals(string)) {
                z = z6;
                z2 = z5;
                z3 = true;
            } else if (ThemesTable.NIGHT_SYNC_ID.equals(string)) {
                z = z6;
                z2 = true;
                boolean z7 = z5;
                z3 = z4;
                z4 = z7;
            } else if (ThemesTable.SEPIA_SYNC_ID.equals(string)) {
                z = true;
                boolean z8 = z5;
                z3 = z4;
                z4 = z6;
                z2 = z8;
            } else {
                z = z6;
                z2 = z5;
                z3 = z4;
                z4 = false;
            }
            if (z4) {
                sQLiteDatabase.delete(ThemesTable.TABLE_NAME, "_id=?", new String[]{String.valueOf(j)});
            }
            z4 = z3;
            z5 = z2;
            z6 = z;
        }
        cursorRawQuery.close();
    }

    public static ThemeManager getInstance(Context context) {
        if (sInstance == null) {
            synchronized (sInstanceLock) {
                if (sInstance == null) {
                    sInstance = new ThemeManager(context, DatabaseProvider.getDatabase(context));
                }
            }
        }
        return sInstance;
    }

    public static ThemeManager createManagerForTest(Context context, SQLiteDatabase sQLiteDatabase) {
        return new ThemeManager(context, sQLiteDatabase);
    }
}
