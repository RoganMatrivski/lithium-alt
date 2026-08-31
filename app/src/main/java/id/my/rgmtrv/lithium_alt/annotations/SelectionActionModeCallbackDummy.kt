package id.my.rgmtrv.lithium_alt.annotations

import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem

class SelectionActionModeCallbackDummy(private val mOriginalCallback: ActionMode.Callback) : ActionMode.Callback {
    override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean = false

    override fun onDestroyActionMode(mode: ActionMode) {}

    override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean = false

    override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
        mOriginalCallback.onCreateActionMode(mode, menu)
        return false
    }
}
