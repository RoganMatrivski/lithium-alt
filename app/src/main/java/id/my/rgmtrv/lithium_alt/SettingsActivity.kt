package id.my.rgmtrv.lithium_alt

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.SwitchPreferenceCompat
import id.my.rgmtrv.lithium_alt.backup.BackupsActivity
import id.my.rgmtrv.lithium_alt.library.LibraryFolderPreference
import id.my.rgmtrv.lithium_alt.model.ProManager
import id.my.rgmtrv.lithium_alt.prefs.BasePreferenceFragment
import id.my.rgmtrv.lithium_alt.sync.SyncActivity
import id.my.rgmtrv.lithium_alt.sync.SyncManager
import id.my.rgmtrv.lithium_alt.themes.AppThemeManager

class SettingsActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        setDisplayUpButton(true)
    }

    class PreferencesFragment : BasePreferenceFragment() {

        private var mBuildVersionPref: Preference? = null
        private var mSyncManager: SyncManager? = null
        private var mSyncPref: Preference? = null

        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            addPreferencesFromResource(R.xml.preferences)
            val activity = requireActivity()
            mBuildVersionPref = findPreference("build_version")
            var versionName: String? = try {
                @Suppress("DEPRECATION")
                activity.packageManager.getPackageInfo(activity.packageName, 0).versionName
            } catch (e: PackageManager.NameNotFoundException) {
                e.printStackTrace()
                null
            }
            if (versionName != null) {
                if (ProManager.isUnlocked(activity)) {
                    versionName = getString(R.string.pref_build_version_summary_pro, versionName)
                }
                mBuildVersionPref?.summary = versionName
            }

            findPreference<Preference>("licenses")?.setOnPreferenceClickListener {
                startActivity(
                    Intent(activity, SettingsHtmlActivity::class.java)
                        .putExtra(SettingsHtmlActivity.EXTRA_FILE, "licenses")
                        .putExtra(SettingsHtmlActivity.EXTRA_TITLE_ID, R.string.pref_licenses_title)
                )
                true
            }

            findPreference<Preference>("privacy")?.setOnPreferenceClickListener {
                startActivity(Intent(Intent.ACTION_VIEW).setData(Uri.parse("https://faultexception.github.io/lithium/privacy.html")))
                true
            }

            findPreference<Preference>("backups")?.setOnPreferenceClickListener {
                startActivity(Intent(activity, BackupsActivity::class.java))
                true
            }

            mSyncManager = SyncManager.getInstance(activity)
            mSyncPref = findPreference("sync")
            mSyncPref?.setOnPreferenceClickListener {
                startActivity(Intent(activity, SyncActivity::class.java))
                true
            }

            val listPref = findPreference<ListPreference>("app_theme")
            val appThemeManager = AppThemeManager.getInstance(requireContext())
            listPref?.entries = getAppThemeEntries()
            listPref?.entryValues = getAppThemeValues()
            listPref?.value = appThemeManager.currentPrefValue
            listPref?.setOnPreferenceChangeListener { _, newValue ->
                appThemeManager.setTheme(newValue as String)
                true
            }

            if (Build.VERSION.SDK_INT < 19) {
                findPreference<SwitchPreferenceCompat>("fullscreen")?.apply {
                    setSummary(R.string.pref_fullscreen_unavailable)
                    isEnabled = false
                    isChecked = false
                }
            }
        }

        override fun onResume() {
            super.onResume()
            val syncOn = mSyncManager?.isEnabled == true
            mSyncPref?.setSummary(if (syncOn) R.string.pref_sync_on else R.string.pref_sync_off)
            val folderPref = findPreference<Preference>("library_folder")
            if (folderPref is LibraryFolderPreference) {
                folderPref.updateSummary()
            }
        }

        private fun getAppThemeEntries(): Array<CharSequence> {
            if (Build.VERSION.SDK_INT < 21) {
                return arrayOf(getString(R.string.pref_app_theme_light), getString(R.string.pref_app_theme_dark))
            }
            return arrayOf(
                getString(R.string.pref_app_theme_light),
                getString(R.string.pref_app_theme_dark),
                getString(if (Build.VERSION.SDK_INT >= 29) R.string.pref_app_theme_system_default else R.string.pref_app_theme_battery_saver)
            )
        }

        private fun getAppThemeValues(): Array<CharSequence> {
            return if (Build.VERSION.SDK_INT < 21) {
                arrayOf(AppThemeManager.VALUE_LIGHT, AppThemeManager.VALUE_DARK)
            } else {
                arrayOf(AppThemeManager.VALUE_LIGHT, AppThemeManager.VALUE_DARK, AppThemeManager.VALUE_AUTO)
            }
        }
    }
}
