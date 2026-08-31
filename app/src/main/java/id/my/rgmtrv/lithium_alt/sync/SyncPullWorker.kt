package id.my.rgmtrv.lithium_alt.sync

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.Worker
import androidx.work.WorkerParameters
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider

class SyncPullWorker(
    context: Context,
    workerParameters: WorkerParameters
) : Worker(context, workerParameters) {

    override fun doWork(): ListenableWorker.Result {
        val applicationContext = applicationContext
        if (SyncManager.getInstance(applicationContext).isEnabled) {
            val db = DatabaseProvider.getDatabase(applicationContext)
            val success = SyncRunner.sync(applicationContext, db, false)
            return if (success) ListenableWorker.Result.success() else ListenableWorker.Result.failure()
        }
        return ListenableWorker.Result.success()
    }
}
