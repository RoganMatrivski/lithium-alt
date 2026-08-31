package id.my.rgmtrv.lithium_alt.util

import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executor
import java.util.concurrent.Executors

class AppExecutors private constructor(
    private val diskIO: Executor,
    private val networkIO: Executor,
    private val mainThread: Executor
) {
    fun diskIO(): Executor = diskIO
    fun networkIO(): Executor = networkIO
    fun mainThread(): Executor = mainThread

    private class MainThreadExecutor : Executor {
        private val mainThreadHandler = Handler(Looper.getMainLooper())

        override fun execute(command: Runnable) {
            mainThreadHandler.post(command)
        }
    }

    companion object {
        private val LOCK = Any()
        @Volatile
        private var sInstance: AppExecutors? = null

        @JvmStatic
        fun getInstance(): AppExecutors {
            return sInstance ?: synchronized(LOCK) {
                sInstance ?: AppExecutors(
                    Executors.newFixedThreadPool(3),
                    Executors.newFixedThreadPool(3),
                    MainThreadExecutor()
                ).also { sInstance = it }
            }
        }
    }
}
