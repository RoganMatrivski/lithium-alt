package id.my.rgmtrv.lithium_alt.sync;

import android.content.Context;
import androidx.work.ListenableWorker;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider;

public class SyncPullWorker extends Worker {
    public SyncPullWorker(Context context, WorkerParameters workerParameters) {
        super(context, workerParameters);
    }

    @Override // androidx.work.Worker
    public ListenableWorker.Result doWork() {
        Context applicationContext = getApplicationContext();
        if (SyncManager.getInstance(applicationContext).isEnabled()) {
            return SyncRunner.sync(applicationContext, DatabaseProvider.getDatabase(applicationContext), false) ? ListenableWorker.Result.success() : ListenableWorker.Result.failure();
        }
        return ListenableWorker.Result.success();
    }
}
