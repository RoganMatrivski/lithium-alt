package id.my.rgmtrv.lithium_alt;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.SwitchPreferenceCompat;
import id.my.rgmtrv.lithium_alt.backup.BackupsActivity;
import id.my.rgmtrv.lithium_alt.library.LibraryFolderPreference;
import id.my.rgmtrv.lithium_alt.library.LibraryFolderPreferenceDialog;
import id.my.rgmtrv.lithium_alt.model.ProManager;
import id.my.rgmtrv.lithium_alt.prefs.BasePreferenceFragment;
import id.my.rgmtrv.lithium_alt.sync.SyncActivity;
import id.my.rgmtrv.lithium_alt.sync.SyncManager;
import id.my.rgmtrv.lithium_alt.themes.AppThemeManager;

public class SettingsActivity extends BaseActivity {
    @Override // id.my.rgmtrv.lithium_alt.BaseActivity, androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setContentView(R.layout.activity_settings);
        setDisplayUpButton(true);
    }

    public static class PreferencesFragment extends BasePreferenceFragment {
        private static final String TAG_DIALOG = "dialog";
        private Preference mBuildVersionPref;
        private SyncManager mSyncManager;
        private Preference mSyncPref;

        @Override // androidx.preference.PreferenceFragmentCompat
        public void onCreatePreferences(Bundle bundle, String str) {
            String string;
            addPreferencesFromResource(R.xml.preferences);
            this.mBuildVersionPref = findPreference("build_version");
            try {
                string = getActivity().getPackageManager().getPackageInfo(getActivity().getPackageName(), 0).versionName;
            } catch (PackageManager.NameNotFoundException e) {
                e.printStackTrace();
                string = null;
            }
            if (string != null) {
                if (ProManager.isUnlocked(getActivity())) {
                    string = getString(R.string.pref_build_version_summary_pro, string);
                }
                this.mBuildVersionPref.setSummary(string);
            }
            findPreference("licenses").setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() { 
                @Override // androidx.preference.Preference.OnPreferenceClickListener
                public final boolean onPreferenceClick(Preference preference) {
                    return lambda$onCreatePreferences$0$SettingsActivity$PreferencesFragment(preference);
                }
            });
            findPreference("privacy").setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() { 
                @Override // androidx.preference.Preference.OnPreferenceClickListener
                public final boolean onPreferenceClick(Preference preference) {
                    return lambda$onCreatePreferences$1$SettingsActivity$PreferencesFragment(preference);
                }
            });
            findPreference("backups").setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() { 
                @Override // androidx.preference.Preference.OnPreferenceClickListener
                public final boolean onPreferenceClick(Preference preference) {
                    return lambda$onCreatePreferences$2$SettingsActivity$PreferencesFragment(preference);
                }
            });
            this.mSyncManager = SyncManager.getInstance(getActivity());
            Preference preferenceFindPreference = findPreference("sync");
            this.mSyncPref = preferenceFindPreference;
            preferenceFindPreference.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() { 
                @Override // androidx.preference.Preference.OnPreferenceClickListener
                public final boolean onPreferenceClick(Preference preference) {
                    return lambda$onCreatePreferences$3$SettingsActivity$PreferencesFragment(preference);
                }
            });
            ListPreference listPreference = (ListPreference) findPreference("app_theme");
            final AppThemeManager appThemeManager = AppThemeManager.getInstance(requireContext());
            listPreference.setEntries(getAppThemeEntries());
            listPreference.setEntryValues(getAppThemeValues());
            listPreference.setValue(appThemeManager.getCurrentPrefValue());
            listPreference.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() { 
                @Override // androidx.preference.Preference.OnPreferenceChangeListener
                public final boolean onPreferenceChange(Preference preference, Object obj) {
                    return SettingsActivity.PreferencesFragment.lambda$onCreatePreferences$4(appThemeManager, preference, obj);
                }
            });
            if (Build.VERSION.SDK_INT < 19) {
                SwitchPreferenceCompat switchPreferenceCompat = (SwitchPreferenceCompat) findPreference("fullscreen");
                switchPreferenceCompat.setSummary(R.string.pref_fullscreen_unavailable);
                switchPreferenceCompat.setEnabled(false);
                switchPreferenceCompat.setChecked(false);
            }
        }

        public  boolean lambda$onCreatePreferences$0$SettingsActivity$PreferencesFragment(Preference preference) {
            startActivity(new Intent(getActivity(), (Class<?>) SettingsHtmlActivity.class).putExtra(SettingsHtmlActivity.EXTRA_FILE, "licenses").putExtra(SettingsHtmlActivity.EXTRA_TITLE_ID, R.string.pref_licenses_title));
            return true;
        }

        public  boolean lambda$onCreatePreferences$1$SettingsActivity$PreferencesFragment(Preference preference) {
            startActivity(new Intent("android.intent.action.VIEW").setData(Uri.parse("https://faultexception.github.io/lithium/privacy.html")));
            return true;
        }

        public  boolean lambda$onCreatePreferences$2$SettingsActivity$PreferencesFragment(Preference preference) {
            startActivity(new Intent(getActivity(), (Class<?>) BackupsActivity.class));
            return true;
        }

        public  boolean lambda$onCreatePreferences$3$SettingsActivity$PreferencesFragment(Preference preference) {
            startActivity(new Intent(getActivity(), (Class<?>) SyncActivity.class));
            return true;
        }

        static  boolean lambda$onCreatePreferences$4(AppThemeManager appThemeManager, Preference preference, Object obj) {
            appThemeManager.setTheme((String) obj);
            return true;
        }

        @Override // androidx.preference.PreferenceFragmentCompat, androidx.preference.PreferenceManager.OnDisplayPreferenceDialogListener
        public void onDisplayPreferenceDialog(Preference preference) {
            if (preference instanceof LibraryFolderPreference) {
                if (getParentFragmentManager().findFragmentByTag(TAG_DIALOG) != null) {
                    return;
                }
                LibraryFolderPreferenceDialog libraryFolderPreferenceDialogNewInstance = LibraryFolderPreferenceDialog.newInstance(preference.getKey());
                libraryFolderPreferenceDialogNewInstance.setTargetFragment(this, 0);
                libraryFolderPreferenceDialogNewInstance.show(getParentFragmentManager(), TAG_DIALOG);
                return;
            }
            super.onDisplayPreferenceDialog(preference);
        }

        @Override // androidx.fragment.app.Fragment
        public void onResume() {
            super.onResume();
            this.mSyncPref.setSummary(this.mSyncManager.isEnabled() ? R.string.pref_sync_on : R.string.pref_sync_off);
        }

        private CharSequence[] getAppThemeEntries() {
            if (Build.VERSION.SDK_INT < 21) {
                return new CharSequence[]{getString(R.string.pref_app_theme_light), getString(R.string.pref_app_theme_dark)};
            }
            return new CharSequence[]{getString(R.string.pref_app_theme_light), getString(R.string.pref_app_theme_dark), getString(Build.VERSION.SDK_INT >= 29 ? R.string.pref_app_theme_system_default : R.string.pref_app_theme_battery_saver)};
        }

        private CharSequence[] getAppThemeValues() {
            return Build.VERSION.SDK_INT < 21 ? new CharSequence[]{AppThemeManager.VALUE_LIGHT, AppThemeManager.VALUE_DARK} : new CharSequence[]{AppThemeManager.VALUE_LIGHT, AppThemeManager.VALUE_DARK, AppThemeManager.VALUE_AUTO};
        }
    }
}
