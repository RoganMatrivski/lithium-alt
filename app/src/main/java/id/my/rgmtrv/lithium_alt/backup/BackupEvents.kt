package id.my.rgmtrv.lithium_alt.backup

import java.lang.ref.WeakReference

object BackupEvents {
    private val sObservers = mutableListOf<WeakReference<Observer>>()

    fun interface Observer {
        fun onBackupRestoreEvent()
    }

    @JvmStatic
    fun addObserver(observer: Observer) {
        sObservers.add(WeakReference(observer))
    }

    @JvmStatic
    fun removeObserver(observer: Observer) {
        val it = sObservers.iterator()
        while (it.hasNext()) {
            if (it.next().get() === observer) {
                it.remove()
                return
            }
        }
    }

    @JvmStatic
    fun notifyBackupRestored() {
        val it = sObservers.iterator()
        while (it.hasNext()) {
            val observer = it.next().get()
            if (observer != null) {
                observer.onBackupRestoreEvent()
            } else {
                it.remove()
            }
        }
    }
}
