package id.my.rgmtrv.lithium_alt.annotations;

import android.view.ActionMode;
import android.view.Menu;
import android.view.MenuItem;

public class SelectionActionModeCallbackDummy implements ActionMode.Callback {
    private ActionMode.Callback mOriginalCallback;

    @Override // android.view.ActionMode.Callback
    public boolean onActionItemClicked(ActionMode actionMode, MenuItem menuItem) {
        return false;
    }

    @Override // android.view.ActionMode.Callback
    public void onDestroyActionMode(ActionMode actionMode) {
    }

    @Override // android.view.ActionMode.Callback
    public boolean onPrepareActionMode(ActionMode actionMode, Menu menu) {
        return false;
    }

    public SelectionActionModeCallbackDummy(ActionMode.Callback callback) {
        this.mOriginalCallback = callback;
    }

    @Override // android.view.ActionMode.Callback
    public boolean onCreateActionMode(ActionMode actionMode, Menu menu) {
        this.mOriginalCallback.onCreateActionMode(actionMode, menu);
        return false;
    }
}
