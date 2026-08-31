package id.my.rgmtrv.lithium_alt.util

import android.os.Handler
import android.os.Looper
import android.os.Process
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean

class AsyncHelper {
    private val mHandler = Handler(Looper.getMainLooper())
    private val mStrongRefs = mutableListOf<OnDone<*>>()
    private val mDestroyed = AtomicBoolean()

    fun interface OnDone<T> {
        fun onTaskDone(t: T?)
    }

    abstract class Task<T> {
        abstract fun run(): T?
    }

    fun <T> run(task: Task<T>, onDone: OnDone<T>) {
        val wrapped = OnDone<T> { obj ->
            mStrongRefs.remove(onDone)
            onDone.onTaskDone(obj)
        }
        mStrongRefs.add(wrapped)
        TaskRunner(task, WeakReference(wrapped), mDestroyed, mHandler).start()
    }

    fun release() {
        synchronized(mDestroyed) {
            if (mDestroyed.getAndSet(true)) {
                return
            }
            mHandler.removeCallbacksAndMessages(null)
            mStrongRefs.clear()
        }
    }

    private class TaskRunner<T>(
        private val mTask: Task<T>,
        private val mHandlerRef: WeakReference<OnDone<T>>,
        private val mDestroyed: AtomicBoolean,
        private val mHandler: Handler
    ) : Thread() {

        override fun run() {
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
            val result = mTask.run()
            synchronized(mDestroyed) {
                if (mDestroyed.get()) {
                    return
                }
                val onDone = mHandlerRef.get()
                if (onDone != null) {
                    mHandler.post { onDone.onTaskDone(result) }
                }
            }
        }
    }
}
