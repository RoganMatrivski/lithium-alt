package id.my.rgmtrv.lithium_alt.sync

import android.content.Context
import android.view.View
import android.widget.ImageButton
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import id.my.rgmtrv.lithium_alt.R

class DevicePreference(
    context: Context,
    private val mIsThisDevice: Boolean
) : Preference(context), View.OnClickListener {

    private var mListener: OnRemoveClickListener? = null
    private var mRemoving: Boolean = false

    fun interface OnRemoveClickListener {
        fun onDeviceRemoveClick(devicePreference: DevicePreference)
    }

    init {
        init()
    }

    private fun init() {
        widgetLayoutResource = R.layout.device_preference_widget
        isSelectable = false
    }

    private fun updateIcon() {
        val ctx = context
        var d = ContextCompat.getDrawable(ctx, R.drawable.ic_device)?.mutate() ?: return
        if (mIsThisDevice) {
            d = DrawableCompat.wrap(d)
            DrawableCompat.setTint(d, ContextCompat.getColor(ctx, R.color.app_secondary))
        } else {
            d.alpha = 138
        }
        icon = d
    }

    fun setOnRemoveClickListener(listener: OnRemoveClickListener?) {
        this.mListener = listener
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val imageButton = holder.findViewById(R.id.remove_device) as? ImageButton
        imageButton?.visibility = if (mIsThisDevice || mRemoving) View.GONE else View.VISIBLE
        imageButton?.setOnClickListener(this)
        holder.findViewById(R.id.progress)?.visibility = if (mRemoving) View.VISIBLE else View.GONE
    }

    fun setRemoving(removing: Boolean) {
        if (removing != mRemoving) {
            mRemoving = removing
            notifyChanged()
        }
    }

    override fun onClick(v: View?) {
        mListener?.onDeviceRemoveClick(this)
    }
}
