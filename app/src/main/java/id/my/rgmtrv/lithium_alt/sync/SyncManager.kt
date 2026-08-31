package id.my.rgmtrv.lithium_alt.sync

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.os.Build
import android.os.Handler
import android.os.PowerManager
import android.os.Process
import android.util.Log
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider
import java.lang.ref.WeakReference
import java.util.UUID
import java.util.concurrent.TimeUnit

class SyncManager private constructor(context: Context) {
    private val mContext: Context = context
    private val mPrefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private var mSyncIsSoft: Boolean = false
    private var mSyncThread: Thread? = null
    private val mListeners: MutableList<SyncListenerInfo> = ArrayList()
    private val mWorkManager: WorkManager = WorkManager.getInstance()

    init {
        upgradeMaybe()
    }

    val isEnabled: Boolean
        get() = mPrefs.getBoolean("sync_enabled", false)

    fun enable() {
        mPrefs.edit().putBoolean("sync_enabled", true).apply()
        schedulePeriodicSync()
    }

    fun disable() {
        mPrefs.edit().putBoolean("sync_enabled", false).apply()
        mWorkManager.cancelAllWorkByTag(WORK_PULL_TAG)
        mWorkManager.cancelAllWorkByTag(WORK_PUSH_TAG)
    }

    private fun reschedulePeriodicSync() {
        mWorkManager.cancelAllWorkByTag(WORK_PULL_TAG)
        schedulePeriodicSync()
    }

    private fun schedulePeriodicSync() {
        val builder = PeriodicWorkRequest.Builder(
            SyncPullWorker::class.java,
            4L,
            TimeUnit.HOURS,
            PUSH_DELAY_MINUTES,
            TimeUnit.MINUTES
        )
        builder.setConstraints(
            Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .setRequiredNetworkType(NetworkType.UNMETERED)
                .build()
        )
        builder.addTag(WORK_PULL_TAG)
        mWorkManager.enqueue(builder.build())
    }

    val deviceId: String
        @Synchronized
        get() {
            var string = mPrefs.getString("device_id", null)
            if (string == null) {
                string = generateDeviceId()
                mPrefs.edit().putString("device_id", string).apply()
            }
            return string
        }

    val preferences: SharedPreferences
        get() = mPrefs

    private fun generateDeviceId(): String {
        return UUID.randomUUID().toString()
    }

