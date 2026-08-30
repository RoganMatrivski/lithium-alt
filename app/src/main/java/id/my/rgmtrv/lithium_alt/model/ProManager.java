package id.my.rgmtrv.lithium_alt.model;

import android.app.Activity;
import android.app.Dialog;
import android.app.DialogFragment;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.preference.PreferenceManager;
import androidx.appcompat.app.AlertDialog;
import id.my.rgmtrv.lithium_alt.BuildConfig;
import id.my.rgmtrv.lithium_alt.R;
import id.my.rgmtrv.lithium_alt.annotations.AnnotationColors;
import id.my.rgmtrv.lithium_alt.sync.SyncManager;
import id.my.rgmtrv.lithium_alt.themes.ThemeManager;
import id.my.rgmtrv.lithium_alt.util.HtmlCompat;

public class ProManager {
    private static final String PREF_UNLOCKED_KEY = "pro_unlocked";
    private static final String PRO_PACKAGE_NAME = "id.my.rgmtrv.lithium_alt.pro";
    private static final String PRO_PLAY_STORE_URL = "market://details?id=id.my.rgmtrv.lithium_alt.pro&referrer=utm_source%%3Din_app%%26utm_campaign=%s";
    private static final String VENDOR_PACKAGE_NAME = "com.android.vending";
    private static boolean sProChecked;

    public static void checkIfNecessary(Activity activity) {
        setUnlockedState(activity, true);
    }

    private static void handleProActivate(Activity activity) {
        activity.getFragmentManager().beginTransaction().add(new WelcomeDialogFragment(), "pro").commit();
    }

    private static void handleProDeactivate(Context context) {
        boolean z;
        ThemeManager.getInstance(context).resetToDefaults(false);
        SyncManager.getInstance(context).disable();
        SharedPreferences defaultSharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        int i = defaultSharedPreferences.getInt("last_selection_color", 0);
        if (i == 0 || i == -1) {
            return;
        }
        int[] iArr = AnnotationColors.FREE_COLORS;
        int length = iArr.length;
        int i2 = 0;
        while (true) {
            if (i2 >= length) {
                z = false;
                break;
            } else {
                if (iArr[i2] == i) {
                    z = true;
                    break;
                }
                i2++;
            }
        }
        if (z) {
            return;
        }
        defaultSharedPreferences.edit().putInt("last_selection_color", 0).apply();
    }

    private static void setUnlockedState(Activity activity, boolean z) {
        SharedPreferences defaultSharedPreferences = PreferenceManager.getDefaultSharedPreferences(activity);
        boolean zContains = defaultSharedPreferences.contains(PREF_UNLOCKED_KEY);
        boolean z2 = defaultSharedPreferences.getBoolean(PREF_UNLOCKED_KEY, false);
        if (zContains && z2 == z) {
            return;
        }
        defaultSharedPreferences.edit().putBoolean(PREF_UNLOCKED_KEY, z).apply();
        if (zContains) {
            if (z) {
                handleProActivate(activity);
            } else {
                handleProDeactivate(activity);
            }
        }
    }

    public static boolean isUnlocked(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PREF_UNLOCKED_KEY, true);
    }

    public static Intent getUpgradeIntent(String str) {
        return new Intent("android.intent.action.VIEW").setData(Uri.parse(String.format(PRO_PLAY_STORE_URL, str))).addFlags(268435456);
    }

    public static class WelcomeDialogFragment extends DialogFragment {
        public WelcomeDialogFragment() {
            setCancelable(false);
        }

        @Override // android.app.DialogFragment
        public Dialog onCreateDialog(Bundle bundle) {
            Activity activity = getActivity();
            return new AlertDialog.Builder(activity).setTitle(R.string.pro_welcome_title).setMessage(HtmlCompat.fromHtml(activity.getString(R.string.pro_welcome_message))).setPositiveButton(R.string.pro_welcome_close, (DialogInterface.OnClickListener) null).show();
        }
    }
}
