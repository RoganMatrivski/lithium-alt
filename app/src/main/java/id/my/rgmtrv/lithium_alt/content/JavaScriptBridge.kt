package id.my.rgmtrv.lithium_alt.content

import android.os.Build
import android.text.TextUtils
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebView
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method
import java.util.ArrayList
import java.util.HashMap

class JavaScriptBridge(
    private val mWebView: WebView?,
    emulate: Boolean = false
) {
    private val mEmulatedInterfaces: MutableMap<String, Any> = HashMap()
    private var mExecQueuePendingJS: MutableList<String>? = null
    private var mUseNative = false
    private var mUsingExecQueue = false

    constructor(webView: WebView?) : this(webView, false)

    init {
        if (!emulate && Build.VERSION.SDK_INT >= 17) {
            mUseNative = true
        } else {
            Log.d(TAG, "Using emulated bridge.")
        }
        if (Build.VERSION.SDK_INT < 19) {
            mUsingExecQueue = true
        } else if (Build.VERSION.SDK_INT < 21 && mWebView != null) {
            try {
                mWebView.evaluateJavascript("false", null)
            } catch (e: IllegalStateException) {
                val message = e.message
                if (message != null && message.contains("Android 4.3")) {
                    mUsingExecQueue = true
                } else {
                    throw e
                }
            }
        }
        if (mUsingExecQueue) {
            mExecQueuePendingJS = ArrayList()
            addObject("liNativeExecQueue", ExecQueueInterface())
        }
    }

    fun addObject(name: String, obj: Any) {
        if (mUseNative) {
            mWebView?.addJavascriptInterface(obj, name)
        } else {
            mEmulatedInterfaces[name] = obj
        }
    }

    fun onPrompt(prompt: String): String? {
        val method: Method?
        var objValueOf: Any?
        if (mUseNative) {
            return null
        }
        try {
            val jsonObject = JSONObject(prompt)
            val ifaceName = jsonObject.getString("interface")
            val methodName = jsonObject.getString("method")
            val argsArray = jsonObject.getJSONArray("args")
            val targetObj = mEmulatedInterfaces[ifaceName] ?: return null
            val methods = targetObj.javaClass.methods
            var foundMethod: Method? = null
            for (m in methods) {
                if (m.name == methodName && m.parameterTypes.size == argsArray.length()) {
                    if (m.declaringClass == targetObj.javaClass) {
                        foundMethod = m
                        break
                    }
                    Log.e(TAG, "Skipping method $ifaceName.$methodName(${m.parameterTypes.size} args) -- method is not declared by class.")
                }
            }
            method = foundMethod
            if (method == null) {
                Log.e(TAG, "No method $ifaceName.$methodName(${argsArray.length()} args) found.")
                return null
            }
            val argList = ArrayList<Any?>()
            val paramTypes = method.parameterTypes
            for (i in paramTypes.indices) {
                val pName = paramTypes[i].name
                when (pName) {
                    "float" -> objValueOf = argsArray.getDouble(i).toFloat()
                    "int" -> objValueOf = argsArray.getInt(i)
                    "long" -> objValueOf = argsArray.getLong(i)
                    "double" -> objValueOf = argsArray.getDouble(i)
                    "boolean" -> objValueOf = argsArray.getBoolean(i)
                    else -> {
                        objValueOf = argsArray.get(i)
                        if (objValueOf == JSONObject.NULL) {
                            objValueOf = null
                        }
                    }
                }
                argList.add(objValueOf)
            }
            val invoked = method.invoke(targetObj, *argList.toTypedArray())
            val resObj = JSONObject()
            if (invoked != null) {
                resObj.put("value", invoked)
            }
            return resObj.toString()
        } catch (e: Exception) {
            when (e) {
                is IllegalAccessException, is IllegalArgumentException, is InvocationTargetException, is JSONException -> {
                    e.printStackTrace()
                    return null
                }
                else -> throw e
            }
        }
    }

    val setupJs: String
        get() {
            if (mUseNative) {
                return ""
            }
            val sb = StringBuilder()
            for (ifaceName in mEmulatedInterfaces.keys) {
                val obj = mEmulatedInterfaces[ifaceName]
                if (obj != null) {
                    sb.append(getInterfaceJavaScript(ifaceName, obj))
                }
            }
            return sb.toString()
        }

    private fun getInterfaceJavaScript(ifaceName: String, obj: Any): String {
        val cls = obj.javaClass
        val sb = StringBuilder()
        sb.append("window.").append(ifaceName).append(" = {};")
        for (method in cls.methods) {
            if (method.declaringClass == obj.javaClass) {
                val args = ArrayList<String>()
                val paramTypes = method.parameterTypes
                for (i in paramTypes.indices) {
                    args.add("arg$i")
                }
                val joinedArgs = TextUtils.join(",", args)
                sb.append("window.").append(ifaceName).append(".").append(method.name).append("=")
                sb.append("function(").append(joinedArgs).append(") {")
                sb.append("var ret = JSON.parse(prompt(JSON.stringify({")
                sb.append("'interface': '").append(ifaceName).append("',")
                sb.append("'method': '").append(method.name).append("',")
                sb.append("'args': [").append(joinedArgs).append("]")
                sb.append("}))); return ret['value'];};")
            }
        }
        return sb.toString()
    }

    fun addToExecQueue(js: String) {
        synchronized(this) {
            mExecQueuePendingJS?.add(js)
        }
    }

    fun resetExecQueue() {
        synchronized(this) {
            mExecQueuePendingJS?.clear()
        }
    }

    val isUsingExecQueue: Boolean
        get() = mUsingExecQueue

    private inner class ExecQueueInterface {
        @JavascriptInterface
        fun getPendingItems(): String {
            val jsonArray: JSONArray
            synchronized(this@JavaScriptBridge) {
                jsonArray = JSONArray(mExecQueuePendingJS ?: emptyList<String>())
                mExecQueuePendingJS?.clear()
            }
            return jsonArray.toString()
        }
    }

    companion object {
        private const val TAG = "JavaScriptBridge"
    }
}
