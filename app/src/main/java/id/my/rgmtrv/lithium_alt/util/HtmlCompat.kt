package id.my.rgmtrv.lithium_alt.util

import android.os.Build
import android.text.Html
import android.text.Spanned

object HtmlCompat {
    @JvmStatic
    fun fromHtml(str: String?): Spanned {
        if (str == null) return Html.fromHtml("", Html.FROM_HTML_MODE_LEGACY)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Html.fromHtml(str, Html.FROM_HTML_MODE_LEGACY)
        } else {
            @Suppress("DEPRECATION")
            Html.fromHtml(str)
        }
    }
}
