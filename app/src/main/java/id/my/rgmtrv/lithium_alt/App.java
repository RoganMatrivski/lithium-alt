package id.my.rgmtrv.lithium_alt;

import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Icon;
import android.os.Build;
import androidx.preference.PreferenceManager;
import id.my.rgmtrv.lithium_alt.util.AppExecutors;
import com.bumptech.glide.Glide;
import com.bumptech.glide.GlideBuilder;
import com.bumptech.glide.Registry;
import com.bumptech.glide.load.DecodeFormat;
import com.bumptech.glide.load.engine.cache.InternalCacheDiskCacheFactory;
import com.bumptech.glide.module.GlideModule;
import com.bumptech.glide.request.RequestOptions;
import id.my.rgmtrv.lithium_alt.db.BooksTable;
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider;
import id.my.rgmtrv.lithium_alt.themes.AppThemeManager;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class App extends Application {
    private static final int APP_SHORTCUTS_BOOK_COUNT = 4;
    public static final String FILE_PROVIDER = "id.my.rgmtrv.lithium_alt.fileprovider";
    private static App sInstance;

    public static App getApp() {
        return sInstance;
    }

    public static Context getAppContext() {
        return sInstance != null ? sInstance.getApplicationContext() : null;
    }

    @Override // android.app.Application
    public void onCreate() {
        super.onCreate();
        sInstance = this;
        upgradePrefsIfNecessary();
        AppThemeManager.getInstance(this).apply();
    }

    @Override // android.content.ContextWrapper
    protected void attachBaseContext(Context context) {
        super.attachBaseContext(context);
    }

    private void upgradePrefsIfNecessary() {
        SharedPreferences defaultSharedPreferences = PreferenceManager.getDefaultSharedPreferences(this);
        try {
            defaultSharedPreferences.getString("volume_pagination", null);
        } catch (ClassCastException unused) {
            defaultSharedPreferences.edit().putString("volume_pagination", defaultSharedPreferences.getBoolean("volume_pagination", false) ? "enabled" : "disabled").apply();
        }
    }

    public static void refreshAppShortcuts(Context context) {
        if (Build.VERSION.SDK_INT < 25) {
            return;
        }
        final Context appContext = context.getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            Cursor cursorQuery = DatabaseProvider.getDatabase(appContext).query(BooksTable.TABLE_NAME, new String[]{"_id", BooksTable.COLUMN_TITLE, BooksTable.COLUMN_COVER}, DatabaseUtils.concatenateWhere("hidden = 0", "last_open_date != 0"), null, null, null, "last_open_date DESC LIMIT 4");
            if (cursorQuery == null) {
                return;
            }
            ArrayList<ShortcutInfo> arrayList = new ArrayList<>();
            try {
                while (cursorQuery.moveToNext()) {
                    long j = cursorQuery.getLong(0);
                    String str = "book_" + j;
                    String string = cursorQuery.getString(1);
                    String string2 = cursorQuery.getString(2);
                    if (string != null && string.length() != 0) {
                        ShortcutInfo.Builder intent = new ShortcutInfo.Builder(appContext, str).setShortLabel(string).setLongLabel(string).setIntent(new Intent(appContext, (Class<?>) ReaderActivity.class).setFlags(67108864).setAction("android.intent.action.VIEW").putExtra("book_id", j).putExtra(ReaderActivity.EXTRA_LAUNCH_SOURCE, ReaderActivity.LAUNCH_SOURCE_APP_SHORTCUT));
                        Bitmap bitmapDecodeFile = string2 != null ? BitmapFactory.decodeFile(string2) : null;
                        if (bitmapDecodeFile != null) {
                            intent.setIcon(Icon.createWithBitmap(bitmapDecodeFile));
                        } else {
                            intent.setIcon(Icon.createWithResource(appContext, R.drawable.ic_app_shortcut_no_cover));
                        }
                        arrayList.add(intent.build());
                    }
                }
            } finally {
                cursorQuery.close();
            }
            ShortcutManager shortcutManager = appContext.getSystemService(ShortcutManager.class);
            if (shortcutManager != null) {
                shortcutManager.setDynamicShortcuts(arrayList);
            }
        });
    }

    public static void reportAppShortcutUsed(Context context, String str) {
        if (Build.VERSION.SDK_INT < 25) {
            return;
        }
        final Context appContext = context.getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            ShortcutManager shortcutManager = appContext.getSystemService(ShortcutManager.class);
            if (shortcutManager != null) {
                shortcutManager.reportShortcutUsed(str);
            }
        });
    }

    public static void disableShortcutsForBooks(Context context, List<Long> list) {
        if (Build.VERSION.SDK_INT < 25) {
            return;
        }
        ShortcutManager shortcutManager = (ShortcutManager) context.getSystemService(ShortcutManager.class);
        ArrayList arrayList = new ArrayList();
        Iterator<Long> it = list.iterator();
        while (it.hasNext()) {
            arrayList.add("book_" + it.next().longValue());
        }
        shortcutManager.disableShortcuts(arrayList, context.getString(R.string.app_shortcut_disabled));
    }

    public static class GlideConfig implements GlideModule {
        private static final int MAX_CACHE_SIZE = 20971520;

        @Override // com.bumptech.glide.module.RegistersComponents
        public void registerComponents(Context context, Glide glide, Registry registry) {
        }

        @Override // com.bumptech.glide.module.AppliesOptions
        public void applyOptions(Context context, GlideBuilder glideBuilder) {
            glideBuilder.setDiskCache(new InternalCacheDiskCacheFactory(context, 20971520L));
            glideBuilder.setDefaultRequestOptions(new RequestOptions().format(DecodeFormat.PREFER_ARGB_8888).disallowHardwareConfig());
        }
    }
}
