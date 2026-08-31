package id.my.rgmtrv.lithium_alt.sync

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.Worker
import androidx.work.WorkerParameters

class SyncPushWorker(
    context: Context,
    workerParameters: WorkerParameters
) : Worker(context, workerParameters) {

    override fun doWork(): ListenableWorker.Result {
        val applicationContext = applicationContext
        if (!SyncManager.getInstance(applicationContext).isEnabled) {
            return ListenableWorker.Result.success()
        }
        SyncRunner.buildAndPush(applicationContext)
        return ListenableWorker.Result.success()
    }
}
