package id.my.rgmtrv.lithium_alt.model

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentActivity
import androidx.preference.PreferenceManager
import id.my.rgmtrv.lithium_alt.R
import id.my.rgmtrv.lithium_alt.annotations.AnnotationColors
import id.my.rgmtrv.lithium_alt.sync.SyncManager
import id.my.rgmtrv.lithium_alt.themes.ThemeManager
import id.my.rgmtrv.lithium_alt.util.HtmlCompat

object ProManager {
    private const val PREF_UNLOCKED_KEY = "pro_unlocked"
    private const val PRO_PLAY_STORE_URL = "market://details?id=id.my.rgmtrv.lithium_alt.pro&referrer=utm_source%%3Din_app%%26utm_campaign=%s"
    private const val VENDOR_PACKAGE_NAME = "com.android.vending"
    private var sProChecked: Boolean = false

    @JvmStatic
    fun checkIfNecessary(activity: Activity) {
        setUnlockedState(activity, true)
    }

    private fun handleProActivate(activity: Activity) {
        if (activity is FragmentActivity) {
            activity.supportFragmentManager
                .beginTransaction()
                .add(WelcomeDialogFragment(), "pro")
                .commitAllowingStateLoss()
        }
    }

    private fun handleProDeactivate(context: Context) {
        ThemeManager.getInstance(context).resetToDefaults(false)
        SyncManager.getInstance(context).disable()
        val defaultSharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
        val i = defaultSharedPreferences.getInt("last_selection_color", 0)
        if (i == 0 || i == -1) {
            return
        }
        val freeColors = AnnotationColors.FREE_COLORS
        var found = false
        for (color in freeColors) {
            if (color == i) {
                found = true
                break
            }
        }
        if (found) {
            return
        }
        defaultSharedPreferences.edit().putInt("last_selection_color", 0).apply()
    }

    private fun setUnlockedState(activity: Activity, unlocked: Boolean) {
        val defaultSharedPreferences = PreferenceManager.getDefaultSharedPreferences(activity)
        val hasKey = defaultSharedPreferences.contains(PREF_UNLOCKED_KEY)
        val currentUnlocked = defaultSharedPreferences.getBoolean(PREF_UNLOCKED_KEY, false)
        if (hasKey && currentUnlocked == unlocked) {
            return
        }
        defaultSharedPreferences.edit().putBoolean(PREF_UNLOCKED_KEY, unlocked).apply()
        if (hasKey) {
            if (unlocked) {
                handleProActivate(activity)
            } else {
                handleProDeactivate(activity)
            }
        }
    }

    @JvmStatic
    fun isUnlocked(context: Context): Boolean {
        return PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PREF_UNLOCKED_KEY, true)
    }

    @JvmStatic
    fun getUpgradeIntent(campaign: String): Intent {
        return Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse(String.format(PRO_PLAY_STORE_URL, campaign))
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    class WelcomeDialogFragment : DialogFragment() {
        init {
            isCancelable = false
        }

        override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
            val context = requireContext()
            return AlertDialog.Builder(context)
                .setTitle(R.string.pro_welcome_title)
                .setMessage(HtmlCompat.fromHtml(context.getString(R.string.pro_welcome_message)))
                .setPositiveButton(R.string.pro_welcome_close, null as DialogInterface.OnClickListener?)
                .create()
        }
    }
}
