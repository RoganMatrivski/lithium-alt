package id.my.rgmtrv.lithium_alt.backup;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class BackupEvents {
    private static final List<WeakReference<Observer>> sObservers = new ArrayList();

    public interface Observer {
        void onBackupRestoreEvent();
    }

    public static void addObserver(Observer observer) {
        sObservers.add(new WeakReference<>(observer));
    }

    public static void removeObserver(Observer observer) {
        Iterator<WeakReference<Observer>> it = sObservers.iterator();
        while (it.hasNext()) {
            if (it.next().get() == observer) {
                it.remove();
                return;
            }
        }
    }

    public static void notifyBackupRestored() {
        Iterator<WeakReference<Observer>> it = sObservers.iterator();
        while (it.hasNext()) {
            Observer observer = it.next().get();
            if (observer != null) {
                observer.onBackupRestoreEvent();
            }
        }
    }
}
