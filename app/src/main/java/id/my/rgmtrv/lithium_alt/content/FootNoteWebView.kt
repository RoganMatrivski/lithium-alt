package id.my.rgmtrv.lithium_alt.content

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.MimeTypeMap
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import id.my.rgmtrv.lithium_alt.SettingsHtmlActivity

class FootNoteWebView(
    context: Context,
    private val mListener: Listener
) : WebView(context) {

    private val mBridge: JavaScriptBridge
    private val mHandler: Handler = Handler(Looper.getMainLooper())
    private var mProvider: BookView.FootNoteProvider? = null

    fun interface Listener {
        fun onFootNoteUrlClicked(url: String)
    }

    init {
        mBridge = JavaScriptBridge(this)
        mBridge.addObject("Lithium", FootNoteBridgeInterface())

        webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, url: String): WebResourceResponse? {
                val provider = mProvider ?: return super.shouldInterceptRequest(view, url)
                val uri = Uri.parse(url)
                if (SettingsHtmlActivity.EXTRA_FILE != uri.scheme) {
                    return super.shouldInterceptRequest(view, url)
                }
                var path = uri.path ?: ""
                if (path.startsWith("/")) {
                    path = path.substring(1)
                }
                var mimeType = provider.getFootNoteResourceMimeType(path)
                if (mimeType == null) {
                    val ext = MimeTypeMap.getFileExtensionFromUrl(path)
                    if (ext != null) {
                        mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                    }
                }
                return WebResourceResponse(mimeType, "UTF-8", provider.getFootNoteResource(path))
            }

            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                mListener.onFootNoteUrlClicked(url)
                return true
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (!request.isForMainFrame) {
                    return super.shouldOverrideUrlLoading(view, request.url.toString())
                }
                return super.shouldOverrideUrlLoading(view, request)
            }
        }

        webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
                val str = "[CONSOLE] ${consoleMessage.message()} (source: ${consoleMessage.sourceId()}:${consoleMessage.lineNumber()})"
                when (consoleMessage.messageLevel()) {
                    ConsoleMessage.MessageLevel.ERROR -> Log.e(TAG, str)
                    ConsoleMessage.MessageLevel.WARNING -> Log.w(TAG, str)
                    ConsoleMessage.MessageLevel.DEBUG -> Log.d(TAG, str)
                    ConsoleMessage.MessageLevel.LOG, ConsoleMessage.MessageLevel.TIP -> Log.i(TAG, str)
                    else -> Log.i(TAG, str)
                }
                return true
            }

            override fun onJsPrompt(view: WebView, url: String, message: String, defaultValue: String, result: JsPromptResult): Boolean {
                val strOnPrompt = mBridge.onPrompt(message)
                if (strOnPrompt != null) {
                    result.confirm(strOnPrompt)
                    return true
                }
                return super.onJsPrompt(view, url, message, defaultValue, result)
            }
        }

        settings.javaScriptEnabled = true
        settings.allowFileAccess = true
    }

    inner class FootNoteBridgeInterface {
        @JavascriptInterface
        fun openLink(url: String) {
            mHandler.post {
                mListener.onFootNoteUrlClicked(url)
            }
        }
    }

    fun setProvider(footNoteProvider: BookView.FootNoteProvider?) {
        this.mProvider = footNoteProvider
    }

    fun load(htmlContent: String) {
        val baseUrl = mProvider?.footNoteBaseUrl
        val data = "<html><head></head><body><script type='text/javascript'>$LINKS_SCRIPT${mBridge.setupJs}</script>$htmlContent</body></html>"
        loadDataWithBaseURL(baseUrl, data, "text/html", "utf-8", null)
    }

    companion object {
        private const val LINKS_SCRIPT = "window.onload = function() {   var elems = document.getElementsByTagName('a');   for (var i = 0; i < elems.length; ++i) {       elems[i].addEventListener('click', function(e) {           e.stopPropagation();           if (this.href.indexOf('javascript:') == 0) {               return;           }           e.preventDefault();           Lithium.openLink(this.href);       });   }};"
        private const val TAG = "FootNoteWebView"
    }
}
