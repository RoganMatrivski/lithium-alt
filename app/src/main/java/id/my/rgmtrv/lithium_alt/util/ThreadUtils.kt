package id.my.rgmtrv.lithium_alt.util

import android.os.Handler
import android.os.Looper
import java.util.concurrent.Callable
import java.util.concurrent.ExecutionException
import java.util.concurrent.FutureTask

object ThreadUtils {
    @JvmStatic
    fun <T> runOnMainThread(handler: Handler, callable: Callable<T>): T {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return try {
                callable.call()
            } catch (e: Exception) {
                throw RuntimeException(e)
            }
        }
        val futureTask = FutureTask(callable)
        handler.post(futureTask)
        return try {
            futureTask.get()
        } catch (e2: InterruptedException) {
            throw RuntimeException(e2)
        } catch (e2: ExecutionException) {
            throw RuntimeException(e2)
        }
    }
}
