package id.my.rgmtrv.lithium_alt.content;

import android.os.Build;
import android.text.TextUtils;
import android.util.Log;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class JavaScriptBridge {
    private static final String TAG = "JavaScriptBridge";
    private Map<String, Object> mEmulatedInterfaces;
    private List<String> mExecQueuePendingJS;
    private boolean mUseNative;
    private boolean mUsingExecQueue;
    private WebView mWebView;

    public JavaScriptBridge(WebView webView) {
        this(webView, false);
    }

    public JavaScriptBridge(WebView webView, boolean z) {
        WebView webView2;
        this.mWebView = webView;
        this.mEmulatedInterfaces = new HashMap();
        if (!z && Build.VERSION.SDK_INT >= 17) {
            this.mUseNative = true;
        } else {
            Log.d(TAG, "Using emulated bridge.");
        }
        if (Build.VERSION.SDK_INT < 19) {
            this.mUsingExecQueue = true;
        } else if (Build.VERSION.SDK_INT < 21 && (webView2 = this.mWebView) != null) {
            try {
                webView2.evaluateJavascript("false", null);
            } catch (IllegalStateException e) {
                String message = e.getMessage();
                if (message != null && message.contains("Android 4.3")) {
                    this.mUsingExecQueue = true;
                } else {
                    throw e;
                }
            }
        }
        if (this.mUsingExecQueue) {
            this.mExecQueuePendingJS = new ArrayList();
            addObject("liNativeExecQueue", new ExecQueueInterface());
        }
    }

    public void addObject(String str, Object obj) {
        if (this.mUseNative) {
            this.mWebView.addJavascriptInterface(obj, str);
        } else {
            this.mEmulatedInterfaces.put(str, obj);
        }
    }

    
    public String onPrompt(String str) {
        Method method;
        Object objValueOf;
        if (this.mUseNative) {
            return null;
        }
        try {
            JSONObject jSONObject = new JSONObject(str);
            String string = jSONObject.getString("interface");
            String string2 = jSONObject.getString("method");
            JSONArray jSONArray = jSONObject.getJSONArray("args");
            Object obj = this.mEmulatedInterfaces.get(string);
            Method[] methods = obj.getClass().getMethods();
            int length = methods.length;
            int i = 0;
            while (true) {
                if (i >= length) {
                    method = null;
                    break;
                }
                method = methods[i];
                if (method.getName().equals(string2) && method.getParameterTypes().length == jSONArray.length()) {
                    if (method.getDeclaringClass() == obj.getClass()) {
                        break;
                    }
                    Log.e(TAG, "Skipping method " + string + "." + string2 + "(" + method.getParameterTypes().length + " args) -- method is not declared by class.");
                }
                i++;
            }
            if (method == null) {
                Log.e(TAG, "No method " + string + "." + string2 + "(" + jSONArray.length() + " args) found.");
                return null;
            }
            ArrayList arrayList = new ArrayList();
            Class<?>[] parameterTypes = method.getParameterTypes();
            for (int i2 = 0; i2 < parameterTypes.length; i2++) {
                String name = parameterTypes[i2].getName();
                byte b = -1;
                switch (name.hashCode()) {
                    case -1325958191:
                        if (name.equals("double")) {
                            b = 3;
                        }
                        break;
                    case 104431:
                        if (name.equals("int")) {
                            b = 1;
                        }
                        break;
                    case 3327612:
                        if (name.equals("long")) {
                            b = 2;
                        }
                        break;
                    case 64711720:
                        if (name.equals("boolean")) {
                            b = 4;
                        }
                        break;
                    case 97526364:
                        if (name.equals("float")) {
                            b = 0;
                        }
                        break;
                }
                if (b == 0) {
                    objValueOf = Float.valueOf((float) jSONArray.getDouble(i2));
                } else if (b == 1) {
                    objValueOf = Integer.valueOf(jSONArray.getInt(i2));
                } else if (b == 2) {
                    objValueOf = Long.valueOf(jSONArray.getLong(i2));
                } else if (b == 3) {
                    objValueOf = Double.valueOf(jSONArray.getDouble(i2));
                } else if (b == 4) {
                    objValueOf = Boolean.valueOf(jSONArray.getBoolean(i2));
                } else {
                    objValueOf = jSONArray.get(i2);
                    if (objValueOf == JSONObject.NULL) {
                        objValueOf = null;
                    }
                }
                arrayList.add(objValueOf);
            }
            Object objInvoke = method.invoke(obj, arrayList.toArray());
            JSONObject jSONObject2 = new JSONObject();
            if (objInvoke != null) {
                jSONObject2.put("value", objInvoke);
            }
            return jSONObject2.toString();
        } catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException | JSONException e) {
            e.printStackTrace();
            return null;
        }
    }

    public String getSetupJs() {
        if (this.mUseNative) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (String str : this.mEmulatedInterfaces.keySet()) {
            sb.append(getInterfaceJavaScript(str, this.mEmulatedInterfaces.get(str)));
        }
        return sb.toString();
    }

    private String getInterfaceJavaScript(String str, Object obj) {
        Class<?> cls = obj.getClass();
        StringBuilder sb = new StringBuilder();
        sb.append("window.");
        sb.append(str);
        sb.append(" = {};");
        for (Method method : cls.getMethods()) {
            if (method.getDeclaringClass() == obj.getClass()) {
                ArrayList arrayList = new ArrayList();
                Class<?>[] parameterTypes = method.getParameterTypes();
                for (int i = 0; i < parameterTypes.length; i++) {
                    arrayList.add("arg" + i);
                }
                String strJoin = TextUtils.join(",", arrayList);
                sb.append("window.");
                sb.append(str);
                sb.append(".");
                sb.append(method.getName());
                sb.append("=");
                sb.append("function(");
                sb.append(strJoin);
                sb.append(") {");
                sb.append("var ret = JSON.parse(prompt(JSON.stringify({");
                sb.append("'interface': '");
                sb.append(str);
                sb.append("',");
                sb.append("'method': '");
                sb.append(method.getName());
                sb.append("',");
                sb.append("'args': [");
                sb.append(strJoin);
                sb.append("]");
                sb.append("}))); return ret['value'];};");
            }
        }
        return sb.toString();
    }

    public void addToExecQueue(String str) {
        synchronized (this) {
            this.mExecQueuePendingJS.add(str);
        }
    }

    public void resetExecQueue() {
        synchronized (this) {
            this.mExecQueuePendingJS.clear();
        }
    }

    public boolean isUsingExecQueue() {
        return this.mUsingExecQueue;
    }

    private class ExecQueueInterface {
        private ExecQueueInterface() {
        }

        @JavascriptInterface
        public String getPendingItems() {
            JSONArray jSONArray;
            synchronized (JavaScriptBridge.this) {
                jSONArray = new JSONArray((Collection) JavaScriptBridge.this.mExecQueuePendingJS);
                JavaScriptBridge.this.mExecQueuePendingJS.clear();
            }
            return jSONArray.toString();
        }
    }
}
