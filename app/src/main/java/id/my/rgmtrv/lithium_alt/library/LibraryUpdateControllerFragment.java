package id.my.rgmtrv.lithium_alt.library;

import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import androidx.fragment.app.Fragment;

public class LibraryUpdateControllerFragment extends Fragment implements LibraryUpdate.Listener {
    private static final String TAG = "TAG";
    private LibraryUpdate.Result mDeferredResult;
    private boolean mForced;
    private boolean mFound;
    private LibraryUpdate.Listener mListener;
    private LibraryUpdate mUpdate;

    @Override // androidx.fragment.app.Fragment
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setRetainInstance(true);
    }

    
    @Override // androidx.fragment.app.Fragment
    public void onAttach(Context context) {
        super.onAttach(context);
        if (context instanceof LibraryUpdate.Listener) {
            this.mListener = (LibraryUpdate.Listener) context;
        }
    }

    @Override // androidx.fragment.app.Fragment
    public void onDetach() {
        super.onDetach();
        this.mListener = null;
    }

    public void startUpdate(boolean z) {
        if (this.mUpdate != null) {
            return;
        }
        Context context = getContext();
        if (context == null) {
            Log.e(TAG, "No context attached.");
        } else {
            this.mUpdate = LibraryUpdate.run(context, this, z);
            this.mForced = z;
        }
    }

    public boolean isActiveOrHasResult() {
        return (this.mUpdate == null && this.mDeferredResult == null) ? false : true;
    }

    public boolean isForced() {
        return this.mForced;
    }

    public boolean hasFound() {
        return this.mFound;
    }

    public LibraryUpdate.Result getResult() {
        return this.mDeferredResult;
    }

    public void clear() {
        this.mForced = false;
        this.mFound = false;
        this.mDeferredResult = null;
        this.mUpdate = null;
    }

    @Override // id.my.rgmtrv.lithium_alt.library.LibraryUpdate.Listener
    public void onLibraryUpdateFoundBook() {
        LibraryUpdate.Listener listener = this.mListener;
        if (listener != null) {
            listener.onLibraryUpdateFoundBook();
        }
        this.mFound = true;
    }

    @Override // id.my.rgmtrv.lithium_alt.library.LibraryUpdate.Listener
    public void onLibraryUpdateAddedBook() {
        LibraryUpdate.Listener listener = this.mListener;
        if (listener != null) {
            listener.onLibraryUpdateAddedBook();
        }
    }

    @Override // id.my.rgmtrv.lithium_alt.library.LibraryUpdate.Listener
    public void onLibraryUpdateDone(LibraryUpdate.Result result) {
        LibraryUpdate.Listener listener = this.mListener;
        if (listener != null) {
            listener.onLibraryUpdateDone(result);
            clear();
        } else {
            this.mDeferredResult = result;
        }
    }
}
