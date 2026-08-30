package id.my.rgmtrv.lithium_alt.sync;

import android.content.Context;
import androidx.work.ListenableWorker;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

public class SyncPushWorker extends Worker {
    public SyncPushWorker(Context context, WorkerParameters workerParameters) {
        super(context, workerParameters);
    }

    @Override // androidx.work.Worker
    public ListenableWorker.Result doWork() {
        Context applicationContext = getApplicationContext();
        if (!SyncManager.getInstance(applicationContext).isEnabled()) {
            return ListenableWorker.Result.success();
        }
        SyncRunner.buildAndPush(applicationContext);
        return ListenableWorker.Result.success();
    }
}
