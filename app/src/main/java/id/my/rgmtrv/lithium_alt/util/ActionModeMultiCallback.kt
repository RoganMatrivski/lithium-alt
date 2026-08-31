package id.my.rgmtrv.lithium_alt.util

import androidx.appcompat.view.ActionMode

interface ActionModeMultiCallback : ActionMode.Callback {
    fun onCheckedItemsChanged(actionMode: ActionMode)
}
