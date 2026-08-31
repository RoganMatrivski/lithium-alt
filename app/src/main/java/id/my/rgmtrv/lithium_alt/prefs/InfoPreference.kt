package id.my.rgmtrv.lithium_alt.prefs

import android.content.Context
import android.util.AttributeSet
import androidx.preference.Preference
import id.my.rgmtrv.lithium_alt.R

class InfoPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defStyleRes: Int = 0
) : Preference(context, attrs, defStyleAttr, defStyleRes) {

    init {
        init()
    }

    private fun init() {
        layoutResource = R.layout.preference_info
        isSelectable = false
    }
}
