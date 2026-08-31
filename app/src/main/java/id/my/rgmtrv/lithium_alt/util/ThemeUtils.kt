package id.my.rgmtrv.lithium_alt.util

import android.content.Context
import android.content.res.Configuration

object ThemeUtils {
    @JvmStatic
    fun isInDarkMode(context: Context): Boolean {
        return (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }
}
