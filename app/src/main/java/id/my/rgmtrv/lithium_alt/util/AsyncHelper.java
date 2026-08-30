package id.my.rgmtrv.lithium_alt.util;

import android.os.Handler;
import android.os.Process;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class AsyncHelper {
    private Handler mHandler = new Handler();
    private List<OnDone> mStrongRefs = new ArrayList();
    private final AtomicBoolean mDestroyed = new AtomicBoolean();

    public interface OnDone<T> {
        void onTaskDone(T t);
    }

    public static abstract class Task<T> {
        public abstract T run();
    }

    public <T> void run(Task<T> task, final OnDone<T> onDone) {
        OnDone onDone2 = new OnDone() { 
            @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.OnDone
            public final void onTaskDone(Object obj) {
                lambda$run$0$AsyncHelper(onDone, obj);
            }
        };
        this.mStrongRefs.add(onDone2);
        new TaskRunner(task, new WeakReference(onDone2), this.mDestroyed, this.mHandler).start();
    }

    public  void lambda$run$0$AsyncHelper(OnDone onDone, Object obj) {
        this.mStrongRefs.remove(onDone);
        onDone.onTaskDone(obj);
    }

    public void release() {
        synchronized (this.mDestroyed) {
            if (this.mDestroyed.getAndSet(true)) {
                return;
            }
            this.mHandler.removeCallbacksAndMessages(null);
            this.mStrongRefs.clear();
        }
    }

    protected void finalize() throws Throwable {
        super.finalize();
        release();
    }

    private static class TaskRunner<T> extends Thread {
        private final AtomicBoolean mDestroyed;
        private Handler mHandler;
        private WeakReference<OnDone<T>> mHandlerRef;
        private Task<T> mTask;

        public TaskRunner(Task<T> task, WeakReference<OnDone<T>> weakReference, AtomicBoolean atomicBoolean, Handler handler) {
            this.mTask = task;
            this.mHandlerRef = weakReference;
            this.mDestroyed = atomicBoolean;
            this.mHandler = handler;
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            Process.setThreadPriority(10);
            T tRun = this.mTask.run();
            synchronized (this.mDestroyed) {
                if (this.mDestroyed.get()) {
                    return;
                }
                OnDone<T> onDone = this.mHandlerRef.get();
                if (onDone != null) {
                    this.mHandler.post(new CallbackRunnable(onDone, tRun));
                }
            }
        }
    }

    private static class CallbackRunnable<T> implements Runnable {
        private OnDone<T> mOnDone;
        private T mResult;

        public CallbackRunnable(OnDone<T> onDone, T t) {
            this.mOnDone = onDone;
            this.mResult = t;
        }

        @Override // java.lang.Runnable
        public void run() {
            this.mOnDone.onTaskDone(this.mResult);
        }
    }
}
