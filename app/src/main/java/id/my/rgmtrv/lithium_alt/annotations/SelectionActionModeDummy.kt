package id.my.rgmtrv.lithium_alt.annotations

import android.view.ActionMode
import android.view.Menu
import android.view.MenuInflater
import android.view.View

class SelectionActionModeDummy : ActionMode() {
    override fun finish() {}

    override fun getCustomView(): View? = null

    override fun getMenu(): Menu? = null

    override fun getMenuInflater(): MenuInflater? = null

    override fun getSubtitle(): CharSequence? = null

    override fun getTitle(): CharSequence? = null

    override fun invalidate() {}

    override fun setCustomView(view: View?) {}

    override fun setSubtitle(resId: Int) {}

    override fun setSubtitle(charSequence: CharSequence?) {}

    override fun setTitle(resId: Int) {}

    override fun setTitle(charSequence: CharSequence?) {}
}
