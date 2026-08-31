package id.my.rgmtrv.lithium_alt.themes

import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.View
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.jaredrummler.android.colorpicker.ColorPickerDialog
import com.jaredrummler.android.colorpicker.ColorPickerDialogListener
import id.my.rgmtrv.lithium_alt.R
import id.my.rgmtrv.lithium_alt.util.Utils

class ThemeEditColorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatTextView(context, attrs, defStyleAttr), View.OnClickListener, ColorPickerDialogListener {

    private var mColor: Int = 0
    private var mContext: Context = context
    private var mFragmentManager: FragmentManager? = null
    private var mFragmentTag: String? = null
    private var mListener: OnColorChangedListener? = null

    fun interface OnColorChangedListener {
        fun onColorChanged(view: View, color: Int)
    }

    override fun onDialogDismissed(dialogId: Int) {}

    init {
        init(context)
    }

    private fun init(context: Context) {
        this.mContext = context
        setTextSize(1, 16.0f)
        gravity = 16
        setCompoundDrawablesWithIntrinsicBounds(R.drawable.themes_theme_circle, 0, 0, 0)
        compoundDrawablePadding = Utils.dpToPx(mContext, 16)
        setOnClickListener(this)
    }

    fun setFragmentManager(fragmentManager: FragmentManager?) {
        this.mFragmentManager = fragmentManager
    }

    fun setFragmentTag(tag: String?) {
        this.mFragmentTag = tag
    }

    fun onFragmentRestored(fragment: Fragment) {
        (fragment as? ColorPickerDialog)?.setColorPickerDialogListener(this)
    }

    fun setColor(color: Int) {
        this.mColor = color
        val alphaColor = color or ViewCompat.MEASURED_STATE_MASK
        val drawable = ContextCompat.getDrawable(mContext, R.drawable.themes_theme_circle)?.mutate() as? GradientDrawable
        drawable?.setColor(alphaColor)
        drawable?.setStroke(
            Utils.dpToPx(mContext, 1),
            ColorUtils.compositeColors(ContextCompat.getColor(mContext, R.color.color_circle_stroke_overlay), alphaColor)
        )
        setCompoundDrawablesWithIntrinsicBounds(drawable, null, null, null)
    }

    fun setOnColorChangedListener(listener: OnColorChangedListener?) {
        this.mListener = listener
    }

    override fun onClick(v: View?) {
        val fm = mFragmentManager ?: return
        val dialog = ColorPickerDialog.newBuilder()
            .setDialogType(ColorPickerDialog.TYPE_PRESETS)
            .setColor(mColor or ViewCompat.MEASURED_STATE_MASK)
            .setAllowCustom(false)
            .setAllowPresets(false)
            .setDialogTitle(R.string.theme_color_dialog_title)
            .setSelectedButtonText(R.string.theme_color_dialog_ok)
            .create()
        dialog.setColorPickerDialogListener(this)
        dialog.show(fm, mFragmentTag)
    }

    override fun onColorSelected(dialogId: Int, color: Int) {
        val rgb = 0x00FFFFFF and color
        setColor(rgb)
        mListener?.onColorChanged(this, rgb)
    }
}
