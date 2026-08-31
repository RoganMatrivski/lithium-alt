package id.my.rgmtrv.lithium_alt.themes

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.preference.PreferenceManager

class AppThemeManager private constructor(context: Context, sdkVersion: Int = Build.VERSION.SDK_INT) {
    private val mContext: Context = context.applicationContext ?: context
    private val mPrefs: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(mContext)
    private val mSdkVersion: Int = sdkVersion

    private fun getNightModeForPref(str: String): Int {
        return when (str) {
            VALUE_DARK -> AppCompatDelegate.MODE_NIGHT_YES
            VALUE_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            else -> if (mSdkVersion >= 29) AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM else AppCompatDelegate.MODE_NIGHT_AUTO_BATTERY
        }
    }

    private val defaultPrefValue: String
        get() = if (mSdkVersion >= 21) VALUE_AUTO else VALUE_LIGHT

    val currentPrefValue: String
        get() {
            val string = mPrefs.getString("app_theme", defaultPrefValue) ?: defaultPrefValue
            return if (mSdkVersion >= 21 || VALUE_AUTO != string) string else VALUE_LIGHT
        }

    fun setTheme(str: String) {
        mPrefs.edit().putString("app_theme", str).apply()
        apply(str)
    }

    private fun apply(str: String) {
        AppCompatDelegate.setDefaultNightMode(getNightModeForPref(str))
    }

    fun apply() {
        apply(currentPrefValue)
    }

    companion object {
        const val VALUE_AUTO = "auto"
        const val VALUE_DARK = "dark"
        const val VALUE_LIGHT = "light"

        @Volatile
        private var sInstance: AppThemeManager? = null
        private val sInstanceLock = Any()

        @JvmStatic
        fun getInstance(context: Context): AppThemeManager {
            return sInstance ?: synchronized(sInstanceLock) {
                sInstance ?: AppThemeManager(context).also { sInstance = it }
            }
        }

        @JvmStatic
        fun createForTest(context: Context, sdkVersion: Int): AppThemeManager {
            return AppThemeManager(context, sdkVersion)
        }
    }
}
