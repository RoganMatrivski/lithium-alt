package id.my.rgmtrv.lithium_alt

import android.os.Bundle
import android.webkit.WebView
import androidx.core.content.ContextCompat
import id.my.rgmtrv.lithium_alt.util.ThemeUtils

class SettingsHtmlActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings_licenses)
        setTitle(intent.getIntExtra(EXTRA_TITLE_ID, -1))
        setDisplayUpButton(true)
        val webView = findViewById<WebView>(R.id.web_view)
        webView.setBackgroundColor(ContextCompat.getColor(this, R.color.color_surface))
        webView.settings.javaScriptEnabled = true
        var url = "file:///android_asset/" + intent.getStringExtra(EXTRA_FILE) + ".html"
        if (ThemeUtils.isInDarkMode(this)) {
            url += "?dark"
        }
        webView.loadUrl(url)
    }

    companion object {
        const val EXTRA_FILE = "file"
        const val EXTRA_TITLE_ID = "title_id"
    }
}
