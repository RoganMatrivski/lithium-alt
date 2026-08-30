package id.my.rgmtrv.lithium_alt.util;

import androidx.appcompat.view.ActionMode;

public interface ActionModeMultiCallback extends ActionMode.Callback {
    void onCheckedItemsChanged(ActionMode actionMode);
}
