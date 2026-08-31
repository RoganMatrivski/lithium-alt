package id.my.rgmtrv.lithium_alt

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.database.DatabaseUtils
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.os.Build
import androidx.preference.PreferenceManager
import com.bumptech.glide.Glide
import com.bumptech.glide.GlideBuilder
import com.bumptech.glide.Registry
import com.bumptech.glide.load.DecodeFormat
import com.bumptech.glide.load.engine.cache.InternalCacheDiskCacheFactory
import com.bumptech.glide.module.GlideModule
import com.bumptech.glide.request.RequestOptions
import id.my.rgmtrv.lithium_alt.db.BooksTable
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider
import id.my.rgmtrv.lithium_alt.themes.AppThemeManager
import id.my.rgmtrv.lithium_alt.util.AppExecutors

class App : Application() {

    override fun onCreate() {
        super.onCreate()
        sInstance = this
        upgradePrefsIfNecessary()
        AppThemeManager.getInstance(this).apply()
    }

    private fun upgradePrefsIfNecessary() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        try {
            prefs.getString("volume_pagination", null)
        } catch (unused: ClassCastException) {
            prefs.edit().putString(
                "volume_pagination",
                if (prefs.getBoolean("volume_pagination", false)) "enabled" else "disabled"
            ).apply()
        }
    }

    class GlideConfig : GlideModule {
        override fun registerComponents(context: Context, glide: Glide, registry: Registry) {}

        override fun applyOptions(context: Context, glideBuilder: GlideBuilder) {
            glideBuilder.setDiskCache(InternalCacheDiskCacheFactory(context, MAX_CACHE_SIZE.toLong()))
            glideBuilder.setDefaultRequestOptions(
                RequestOptions().format(DecodeFormat.PREFER_ARGB_8888).disallowHardwareConfig()
            )
        }

        companion object {
            private const val MAX_CACHE_SIZE = 20971520
        }
    }

    companion object {
        const val FILE_PROVIDER = "id.my.rgmtrv.lithium_alt.fileprovider"
        private var sInstance: App? = null

        @JvmStatic
        val app: App?
            get() = sInstance

        @JvmStatic
        val appContext: Context?
            get() = sInstance?.applicationContext

        @JvmStatic
        fun refreshAppShortcuts(context: Context) {
            if (Build.VERSION.SDK_INT < 25) {
                return
            }
            val appContext = context.applicationContext
            AppExecutors.getInstance().diskIO().execute {
                val cursor = DatabaseProvider.getDatabase(appContext).query(
                    BooksTable.TABLE_NAME,
                    arrayOf("_id", BooksTable.COLUMN_TITLE, BooksTable.COLUMN_COVER),
                    DatabaseUtils.concatenateWhere("hidden = 0", "last_open_date != 0"),
                    null,
                    null,
                    null,
                    "last_open_date DESC LIMIT 4"
                ) ?: return@execute
                val shortcuts = ArrayList<ShortcutInfo>()
                try {
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(0)
                        val idStr = "book_$id"
                        val title = cursor.getString(1)
                        val cover = cursor.getString(2)
                        if (!title.isNullOrEmpty()) {
                            val builder = ShortcutInfo.Builder(appContext, idStr)
                                .setShortLabel(title)
                                .setLongLabel(title)
                                .setIntent(
                                    Intent(appContext, ReaderActivity::class.java)
                                        .setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                        .setAction(Intent.ACTION_VIEW)
                                        .putExtra("book_id", id)
                                        .putExtra(ReaderActivity.EXTRA_LAUNCH_SOURCE, ReaderActivity.LAUNCH_SOURCE_APP_SHORTCUT)
                                )
                            val bitmap = if (cover != null) BitmapFactory.decodeFile(cover) else null
                            if (bitmap != null) {
                                builder.setIcon(Icon.createWithBitmap(bitmap))
                            } else {
                                builder.setIcon(Icon.createWithResource(appContext, R.drawable.ic_app_shortcut_no_cover))
                            }
                            shortcuts.add(builder.build())
                        }
                    }
                } finally {
                    cursor.close()
                }
                val shortcutManager = appContext.getSystemService(ShortcutManager::class.java)
                shortcutManager?.dynamicShortcuts = shortcuts
            }
        }

        @JvmStatic
        fun reportAppShortcutUsed(context: Context, str: String) {
            if (Build.VERSION.SDK_INT < 25) {
                return
            }
            val appContext = context.applicationContext
            AppExecutors.getInstance().diskIO().execute {
                val shortcutManager = appContext.getSystemService(ShortcutManager::class.java)
                shortcutManager?.reportShortcutUsed(str)
            }
        }

        @JvmStatic
        fun disableShortcutsForBooks(context: Context, list: List<Long>) {
            if (Build.VERSION.SDK_INT < 25) {
                return
            }
            val shortcutManager = context.getSystemService(ShortcutManager::class.java) ?: return
            val ids = ArrayList<String>()
            for (id in list) {
                ids.add("book_$id")
            }
            shortcutManager.disableShortcuts(ids, context.getString(R.string.app_shortcut_disabled))
        }
    }
}
