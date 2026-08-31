package id.my.rgmtrv.lithium_alt.sync

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.ProgressBar
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import id.my.rgmtrv.lithium_alt.R

class SyncNowPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defStyleRes: Int = 0
) : Preference(context, attrs, defStyleAttr, defStyleRes) {

    private var mSyncing: Boolean = false

    init {
        layoutResource = R.layout.preference_sync_now
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        holder.findViewById(R.id.spacer)?.visibility = if (mSyncing) View.GONE else View.VISIBLE
        (holder.findViewById(R.id.syncing) as? ProgressBar)?.visibility = if (mSyncing) View.VISIBLE else View.GONE
    }

    fun setSyncing(syncing: Boolean) {
        if (syncing != mSyncing) {
            mSyncing = syncing
            setTitle(if (syncing) R.string.pref_sync_syncing else R.string.pref_sync_sync_now_title)
            isSelectable = !syncing
            notifyChanged()
        }
    }
}
