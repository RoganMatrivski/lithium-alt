package id.my.rgmtrv.lithium_alt.sync

import android.content.Context
import android.util.AttributeSet
import androidx.preference.Preference
import id.my.rgmtrv.lithium_alt.R
import id.my.rgmtrv.lithium_alt.model.ProManager

class ProRequiredPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defStyleRes: Int = 0
) : Preference(context, attrs, defStyleAttr, defStyleRes), Preference.OnPreferenceClickListener {

    init {
        init()
    }

    private fun init() {
        layoutResource = R.layout.preference_pro_required
        onPreferenceClickListener = this
        setSummary(R.string.pref_sync_pro_required)
    }

    override fun onPreferenceClick(preference: Preference): Boolean {
        context.startActivity(ProManager.getUpgradeIntent("sync"))
        return true
    }
}
