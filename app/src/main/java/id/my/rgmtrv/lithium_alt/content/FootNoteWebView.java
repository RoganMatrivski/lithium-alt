package id.my.rgmtrv.lithium_alt.content;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.util.Log;
import android.webkit.ConsoleMessage;
import android.webkit.JavascriptInterface;
import android.webkit.JsPromptResult;
import android.webkit.MimeTypeMap;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import id.my.rgmtrv.lithium_alt.SettingsHtmlActivity;

public class FootNoteWebView extends WebView {
    private static final String LINKS_SCRIPT = "window.onload = function() {   var elems = document.getElementsByTagName('a');   for (var i = 0; i < elems.length; ++i) {       elems[i].addEventListener('click', function(e) {           e.stopPropagation();           if (this.href.indexOf('javascript:') == 0) {               return;           }           e.preventDefault();           Lithium.openLink(this.href);       });   }};";
    private static final String TAG = "FootNoteWebView";
    private JavaScriptBridge mBridge;
    private Handler mHandler;
    private Listener mListener;
    private BookView.FootNoteProvider mProvider;

    public interface Listener {
        void onFootNoteUrlClicked(String str);
    }

    public FootNoteWebView(Context context, Listener listener) {
        super(context);
        this.mListener = listener;
        this.mHandler = new Handler();
        JavaScriptBridge javaScriptBridge = new JavaScriptBridge(this);
        this.mBridge = javaScriptBridge;
        javaScriptBridge.addObject("Lithium", new FootNoteBridgeInterface());
        setWebViewClient(new WebViewClient() { 
            @Override // android.webkit.WebViewClient
            public WebResourceResponse shouldInterceptRequest(WebView webView, String str) {
                String fileExtensionFromUrl;
                if (FootNoteWebView.this.mProvider == null) {
                    return super.shouldInterceptRequest(webView, str);
                }
                Uri uri = Uri.parse(str);
                if (!SettingsHtmlActivity.EXTRA_FILE.equals(uri.getScheme())) {
                    return super.shouldInterceptRequest(webView, str);
                }
                String path = uri.getPath();
                if (path.startsWith("/")) {
                    path = path.substring(1);
                }
                String footNoteResourceMimeType = FootNoteWebView.this.mProvider.getFootNoteResourceMimeType(path);
                if (footNoteResourceMimeType == null && (fileExtensionFromUrl = MimeTypeMap.getFileExtensionFromUrl(path)) != null) {
                    footNoteResourceMimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(fileExtensionFromUrl);
                }
                return new WebResourceResponse(footNoteResourceMimeType, "UTF-8", FootNoteWebView.this.mProvider.getFootNoteResource(path));
            }

            @Override // android.webkit.WebViewClient
            public boolean shouldOverrideUrlLoading(WebView webView, String str) {
                FootNoteWebView.this.mListener.onFootNoteUrlClicked(str);
                return true;
            }

            @Override // android.webkit.WebViewClient
            public boolean shouldOverrideUrlLoading(WebView webView, WebResourceRequest webResourceRequest) {
                if (!webResourceRequest.isForMainFrame()) {
                    return super.shouldOverrideUrlLoading(webView, webResourceRequest.getUrl().toString());
                }
                return super.shouldOverrideUrlLoading(webView, webResourceRequest);
            }
        });
        setWebChromeClient(new WebChromeClient() { 
            @Override // android.webkit.WebChromeClient
            public boolean onConsoleMessage(ConsoleMessage consoleMessage) {
                String str = "[CONSOLE] " + consoleMessage.message() + " (source: " + consoleMessage.sourceId() + ":" + consoleMessage.lineNumber() + ")";
                int i = AnonymousClass4.$SwitchMap$android$webkit$ConsoleMessage$MessageLevel[consoleMessage.messageLevel().ordinal()];
                if (i == 1) {
                    Log.e(FootNoteWebView.TAG, str);
                } else if (i == 2) {
                    Log.w(FootNoteWebView.TAG, str);
                } else if (i == 3) {
                    Log.d(FootNoteWebView.TAG, str);
                } else if (i == 4 || i == 5) {
                    Log.i(FootNoteWebView.TAG, str);
                }
                return true;
            }

            @Override // android.webkit.WebChromeClient
            public boolean onJsPrompt(WebView webView, String str, String str2, String str3, JsPromptResult jsPromptResult) {
                String strOnPrompt = FootNoteWebView.this.mBridge.onPrompt(str2);
                if (strOnPrompt != null) {
                    jsPromptResult.confirm(strOnPrompt);
                    return true;
                }
                return super.onJsPrompt(webView, str, str2, str3, jsPromptResult);
            }
        });
        getSettings().setJavaScriptEnabled(true);
        getSettings().setAllowFileAccess(true);
    }

    
    class FootNoteBridgeInterface {
        @JavascriptInterface
        public void openLink(final String str) {
            FootNoteWebView.this.mHandler.post(() -> FootNoteWebView.this.mListener.onFootNoteUrlClicked(str));
        }
    }

    
    static  class AnonymousClass4 {
        static final  int[] $SwitchMap$android$webkit$ConsoleMessage$MessageLevel;

        static {
            int[] iArr = new int[ConsoleMessage.MessageLevel.values().length];
            $SwitchMap$android$webkit$ConsoleMessage$MessageLevel = iArr;
            try {
                iArr[ConsoleMessage.MessageLevel.ERROR.ordinal()] = 1;
            } catch (NoSuchFieldError unused) {
            }
            try {
                $SwitchMap$android$webkit$ConsoleMessage$MessageLevel[ConsoleMessage.MessageLevel.WARNING.ordinal()] = 2;
            } catch (NoSuchFieldError unused2) {
            }
            try {
                $SwitchMap$android$webkit$ConsoleMessage$MessageLevel[ConsoleMessage.MessageLevel.DEBUG.ordinal()] = 3;
            } catch (NoSuchFieldError unused3) {
            }
            try {
                $SwitchMap$android$webkit$ConsoleMessage$MessageLevel[ConsoleMessage.MessageLevel.LOG.ordinal()] = 4;
            } catch (NoSuchFieldError unused4) {
            }
            try {
                $SwitchMap$android$webkit$ConsoleMessage$MessageLevel[ConsoleMessage.MessageLevel.TIP.ordinal()] = 5;
            } catch (NoSuchFieldError unused5) {
            }
        }
    }

    public void setProvider(BookView.FootNoteProvider footNoteProvider) {
        this.mProvider = footNoteProvider;
    }

    public void load(String str) {
        BookView.FootNoteProvider footNoteProvider = this.mProvider;
        loadDataWithBaseURL(footNoteProvider != null ? footNoteProvider.getFootNoteBaseUrl() : null, "<html><head></head><body><script type='text/javascript'>window.onload = function() {   var elems = document.getElementsByTagName('a');   for (var i = 0; i < elems.length; ++i) {       elems[i].addEventListener('click', function(e) {           e.stopPropagation();           if (this.href.indexOf('javascript:') == 0) {               return;           }           e.preventDefault();           Lithium.openLink(this.href);       });   }};" + this.mBridge.getSetupJs() + "</script>" + str + "</body></html>", "text/html", "utf-8", null);
    }
}
