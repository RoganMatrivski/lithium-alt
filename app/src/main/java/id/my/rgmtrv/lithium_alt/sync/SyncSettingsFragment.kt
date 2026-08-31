package id.my.rgmtrv.lithium_alt.sync

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.format.DateUtils
import android.util.Log
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.preference.Preference
import androidx.preference.PreferenceGroup
import androidx.preference.SwitchPreferenceCompat
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import id.my.rgmtrv.lithium_alt.R
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider
import id.my.rgmtrv.lithium_alt.db.SyncDevicesTable
import id.my.rgmtrv.lithium_alt.model.ProManager
import id.my.rgmtrv.lithium_alt.prefs.BasePreferenceFragment
import id.my.rgmtrv.lithium_alt.util.AsyncHelper
import java.util.Collections

class SyncSettingsFragment : BasePreferenceFragment(), SyncListener {

    private var mAccount: GoogleSignInAccount? = null
    private var mAccountPref: Preference? = null
    private var mClient: GoogleSignInClient? = null
    private var mDatabase: SQLiteDatabase? = null
    private var mDevicesGroup: PreferenceGroup? = null
    private var mEnabledPref: SwitchPreferenceCompat? = null
    private var mHandler: Handler? = null
    private var mManager: SyncManager? = null
    private var mProRequiredPref: Preference? = null
    private var mSyncNowPref: SyncNowPreference? = null
    private val mAsync = AsyncHelper()
    private val mDevicePrefs: MutableMap<String, Preference> = HashMap()

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.sync)
        setHasOptionsMenu(true)
        val activity = requireActivity()
        mManager = SyncManager.getInstance(activity)
        mDatabase = DatabaseProvider.getDatabase(activity)
        mClient = GoogleSignIn.getClient(
            activity,
            GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestScopes(DRIVE_APPDATA_SCOPE)
                .build()
        )
        mAccount = GoogleSignIn.getLastSignedInAccount(activity)
        mProRequiredPref = findPreference("sync_pro_required")
        val enabledPref = findPreference<SwitchPreferenceCompat>("sync_enabled")
        mEnabledPref = enabledPref
        enabledPref?.isChecked = mManager?.isEnabled == true
        enabledPref?.setOnPreferenceChangeListener { _, newValue ->
            onEnabledSwitchChanged(newValue as Boolean)
        }
        if (!ProManager.isUnlocked(activity)) {
            enabledPref?.isEnabled = false
            mProRequiredPref?.isVisible = true
        } else {
            mProRequiredPref?.isVisible = false
        }
        mAccountPref = findPreference("account")
        updateAccountPref()
        mAccountPref?.isVisible = enabledPref?.isChecked == true
        mAccountPref?.setOnPreferenceClickListener {
            AlertDialog.Builder(activity)
                .setMessage(R.string.pref_sync_sign_out_dialog_message)
                .setPositiveButton(R.string.pref_sync_sign_out_dialog_ok) { _, _ -> signOut() }
                .setNegativeButton(R.string.pref_sync_sign_out_dialog_cancel, null)
                .show()
            true
        }
        val syncNowPref = findPreference<SyncNowPreference>("sync_now")
        mSyncNowPref = syncNowPref
        syncNowPref?.isVisible = enabledPref?.isChecked == true
        syncNowPref?.setOnPreferenceClickListener {
            syncNow()
            true
        }
        val devicesGroup = findPreference<PreferenceGroup>("devices")
        mDevicesGroup = devicesGroup
        devicesGroup?.isVisible = enabledPref?.isChecked == true
        if (enabledPref?.isChecked == true) {
            fetchAndUpdateDevices()
        }
        val handler = Handler(Looper.getMainLooper())
        mHandler = handler
        mManager?.addListener(this, handler)
    }

    override fun onResume() {
        super.onResume()
        mSyncNowPref?.setSyncing(mManager?.isSyncing == true)
    }

    override fun onDestroy() {
        super.onDestroy()
        mHandler?.removeCallbacksAndMessages(null)
    }

    @Deprecated("Deprecated in Java")
    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.sync, menu)
    }

    @Deprecated("Deprecated in Java")
    override fun onPrepareOptionsMenu(menu: Menu) {
        menu.findItem(R.id.revoke_access)?.isVisible = mEnabledPref?.isChecked == true
    }

    @Deprecated("Deprecated in Java")
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.revoke_access) {
            val activity = activity ?: return true
            AlertDialog.Builder(activity)
                .setMessage(R.string.pref_sync_revoke_access_dialog_message)
                .setPositiveButton(R.string.pref_sync_revoke_access_dialog_ok) { _, _ -> revokeAccess() }
                .setNegativeButton(R.string.pref_sync_revoke_access_dialog_cancel, null)
                .show()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun signOut() {
        mClient?.signOut()?.addOnSuccessListener {
            mAccount = null
            onEnabledSwitchChanged(false)
        }
    }

    private fun revokeAccess() {
        mClient?.revokeAccess()?.addOnSuccessListener {
            mAccount = null
            onEnabledSwitchChanged(false)
        }
    }

    private fun syncNow() {
        val manager = mManager ?: return
        if (manager.isSyncing) {
            return
        }
        manager.setNextSyncShouldForceRefresh(true)
        val act = activity ?: return
        val db = mDatabase ?: return
        mAsync.run(SyncTask(act, db)) { obj ->
            if (isAdded) {
                if (obj as? Boolean == true) {
                    fetchAndUpdateDevices()
                } else {
                    Toast.makeText(activity, R.string.pref_sync_sync_now_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun fetchAndUpdateDevices() {
        val db = mDatabase ?: return
        val cursor: Cursor = db.query(
            SyncDevicesTable.TABLE_NAME,
            arrayOf("device_id", SyncDevicesTable.COLUMN_MODEL, SyncDevicesTable.COLUMN_LAST_TIMESTAMP),
            null, null, null, null, null
        ) ?: return
        val list = ArrayList<Device>()
        val currentDeviceId = mManager?.deviceId
        try {
            while (cursor.moveToNext()) {
                val device = Device().apply {
                    id = cursor.getString(0)
                    model = cursor.getString(1)
                    isThisDevice = id == currentDeviceId
                    modifiedTimestamp = cursor.getLong(2)
                }
                list.add(device)
            }
        } finally {
            cursor.close()
        }
        updateDevicesGroup(list)
    }

    private fun updateDevicesGroup(list: MutableList<Device>) {
        Collections.sort(list) { d1, d2 ->
            if (d1.isThisDevice) return@sort -1
            if (d2.isThisDevice) return@sort 1
            (d1.model ?: "").compareTo(d2.model ?: "", ignoreCase = true)
        }
        val group = mDevicesGroup ?: return
        group.removeAll()
        mDevicePrefs.clear()
        val ctx = group.context
        for (device in list) {
            val devId = device.id ?: continue
            val pref = DevicePreference(ctx, device.isThisDevice).apply {
                key = "devices_$devId"
                isPersistent = false
                title = device.model
                if (device.isThisDevice) {
                    setSummary(R.string.pref_sync_devices_this_device)
                } else {
                    summary = getString(R.string.pref_sync_devices_last_updated, DateUtils.getRelativeTimeSpanString(device.modifiedTimestamp))
                }
                setOnRemoveClickListener { removeDeviceWithDialog(device) }
            }
            group.addPreference(pref)
            mDevicePrefs[devId] = pref
        }
    }

    private fun removeDeviceWithDialog(device: Device) {
        val act = activity ?: return
        val devId = device.id ?: return
        AlertDialog.Builder(act)
            .setMessage(getString(R.string.pref_sync_devices_remove_dialog_message, device.model ?: ""))
            .setPositiveButton(R.string.pref_sync_devices_remove_dialog_remove) { _, _ -> removeDevice(devId) }
            .setNegativeButton(R.string.pref_sync_devices_remove_dialog_cancel, null)
            .show()
    }

    private fun removeDevice(deviceId: String) {
        val pref = mDevicePrefs[deviceId] as? DevicePreference
        pref?.setRemoving(true)
        val act = activity ?: return
        mAsync.run(RemoveDeviceTask(act, deviceId)) { obj ->
            if (obj as? Boolean == true) {
                removeDeviceFromDb(deviceId)
                if (pref != null) {
                    mDevicePrefs.remove(deviceId)
                    mDevicesGroup?.removePreference(pref)
                }
            } else {
                pref?.setRemoving(false)
                Toast.makeText(activity, R.string.pref_sync_devices_remove_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun removeDeviceFromDb(deviceId: String) {
        mDatabase?.delete(SyncDevicesTable.TABLE_NAME, "device_id=?", arrayOf(deviceId))
    }

    private fun onEnabledSwitchChanged(enabled: Boolean): Boolean {
        if (enabled) {
            if (mAccount == null) {
                val client = mClient ?: return false
                @Suppress("DEPRECATION")
                startActivityForResult(client.signInIntent, REQUEST_SIGN_IN)
                return false
            }
            mManager?.enable()
        } else {
            mManager?.disable()
        }
        handleEnableChanged(enabled)
        return true
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode != REQUEST_SIGN_IN) {
            return
        }
        val task = GoogleSignIn.getSignedInAccountFromIntent(data)
        task.addOnSuccessListener { account ->
            mAccount = account
            mManager?.enable()
            handleEnableChanged(true)
        }.addOnFailureListener { e ->
            if (e is ApiException && e.statusCode == 12501) {
                return@addOnFailureListener
            }
            Log.e("X", "Sign-in failed: ", e)
            Toast.makeText(activity, R.string.pref_sync_sign_in_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleEnableChanged(enabled: Boolean) {
        mEnabledPref?.isChecked = enabled
        mAccountPref?.isVisible = enabled
        mSyncNowPref?.isVisible = enabled
        mDevicesGroup?.isVisible = enabled
        if (enabled) {
            updateAccountPref()
            fetchAndUpdateDevices()
            syncNow()
        }
        activity?.invalidateOptionsMenu()
    }

    private fun updateAccountPref() {
        val account = mAccount
        if (account != null) {
            mAccountPref?.summary = account.email
        }
    }

    fun onProStateChanged() {
        mProRequiredPref?.isVisible = false
        mEnabledPref?.isEnabled = true
    }

    override fun onSyncStarted() {
        mSyncNowPref?.setSyncing(true)
    }

    override fun onSyncCompleted() {
        mSyncNowPref?.setSyncing(false)
    }

    private class SyncTask(context: Context, private val mDb: SQLiteDatabase) : AsyncHelper.Task<Boolean>() {
        private val mContext: Context = context.applicationContext

        override fun run(): Boolean {
            return SyncRunner.sync(mContext, mDb, true)
        }
    }

    companion object {
        private val DRIVE_APPDATA_SCOPE = Scope("https://www.googleapis.com/auth/drive.appdata")
        private const val REQUEST_SIGN_IN = 1
    }
}
