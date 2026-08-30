package id.my.rgmtrv.lithium_alt.sync;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.Handler;
import android.os.PowerManager;
import android.os.Process;
import android.util.Log;
import androidx.work.Constraints;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class SyncManager {
    private static final String PREFS_NAME = "sync.xml";
    private static final long PULL_RATE_HOURS = 4;
    private static final long PUSH_DELAY_MINUTES = 30;
    private static final long SYNC_AFTER_START_INTERVAL_MS = 7200000;
    private static final String TAG = "SyncManager";
    private static final int VERSION = 1;
    private static final String WORK_PULL_TAG = "sync_pull";
    private static final String WORK_PUSH_TAG = "sync_push";
    private static SyncManager sInstance;
    private static final Object sInstanceLock = new Object();
    private Context mContext;
    private SharedPreferences mPrefs;
    private boolean mSyncIsSoft;
    private Thread mSyncThread;
    private List<SyncListenerInfo> mListeners = new ArrayList();
    private WorkManager mWorkManager = WorkManager.getInstance();

    private SyncManager(Context context) {
        this.mContext = context;
        this.mPrefs = context.getSharedPreferences(PREFS_NAME, 0);
        upgradeMaybe();
    }

    public boolean isEnabled() {
        return this.mPrefs.getBoolean("sync_enabled", false);
    }

    public void enable() {
        this.mPrefs.edit().putBoolean("sync_enabled", true).apply();
        schedulePeriodicSync();
    }

    public void disable() {
        this.mPrefs.edit().putBoolean("sync_enabled", false).apply();
        this.mWorkManager.cancelAllWorkByTag(WORK_PULL_TAG);
        this.mWorkManager.cancelAllWorkByTag(WORK_PUSH_TAG);
    }

    private void reschedulePeriodicSync() {
        this.mWorkManager.cancelAllWorkByTag(WORK_PULL_TAG);
        schedulePeriodicSync();
    }

    private void schedulePeriodicSync() {
        PeriodicWorkRequest.Builder builder = new PeriodicWorkRequest.Builder(SyncPullWorker.class, 4L, TimeUnit.HOURS, PUSH_DELAY_MINUTES, TimeUnit.MINUTES);
        builder.setConstraints(new Constraints.Builder().setRequiresBatteryNotLow(true).setRequiredNetworkType(NetworkType.UNMETERED).build());
        builder.addTag(WORK_PULL_TAG);
        this.mWorkManager.enqueue(builder.build());
    }

    public synchronized String getDeviceId() {
        String string;
        string = this.mPrefs.getString("device_id", null);
        if (string == null) {
            string = generateDeviceId();
            this.mPrefs.edit().putString("device_id", string).apply();
        }
        return string;
    }

    public SharedPreferences getPreferences() {
        return this.mPrefs;
    }

    private String generateDeviceId() {
        return UUID.randomUUID().toString();
    }

    public void notifyDataTouched() {
        if (isEnabled()) {
            this.mWorkManager.cancelAllWorkByTag(WORK_PUSH_TAG);
            this.mWorkManager.enqueue(new OneTimeWorkRequest.Builder(SyncPushWorker.class).setInitialDelay(PUSH_DELAY_MINUTES, TimeUnit.MINUTES).setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).addTag(WORK_PUSH_TAG).build());
        }
    }

    public void startSyncing(boolean z) {
        Thread thread;
        while (true) {
            synchronized (this) {
                thread = this.mSyncThread;
                if (thread == null) {
                    this.mSyncThread = Thread.currentThread();
                    this.mSyncIsSoft = z;
                    thread = null;
                }
            }
            if (thread == null) {
                break;
            }
            try {
                thread.join();
            } catch (InterruptedException e) {
                e.printStackTrace();
                return;
            }
        }
        for (SyncListenerInfo syncListenerInfo : this.mListeners) {
            Handler handler = syncListenerInfo.handlerRef.get();
            final SyncListener syncListener = syncListenerInfo.listenerRef.get();
            if (handler != null && syncListener != null) {
                syncListener.getClass();
                handler.post(new Runnable() { 
                    @Override // java.lang.Runnable
                    public final void run() {
                        syncListener.onSyncStarted();
                    }
                });
            }
        }
    }

    public void endSyncing() {
        synchronized (this) {
            if (this.mSyncThread != Thread.currentThread()) {
                throw new IllegalStateException("Thread isn't the same thread that started sync.");
            }
            this.mSyncThread = null;
        }
        if (this.mSyncIsSoft) {
            return;
        }
        for (SyncListenerInfo syncListenerInfo : this.mListeners) {
            Handler handler = syncListenerInfo.handlerRef.get();
            final SyncListener syncListener = syncListenerInfo.listenerRef.get();
            if (handler != null && syncListener != null) {
                syncListener.getClass();
                handler.post(new Runnable() { 
                    @Override // java.lang.Runnable
                    public final void run() {
                        syncListener.onSyncCompleted();
                    }
                });
            }
        }
    }

    public boolean isSyncing() {
        return (this.mSyncThread == null || this.mSyncIsSoft) ? false : true;
    }

    public void maybeSyncAfterStart(SyncListener syncListener) {
        NetworkInfo activeNetworkInfo;
        if (isEnabled()) {
            if (Build.VERSION.SDK_INT < 21 || !((PowerManager) this.mContext.getSystemService("power")).isPowerSaveMode()) {
                long jCurrentTimeMillis = System.currentTimeMillis();
                if (jCurrentTimeMillis - this.mPrefs.getLong("last_sync_after_start", 0L) <= SYNC_AFTER_START_INTERVAL_MS || (activeNetworkInfo = ((ConnectivityManager) this.mContext.getSystemService("connectivity")).getActiveNetworkInfo()) == null || !activeNetworkInfo.isConnected()) {
                    return;
                }
                this.mPrefs.edit().putLong("last_sync_after_start", jCurrentTimeMillis).apply();
                new SyncAfterStartThread(this.mContext, syncListener).start();
                Log.d(TAG, "Syncing due to start.");
            }
        }
    }

    public void setNextSyncShouldForceRefresh(boolean z) {
        this.mPrefs.edit().putBoolean("next_sync_should_force_refresh", z).apply();
    }

    public boolean shouldNextSyncForceRefresh() {
        boolean z = this.mPrefs.getBoolean("next_sync_should_force_refresh", false);
        setNextSyncShouldForceRefresh(false);
        return z;
    }

    public synchronized void addListener(SyncListener syncListener, Handler handler) {
        SyncListenerInfo syncListenerInfo = new SyncListenerInfo();
        syncListenerInfo.listenerRef = new WeakReference<>(syncListener);
        syncListenerInfo.handlerRef = new WeakReference<>(handler);
        this.mListeners.add(syncListenerInfo);
    }

    public synchronized void removeListener(SyncListener syncListener) {
        for (SyncListenerInfo syncListenerInfo : this.mListeners) {
            if (syncListenerInfo.listenerRef.get() == syncListener) {
                this.mListeners.remove(syncListenerInfo);
                break;
            }
        }
    }

    private void upgradeMaybe() {
        int i = this.mPrefs.getInt("version", -1);
        if (i == 1) {
            return;
        }
        if (i == -1) {
            if (this.mPrefs.getAll().size() <= 0) {
                this.mPrefs.edit().putInt("version", 1).apply();
                return;
            }
            i = 0;
        }
        if (i < 1 && isEnabled()) {
            reschedulePeriodicSync();
        }
        this.mPrefs.edit().putInt("version", 1).apply();
    }

    public static SyncManager getInstance(Context context) {
        if (sInstance == null) {
            synchronized (sInstanceLock) {
                if (sInstance == null) {
                    sInstance = new SyncManager(context.getApplicationContext());
                }
            }
        }
        return sInstance;
    }

    
    static class SyncAfterStartThread extends Thread {
        private Context mContext;
        private Handler mHandler;
        private WeakReference<SyncListener> mListenerRef;

        public SyncAfterStartThread(Context context, SyncListener syncListener) {
            super("SyncAfterStartThread");
            this.mContext = context;
            this.mListenerRef = new WeakReference<>(syncListener);
            this.mHandler = new Handler();
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            Process.setThreadPriority(10);
            Context context = this.mContext;
            SyncRunner.sync(context, DatabaseProvider.getDatabase(context), false);
            this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$run$0$SyncManager$SyncAfterStartThread();
                }
            });
        }

        public  void lambda$run$0$SyncManager$SyncAfterStartThread() {
            SyncListener syncListener = this.mListenerRef.get();
            if (syncListener != null) {
                syncListener.onSyncCompleted();
            }
        }
    }

    private static class SyncListenerInfo {
        WeakReference<Handler> handlerRef;
        WeakReference<SyncListener> listenerRef;

        private SyncListenerInfo() {
        }
    }
}
