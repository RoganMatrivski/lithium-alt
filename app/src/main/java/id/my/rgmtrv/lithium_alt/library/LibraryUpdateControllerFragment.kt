package id.my.rgmtrv.lithium_alt.library

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment

class LibraryUpdateControllerFragment : Fragment(), LibraryUpdate.Listener {

    private var mDeferredResult: LibraryUpdate.Result? = null
    private var mForced: Boolean = false
    private var mFound: Boolean = false
    private var mListener: LibraryUpdate.Listener? = null
    private var mUpdate: LibraryUpdate? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        retainInstance = true
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        if (context is LibraryUpdate.Listener) {
            this.mListener = context
        }
    }

    override fun onDetach() {
        super.onDetach()
        this.mListener = null
    }

    fun startUpdate(forced: Boolean) {
        if (this.mUpdate != null) {
            return
        }
        val context = context
        if (context == null) {
            Log.e(TAG, "No context attached.")
        } else {
            this.mUpdate = LibraryUpdate.run(context, this, forced)
            this.mForced = forced
        }
    }

    val isActiveOrHasResult: Boolean
        get() = this.mUpdate != null || this.mDeferredResult != null

    val isForced: Boolean
        get() = mForced

    val hasFound: Boolean
        get() = mFound

    val result: LibraryUpdate.Result?
        get() = mDeferredResult

    fun clear() {
        mForced = false
        mFound = false
        mDeferredResult = null
        mUpdate = null
    }

    override fun onLibraryUpdateFoundBook() {
        mListener?.onLibraryUpdateFoundBook()
        mFound = true
    }

    override fun onLibraryUpdateAddedBook() {
        mListener?.onLibraryUpdateAddedBook()
    }

    override fun onLibraryUpdateDone(result: LibraryUpdate.Result) {
        val listener = mListener
        if (listener != null) {
            listener.onLibraryUpdateDone(result)
            clear()
        } else {
            mDeferredResult = result
        }
    }

    companion object {
        private const val TAG = "TAG"
    }
}
