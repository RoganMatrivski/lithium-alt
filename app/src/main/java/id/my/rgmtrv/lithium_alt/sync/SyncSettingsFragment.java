package id.my.rgmtrv.lithium_alt.sync;

import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.os.Handler;
import android.text.format.DateUtils;
import android.util.Log;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.FragmentActivity;
import androidx.preference.Preference;
import androidx.preference.PreferenceGroup;
import androidx.preference.SwitchPreferenceCompat;
import id.my.rgmtrv.lithium_alt.R;
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider;
import id.my.rgmtrv.lithium_alt.db.SyncDevicesTable;
import id.my.rgmtrv.lithium_alt.model.ProManager;
import id.my.rgmtrv.lithium_alt.prefs.BasePreferenceFragment;
import id.my.rgmtrv.lithium_alt.util.AsyncHelper;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.Scope;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SyncSettingsFragment extends BasePreferenceFragment implements SyncListener {
    private static final Scope DRIVE_APPDATA_SCOPE = new Scope("https://www.googleapis.com/auth/drive.appdata");
    private static final int REQUEST_SIGN_IN = 1;
    private GoogleSignInAccount mAccount;
    private Preference mAccountPref;
    private GoogleSignInClient mClient;
    private SQLiteDatabase mDatabase;
    private PreferenceGroup mDevicesGroup;
    private SwitchPreferenceCompat mEnabledPref;
    private Handler mHandler;
    private SyncManager mManager;
    private Preference mProRequiredPref;
    private SyncNowPreference mSyncNowPref;
    private AsyncHelper mAsync = new AsyncHelper();
    private Map<String, Preference> mDevicePrefs = new HashMap();

    @Override // androidx.preference.PreferenceFragmentCompat
    public void onCreatePreferences(Bundle bundle, String str) {
        addPreferencesFromResource(R.xml.sync);
        setHasOptionsMenu(true);
        final FragmentActivity fragmentActivityRequireActivity = requireActivity();
        this.mManager = SyncManager.getInstance(fragmentActivityRequireActivity);
        this.mDatabase = DatabaseProvider.getDatabase(fragmentActivityRequireActivity);
        this.mClient = GoogleSignIn.getClient((Activity) fragmentActivityRequireActivity, new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).requestEmail().requestScopes(DRIVE_APPDATA_SCOPE, new Scope[0]).build());
        this.mAccount = GoogleSignIn.getLastSignedInAccount(fragmentActivityRequireActivity);
        this.mProRequiredPref = findPreference("sync_pro_required");
        SwitchPreferenceCompat switchPreferenceCompat = (SwitchPreferenceCompat) findPreference("sync_enabled");
        this.mEnabledPref = switchPreferenceCompat;
        switchPreferenceCompat.setChecked(this.mManager.isEnabled());
        this.mEnabledPref.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() { 
            @Override // androidx.preference.Preference.OnPreferenceChangeListener
            public final boolean onPreferenceChange(Preference preference, Object obj) {
                return lambda$onCreatePreferences$0$SyncSettingsFragment(preference, obj);
            }
        });
        if (!ProManager.isUnlocked(fragmentActivityRequireActivity)) {
            this.mEnabledPref.setEnabled(false);
            this.mProRequiredPref.setVisible(true);
        } else {
            this.mProRequiredPref.setVisible(false);
        }
        this.mAccountPref = findPreference("account");
        updateAccountPref();
        this.mAccountPref.setVisible(this.mEnabledPref.isChecked());
        this.mAccountPref.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() { 
            @Override // androidx.preference.Preference.OnPreferenceClickListener
            public final boolean onPreferenceClick(Preference preference) {
                return lambda$onCreatePreferences$2$SyncSettingsFragment(fragmentActivityRequireActivity, preference);
            }
        });
        SyncNowPreference syncNowPreference = (SyncNowPreference) findPreference("sync_now");
        this.mSyncNowPref = syncNowPreference;
        syncNowPreference.setVisible(this.mEnabledPref.isChecked());
        this.mSyncNowPref.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() { 
            @Override // androidx.preference.Preference.OnPreferenceClickListener
            public final boolean onPreferenceClick(Preference preference) {
                return lambda$onCreatePreferences$3$SyncSettingsFragment(preference);
            }
        });
        PreferenceGroup preferenceGroup = (PreferenceGroup) findPreference("devices");
        this.mDevicesGroup = preferenceGroup;
        preferenceGroup.setVisible(this.mEnabledPref.isChecked());
        if (this.mEnabledPref.isChecked()) {
            fetchAndUpdateDevices();
        }
        Handler handler = new Handler();
        this.mHandler = handler;
        this.mManager.addListener(this, handler);
    }

    public  boolean lambda$onCreatePreferences$0$SyncSettingsFragment(Preference preference, Object obj) {
        return onEnabledSwitchChanged(((Boolean) obj).booleanValue());
    }

    public  boolean lambda$onCreatePreferences$2$SyncSettingsFragment(Activity activity, Preference preference) {
        new AlertDialog.Builder(activity).setMessage(R.string.pref_sync_sign_out_dialog_message).setPositiveButton(R.string.pref_sync_sign_out_dialog_ok, new DialogInterface.OnClickListener() { 
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                lambda$onCreatePreferences$1$SyncSettingsFragment(dialogInterface, i);
            }
        }).setNegativeButton(R.string.pref_sync_sign_out_dialog_cancel, (DialogInterface.OnClickListener) null).show();
        return true;
    }

    public  void lambda$onCreatePreferences$1$SyncSettingsFragment(DialogInterface dialogInterface, int i) {
        signOut();
    }

    public  boolean lambda$onCreatePreferences$3$SyncSettingsFragment(Preference preference) {
        syncNow();
        return true;
    }

    @Override // androidx.fragment.app.Fragment
    public void onResume() {
        super.onResume();
        this.mSyncNowPref.setSyncing(this.mManager.isSyncing());
    }

    @Override // androidx.fragment.app.Fragment
    public void onDestroy() {
        super.onDestroy();
        this.mHandler.removeCallbacksAndMessages(null);
    }

    @Override // androidx.fragment.app.Fragment
    public void onCreateOptionsMenu(Menu menu, MenuInflater menuInflater) {
        menuInflater.inflate(R.menu.sync, menu);
    }

    @Override // androidx.fragment.app.Fragment
    public void onPrepareOptionsMenu(Menu menu) {
        menu.findItem(R.id.revoke_access).setVisible(this.mEnabledPref.isChecked());
    }

    @Override // androidx.fragment.app.Fragment
    public boolean onOptionsItemSelected(MenuItem menuItem) {
        if (menuItem.getItemId() == R.id.revoke_access) {
            new AlertDialog.Builder(getActivity()).setMessage(R.string.pref_sync_revoke_access_dialog_message).setPositiveButton(R.string.pref_sync_revoke_access_dialog_ok, new DialogInterface.OnClickListener() { 
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    lambda$onOptionsItemSelected$4$SyncSettingsFragment(dialogInterface, i);
                }
            }).setNegativeButton(R.string.pref_sync_revoke_access_dialog_cancel, (DialogInterface.OnClickListener) null).show();
            return true;
        }
        return super.onOptionsItemSelected(menuItem);
    }

    public  void lambda$onOptionsItemSelected$4$SyncSettingsFragment(DialogInterface dialogInterface, int i) {
        revokeAccess();
    }

    private void signOut() {
        this.mClient.signOut().addOnSuccessListener(new OnSuccessListener() { 
            @Override // com.google.android.gms.tasks.OnSuccessListener
            public final void onSuccess(Object obj) {
                lambda$signOut$5$SyncSettingsFragment((Void) obj);
            }
        });
    }

    public  void lambda$signOut$5$SyncSettingsFragment(Void r1) {
        this.mAccount = null;
        onEnabledSwitchChanged(false);
    }

    private void revokeAccess() {
        this.mClient.revokeAccess().addOnSuccessListener(new OnSuccessListener() { 
            @Override // com.google.android.gms.tasks.OnSuccessListener
            public final void onSuccess(Object obj) {
                lambda$revokeAccess$6$SyncSettingsFragment((Void) obj);
            }
        });
    }

    public  void lambda$revokeAccess$6$SyncSettingsFragment(Void r1) {
        this.mAccount = null;
        onEnabledSwitchChanged(false);
    }

    private void syncNow() {
        if (this.mManager.isSyncing()) {
            return;
        }
        this.mManager.setNextSyncShouldForceRefresh(true);
        this.mAsync.run(new SyncTask(getActivity(), this.mDatabase), new AsyncHelper.OnDone() { 
            @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.OnDone
            public final void onTaskDone(Object obj) {
                lambda$syncNow$7$SyncSettingsFragment((Boolean) obj);
            }
        });
    }

    public  void lambda$syncNow$7$SyncSettingsFragment(Boolean bool) {
        if (isAdded()) {
            if (bool.booleanValue()) {
                fetchAndUpdateDevices();
            } else {
                Toast.makeText(getActivity(), R.string.pref_sync_sync_now_failed, 0).show();
            }
        }
    }

    private void fetchAndUpdateDevices() {
        Cursor cursorQuery = this.mDatabase.query(SyncDevicesTable.TABLE_NAME, new String[]{"device_id", SyncDevicesTable.COLUMN_MODEL, SyncDevicesTable.COLUMN_LAST_TIMESTAMP}, null, null, null, null, null);
        ArrayList arrayList = new ArrayList();
        while (cursorQuery.moveToNext()) {
            Device device = new Device();
            device.id = cursorQuery.getString(0);
            device.model = cursorQuery.getString(1);
            device.isThisDevice = device.id.equals(this.mManager.getDeviceId());
            device.modifiedTimestamp = cursorQuery.getLong(2);
            arrayList.add(device);
        }
        cursorQuery.close();
        updateDevicesGroup(arrayList);
    }

    private void updateDevicesGroup(List<Device> list) {
        Collections.sort(list, new Comparator() { 
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return SyncSettingsFragment.lambda$updateDevicesGroup$8((Device) obj, (Device) obj2);
            }
        });
        this.mDevicesGroup.removeAll();
        this.mDevicePrefs.clear();
        for (final Device device : list) {
            DevicePreference devicePreference = new DevicePreference(this.mDevicesGroup.getContext(), device.isThisDevice);
            devicePreference.setKey("devices_" + device.id);
            devicePreference.setPersistent(false);
            devicePreference.setTitle(device.model);
            if (device.isThisDevice) {
                devicePreference.setSummary(R.string.pref_sync_devices_this_device);
            } else {
                devicePreference.setSummary(getString(R.string.pref_sync_devices_last_updated, DateUtils.getRelativeTimeSpanString(device.modifiedTimestamp)));
            }
            devicePreference.setOnRemoveClickListener(new DevicePreference.OnRemoveClickListener() { 
                @Override // id.my.rgmtrv.lithium_alt.sync.DevicePreference.OnRemoveClickListener
                public final void onDeviceRemoveClick(DevicePreference devicePreference2) {
                    lambda$updateDevicesGroup$9$SyncSettingsFragment(device, devicePreference2);
                }
            });
            this.mDevicesGroup.addPreference(devicePreference);
            this.mDevicePrefs.put(device.id, devicePreference);
        }
    }

    static  int lambda$updateDevicesGroup$8(Device device, Device device2) {
        if (device.isThisDevice) {
            return -1;
        }
        if (device2.isThisDevice) {
            return 1;
        }
        return device.model.compareToIgnoreCase(device2.model);
    }

    public  void lambda$updateDevicesGroup$9$SyncSettingsFragment(Device device, DevicePreference devicePreference) {
        removeDeviceWithDialog(device);
    }

    private void removeDeviceWithDialog(final Device device) {
        new AlertDialog.Builder(getActivity()).setMessage(getString(R.string.pref_sync_devices_remove_dialog_message, device.model)).setPositiveButton(R.string.pref_sync_devices_remove_dialog_remove, new DialogInterface.OnClickListener() { 
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                lambda$removeDeviceWithDialog$10$SyncSettingsFragment(device, dialogInterface, i);
            }
        }).setNegativeButton(R.string.pref_sync_devices_remove_dialog_cancel, (DialogInterface.OnClickListener) null).show();
    }

    public  void lambda$removeDeviceWithDialog$10$SyncSettingsFragment(Device device, DialogInterface dialogInterface, int i) {
        removeDevice(device.id);
    }

    private void removeDevice(final String str) {
        final DevicePreference devicePreference = (DevicePreference) this.mDevicePrefs.get(str);
        if (devicePreference != null) {
            devicePreference.setRemoving(true);
        }
        this.mAsync.run(new RemoveDeviceTask(getActivity(), str), new AsyncHelper.OnDone() { 
            @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.OnDone
            public final void onTaskDone(Object obj) {
                lambda$removeDevice$11$SyncSettingsFragment(str, devicePreference, (Boolean) obj);
            }
        });
    }

    public  void lambda$removeDevice$11$SyncSettingsFragment(String str, DevicePreference devicePreference, Boolean bool) {
        if (bool.booleanValue()) {
            removeDeviceFromDb(str);
            if (devicePreference != null) {
                this.mDevicePrefs.remove(str);
                this.mDevicesGroup.removePreference(devicePreference);
                return;
            }
            return;
        }
        if (devicePreference != null) {
            devicePreference.setRemoving(false);
        }
        Toast.makeText(getActivity(), R.string.pref_sync_devices_remove_failed, 0).show();
    }

    private void removeDeviceFromDb(String str) {
        this.mDatabase.delete(SyncDevicesTable.TABLE_NAME, "device_id=?", new String[]{str});
    }

    private boolean onEnabledSwitchChanged(boolean z) {
        if (z) {
            if (this.mAccount == null) {
                startActivityForResult(this.mClient.getSignInIntent(), 1);
                return false;
            }
            this.mManager.enable();
        } else {
            this.mManager.disable();
        }
        handleEnableChanged(z);
        return true;
    }

    @Override // androidx.fragment.app.Fragment
    public void onActivityResult(int i, int i2, Intent intent) {
        if (i != 1) {
            return;
        }
        GoogleSignIn.getSignedInAccountFromIntent(intent).addOnSuccessListener(new OnSuccessListener() { 
            @Override // com.google.android.gms.tasks.OnSuccessListener
            public final void onSuccess(Object obj) {
                lambda$onActivityResult$12$SyncSettingsFragment((GoogleSignInAccount) obj);
            }
        }).addOnFailureListener(new OnFailureListener() { 
            @Override // com.google.android.gms.tasks.OnFailureListener
            public final void onFailure(Exception exc) {
                lambda$onActivityResult$13$SyncSettingsFragment(exc);
            }
        });
    }

    public  void lambda$onActivityResult$12$SyncSettingsFragment(GoogleSignInAccount googleSignInAccount) {
        this.mAccount = googleSignInAccount;
        this.mManager.enable();
        handleEnableChanged(true);
    }

    public  void lambda$onActivityResult$13$SyncSettingsFragment(Exception exc) {
        if ((exc instanceof ApiException) && ((ApiException) exc).getStatusCode() == 12501) {
            return;
        }
        Log.e("X", "Sign-in failed: ", exc);
        Toast.makeText(getActivity(), R.string.pref_sync_sign_in_failed, 0).show();
    }

    private void handleEnableChanged(boolean z) {
        this.mEnabledPref.setChecked(z);
        this.mAccountPref.setVisible(z);
        this.mSyncNowPref.setVisible(z);
        this.mDevicesGroup.setVisible(z);
        if (z) {
            updateAccountPref();
            fetchAndUpdateDevices();
            syncNow();
        }
        getActivity().invalidateOptionsMenu();
    }

    private void updateAccountPref() {
        GoogleSignInAccount googleSignInAccount = this.mAccount;
        if (googleSignInAccount != null) {
            this.mAccountPref.setSummary(googleSignInAccount.getEmail());
        }
    }

    public void onProStateChanged() {
        this.mProRequiredPref.setVisible(false);
        this.mEnabledPref.setEnabled(true);
    }

    @Override // id.my.rgmtrv.lithium_alt.sync.SyncListener
    public void onSyncStarted() {
        this.mSyncNowPref.setSyncing(true);
    }

    @Override // id.my.rgmtrv.lithium_alt.sync.SyncListener
    public void onSyncCompleted() {
        this.mSyncNowPref.setSyncing(false);
    }

    private static class SyncTask extends AsyncHelper.Task<Boolean> {
        private Context mContext;
        private SQLiteDatabase mDb;

        public SyncTask(Context context, SQLiteDatabase sQLiteDatabase) {
            this.mContext = context;
            this.mDb = sQLiteDatabase;
        }

        
        @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.Task
        public Boolean run() {
            return Boolean.valueOf(SyncRunner.sync(this.mContext, this.mDb, true));
        }
    }
}
