package id.my.rgmtrv.lithium_alt.sync

import android.content.Context
import android.os.Build
import android.util.AttributeSet
import android.widget.ProgressBar

class SyncNowProgressBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : ProgressBar(context, attrs, defStyleAttr) {

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        if (Build.VERSION.SDK_INT >= 24) {
            onVisibilityAggregated(false)
        }
    }
}
