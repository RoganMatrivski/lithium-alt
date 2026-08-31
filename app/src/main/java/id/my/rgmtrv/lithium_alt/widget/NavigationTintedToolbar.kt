package id.my.rgmtrv.lithium_alt.widget

import android.content.Context
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.util.TypedValue
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat

open class NavigationTintedToolbar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.appcompat.R.attr.toolbarStyle
) : Toolbar(context, attrs, defStyleAttr) {

    private var mColorControlNormal: Int = 0
    private var mColorFetched: Boolean = false

    override fun setNavigationIcon(icon: Drawable?) {
        if (icon == null) {
            super.setNavigationIcon(icon)
            return
        }
        fetchColor()
        val wrapped = DrawableCompat.wrap(icon)
        DrawableCompat.setTint(wrapped, mColorControlNormal)
        super.setNavigationIcon(wrapped)
    }

    private fun fetchColor() {
        if (mColorFetched) {
            return
        }
        val ctx = context
        val theme = ctx.theme
        val typedValue = TypedValue()
        if (theme.resolveAttribute(androidx.appcompat.R.attr.colorControlNormal, typedValue, true)) {
            mColorControlNormal = ContextCompat.getColor(ctx, typedValue.resourceId)
        }
        mColorFetched = true
    }
}