    fun notifyDataTouched() {
        if (isEnabled) {
            mWorkManager.cancelAllWorkByTag(WORK_PUSH_TAG)
            val request = OneTimeWorkRequest.Builder(SyncPushWorker::class.java)
                .setInitialDelay(PUSH_DELAY_MINUTES, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .addTag(WORK_PUSH_TAG)
                .build()
            mWorkManager.enqueue(request)
        }
    }

    fun startSyncing(isSoft: Boolean) {
        var thread: Thread?
        while (true) {
            synchronized(this) {
                thread = mSyncThread
                if (thread == null) {
                    mSyncThread = Thread.currentThread()
                    mSyncIsSoft = isSoft
                    thread = null
                }
            }
            if (thread == null) {
                break
            }
            try {
                thread?.join()
            } catch (e: InterruptedException) {
                e.printStackTrace()
                return
            }
        }
        for (syncListenerInfo in mListeners) {
            val handler = syncListenerInfo.handlerRef?.get()
            val syncListener = syncListenerInfo.listenerRef?.get()
            if (handler != null && syncListener != null) {
                handler.post { syncListener.onSyncStarted() }
            }
        }
    }

    fun endSyncing() {
        synchronized(this) {
            if (mSyncThread != Thread.currentThread()) {
                throw IllegalStateException("Thread isn't the same thread that started sync.")
            }
            mSyncThread = null
        }
        if (mSyncIsSoft) {
            return
        }
        for (syncListenerInfo in mListeners) {
            val handler = syncListenerInfo.handlerRef?.get()
            val syncListener = syncListenerInfo.listenerRef?.get()
            if (handler != null && syncListener != null) {
                handler.post { syncListener.onSyncCompleted() }
            }
        }
    }

    val isSyncing: Boolean
        get() = mSyncThread != null && !mSyncIsSoft

    fun maybeSyncAfterStart(syncListener: SyncListener?) {
        if (isEnabled) {
            val powerManager = mContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val isPowerSave = if (Build.VERSION.SDK_INT >= 21) powerManager?.isPowerSaveMode == true else false
            if (!isPowerSave) {
                val currentTimeMillis = System.currentTimeMillis()
                val lastSync = mPrefs.getLong("last_sync_after_start", 0L)
                val connectivityManager = mContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                @Suppress("DEPRECATION")
                val activeNetworkInfo = connectivityManager?.activeNetworkInfo
                if (currentTimeMillis - lastSync <= SYNC_AFTER_START_INTERVAL_MS ||
                    activeNetworkInfo == null ||
                    !activeNetworkInfo.isConnected
                ) {
                    return
                }
                mPrefs.edit().putLong("last_sync_after_start", currentTimeMillis).apply()
                SyncAfterStartThread(mContext, syncListener).start()
                Log.d(TAG, "Syncing due to start.")
            }
        }
    }

    fun setNextSyncShouldForceRefresh(forceRefresh: Boolean) {
        mPrefs.edit().putBoolean("next_sync_should_force_refresh", forceRefresh).apply()
    }

    fun shouldNextSyncForceRefresh(): Boolean {
        val forceRefresh = mPrefs.getBoolean("next_sync_should_force_refresh", false)
        setNextSyncShouldForceRefresh(false)
        return forceRefresh
    }

    @Synchronized
    fun addListener(syncListener: SyncListener, handler: Handler) {
        val syncListenerInfo = SyncListenerInfo().apply {
            listenerRef = WeakReference(syncListener)
            handlerRef = WeakReference(handler)
        }
        mListeners.add(syncListenerInfo)
    }

    @Synchronized
    fun removeListener(syncListener: SyncListener) {
        val it = mListeners.iterator()
        while (it.hasNext()) {
            val info = it.next()
            if (info.listenerRef?.get() === syncListener) {
                it.remove()
                break
            }
        }
    }

    private fun upgradeMaybe() {
        var version = mPrefs.getInt("version", -1)
        if (version == 1) {
            return
        }
        if (version == -1) {
            if (mPrefs.all.isNotEmpty()) {
                version = 0
            } else {
                mPrefs.edit().putInt("version", 1).apply()
                return
            }
        }
        if (version < 1 && isEnabled) {
            reschedulePeriodicSync()
        }
        mPrefs.edit().putInt("version", 1).apply()
    }

    internal class SyncAfterStartThread(
        private val mContext: Context,
        syncListener: SyncListener?
    ) : Thread("SyncAfterStartThread") {
        private val mHandler: Handler = Handler()
        private val mListenerRef: WeakReference<SyncListener?> = WeakReference(syncListener)

        override fun run() {
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
            val db = DatabaseProvider.getDatabase(mContext)
            SyncRunner.sync(mContext, db, false)
            mHandler.post {
                val syncListener = mListenerRef.get()
                syncListener?.onSyncCompleted()
            }
        }
    }

    private class SyncListenerInfo {
        var handlerRef: WeakReference<Handler>? = null
        var listenerRef: WeakReference<SyncListener>? = null
    }

    companion object {
        private const val PREFS_NAME = "sync.xml"
        private const val PULL_RATE_HOURS = 4L
        private const val PUSH_DELAY_MINUTES = 30L
        private const val SYNC_AFTER_START_INTERVAL_MS = 7200000L
        private const val TAG = "SyncManager"
        private const val VERSION = 1
        private const val WORK_PULL_TAG = "sync_pull"
        private const val WORK_PUSH_TAG = "sync_push"

        @Volatile
        private var sInstance: SyncManager? = null
        private val sInstanceLock = Any()

        @JvmStatic
        fun getInstance(context: Context): SyncManager {
            return sInstance ?: synchronized(sInstanceLock) {
                sInstance ?: SyncManager(context.applicationContext).also { sInstance = it }
            }
        }
    }
}
