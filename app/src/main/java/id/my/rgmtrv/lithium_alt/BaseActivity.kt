package id.my.rgmtrv.lithium_alt

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.view.ActionMode
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.preference.PreferenceManager
import id.my.rgmtrv.lithium_alt.model.ProManager
import id.my.rgmtrv.lithium_alt.themes.AppThemeManager
import id.my.rgmtrv.lithium_alt.util.AsyncHelper
import id.my.rgmtrv.lithium_alt.util.DialogUtils
import id.my.rgmtrv.lithium_alt.util.Utils
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStreamWriter
import kotlin.math.max

open class BaseActivity : AppCompatActivity() {

    private val mAsync = AsyncHelper()
    private var mDrawerLayout: DrawerLayout? = null
    private var mProState: Boolean = false
    private var mRequiresPermissions: Boolean = true
    private var mToolbar: Toolbar? = null
    private var mToolbarHasElevation: Boolean = true
    private var mToolbarVisible: Boolean = true
    private var mUseScreenSettings: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (mRequiresPermissions && !checkCriticalPermissions()) {
            startActivity(Intent(this, PermissionRequiredActivity::class.java))
            finish()
        }
        mProState = ProManager.isUnlocked(this)
    }

    override fun setContentView(layoutResID: Int) {
        super.setContentView(layoutResID)
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        mToolbar = toolbar
        setToolbar(toolbar)
        val viewGroup = findViewById<ViewGroup>(android.R.id.content)
        if (viewGroup != null && viewGroup.childCount > 0) {
            val childAt = viewGroup.getChildAt(0)
            if (childAt is DrawerLayout) {
                mDrawerLayout = childAt
            }
        }
    }

    fun setToolbarHasElevation(hasElevation: Boolean) {
        this.mToolbarHasElevation = hasElevation
    }

    fun setToolbarVisible(visible: Boolean) {
        this.mToolbarVisible = visible
        this.mToolbar?.visibility = if (visible) View.VISIBLE else View.INVISIBLE
    }

    fun setUseScreenSettings(useScreenSettings: Boolean) {
        this.mUseScreenSettings = useScreenSettings
    }

    fun setRequiresPermissions(requiresPermissions: Boolean) {
        this.mRequiresPermissions = requiresPermissions
    }

    fun setNoWindowBackground() {
        window.setBackgroundDrawable(null)
    }

    val toolbar: Toolbar?
        get() = mToolbar

    fun setToolbar(toolbar: Toolbar?) {
        this.mToolbar = toolbar
        if (toolbar != null) {
            if (mToolbarHasElevation) {
                ViewCompat.setElevation(toolbar, Utils.dpToPx(this, 4).toFloat())
            }
            setSupportActionBar(mToolbar)
        }
    }

    fun setDisplayUpButton(displayUp: Boolean) {
        supportActionBar?.setDisplayHomeAsUpEnabled(displayUp)
    }

    override fun onSupportActionModeStarted(mode: ActionMode) {
        super.onSupportActionModeStarted(mode)
        val win = window
        val viewFindViewById = win.findViewById<View>(R.id.action_mode_bar)
        if (viewFindViewById != null) {
            val elevation = if ((mToolbar != null && mToolbarVisible) || !mToolbarHasElevation) 0 else Utils.dpToPx(this, 4)
            ViewCompat.setElevation(viewFindViewById, elevation.toFloat())
        }
        if (Build.VERSION.SDK_INT >= 21) {
            val color = ContextCompat.getColor(this, R.color.action_mode_color_status_bg)
            if (ViewCompat.isLaidOut(win.decorView)) {
                ObjectAnimator.ofArgb(win, "statusBarColor", getStatusBarColor(), color).start()
            } else {
                win.statusBarColor = color
            }
        }
    }

    override fun onSupportActionModeFinished(mode: ActionMode) {
        super.onSupportActionModeFinished(mode)
        if (Build.VERSION.SDK_INT >= 21) {
            resetStatusBarColor()
        }
    }

    private fun resetStatusBarColor() {
        val animator = ObjectAnimator.ofArgb(window, "statusBarColor", getStatusBarColor())
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                mDrawerLayout?.postDelayed({
                    window.statusBarColor = 0
                }, 30L)
            }
        })
        animator.start()
    }

    private fun getStatusBarColor(): Int {
        val drawer = mDrawerLayout
        if (drawer != null) {
            val bg = drawer.statusBarBackgroundDrawable
            if (bg is ColorDrawable) {
                return bg.color
            }
        }
        return window.statusBarColor
    }

    override fun onPause() {
        super.onPause()
        mProState = ProManager.isUnlocked(this)
    }

    override fun onResume() {
        super.onResume()
        updateScreenSettings()
        ProManager.checkIfNecessary(this)
        if (mProState != ProManager.isUnlocked(this)) {
            onProStateChanged()
        }
    }

    open fun onProStateChanged() {
        Log.e(TAG, "onProStateChanged")
    }

    open fun updateScreenSettings() {
        if (mUseScreenSettings) {
            val prefs = PreferenceManager.getDefaultSharedPreferences(this)
            findViewById<View>(android.R.id.content)?.keepScreenOn = prefs.getBoolean("keep_screen_on", true)
            val rotation = prefs.getString("screen_rotation", AppThemeManager.VALUE_AUTO)
            val orientation = when (rotation) {
                "portrait" -> 1
                "landscape" -> 0
                else -> -1
            }
            try {
                requestedOrientation = orientation
            } catch (e: IllegalStateException) {
                val message = e.message
                if (message != null && message.contains("fullscreen")) {
                    Log.e(TAG, "Failed to set orientation.", e)
                } else {
                    throw e
                }
            }
            setScreenBrightness(prefs.getFloat("brightness", 0.5f), prefs.getBoolean("brightness_auto", true))
        }
    }

    fun setScreenBrightness(brightness: Float, auto: Boolean) {
        var b = brightness
        if (Build.VERSION.SDK_INT < 19) {
            b = max(0.01f, b)
        }
        val win = window
        val attrs = win.attributes
        if (auto) {
            b = -1.0f
        }
        attrs.screenBrightness = b
        win.attributes = attrs
    }

    fun checkCriticalPermissions(): Boolean {
        if (Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageLegacy()) {
            return ContextCompat.checkSelfPermission(this, "android.permission.READ_EXTERNAL_STORAGE") == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(this, "android.permission.WRITE_EXTERNAL_STORAGE") == PackageManager.PERMISSION_GRANTED
        }
        return Environment.isExternalStorageManager()
    }

    fun startFeedback(runnable: Runnable?) {
        val progressDialog = DialogUtils.showProgressDialog(this, R.string.feedback_wait_dialog_message)
        val decorView = window.decorView
        @Suppress("DEPRECATION")
        decorView.isDrawingCacheEnabled = true
        @Suppress("DEPRECATION")
        mAsync.run(FeedbackTask(this, decorView.drawingCache)) { obj ->
            progressDialog.dismiss()
            @Suppress("DEPRECATION")
            decorView.isDrawingCacheEnabled = false
            val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "plain/text"
                putExtra(Intent.EXTRA_EMAIL, arrayOf("faultexceptionapps@gmail.com"))
                putExtra(Intent.EXTRA_SUBJECT, "Lithium Feedback")
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, obj as? ArrayList<Uri>)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY).isNotEmpty()) {
                startActivity(intent)
            } else {
                Toast.makeText(this@BaseActivity, R.string.feedback_no_intent_handler, Toast.LENGTH_SHORT).show()
            }
            runnable?.run()
        }
    }

    fun showFeedbackDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.feedback_dialog_title)
            .setMessage(R.string.feedback_dialog_text)
            .setNegativeButton(R.string.feedback_dialog_cancel, null as DialogInterface.OnClickListener?)
            .setPositiveButton(R.string.feedback_dialog_ok) { _, _ ->
                startFeedback(null)
            }
            .show()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        val itemId = item.itemId
        if (itemId == android.R.id.home) {
            supportFinishAfterTransition()
            return true
        }
        if (itemId == R.id.feedback) {
            showFeedbackDialog()
            return true
        }
        if (itemId == R.id.settings) {
            startActivity(Intent(this, SettingsActivity::class.java))
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private class FeedbackTask(
        context: Context,
        private val mScreenshot: Bitmap?
    ) : AsyncHelper.Task<ArrayList<Uri>>() {

        private val mContext: Context = context.applicationContext

        override fun run(): ArrayList<Uri> {
            val file = File(mContext.filesDir, "feedback")
            if (!file.exists() && !file.mkdirs()) {
                Log.e(TAG, "Failed to make feedback dirs.")
            }
            val list = ArrayList<Uri>()
            getLogcatUri()?.let { list.add(it) }
            getInfoUri()?.let { list.add(it) }
            getScreenshotUri()?.let { list.add(it) }
            return list
        }

        private fun getLogcatUri(): Uri? {
            val file = File(mContext.filesDir, "feedback/lithium.log.txt")
            return try {
                val code = Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-v", "time", "-f", file.absolutePath)).waitFor()
                if (code == 0) {
                    FileProvider.getUriForFile(mContext, App.FILE_PROVIDER, file)
                } else {
                    Log.e(TAG, "Logcat retrieval failed, code: $code")
                    null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }

        private fun getScreenshotUri(): Uri? {
            val screenshot = mScreenshot ?: return null
            val dir = File(mContext.filesDir, "feedback")
            dir.mkdirs()
            val file = File(dir, "lithium.screenshot.png")
            return try {
                FileOutputStream(file).use { out ->
                    if (screenshot.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        FileProvider.getUriForFile(mContext, App.FILE_PROVIDER, file)
                    } else {
                        null
                    }
                }
            } catch (e: IOException) {
                Log.e(TAG, "Failed to save screenshot", e)
                null
            }
        }

        private fun getPackageInfoOrNull(packageName: String): PackageInfo? {
            return try {
                mContext.packageManager.getPackageInfo(packageName, 0)
            } catch (unused: PackageManager.NameNotFoundException) {
                null
            }
        }

        private fun isPackageEnabled(packageName: String): Boolean {
            return try {
                val appInfo = mContext.packageManager.getApplicationInfo(packageName, 0)
                appInfo.enabled
            } catch (unused: PackageManager.NameNotFoundException) {
                false
            }
        }

        private fun getInfoUri(): Uri? {
            val dir = File(mContext.filesDir, "feedback")
            dir.mkdirs()
            val file = File(dir, "lithium.info.txt")
            return try {
                FileOutputStream(file).use { fos ->
                    OutputStreamWriter(fos).use { writer ->
                        val webViewPackage: PackageInfo? = when {
                            Build.VERSION.SDK_INT >= 26 -> WebView.getCurrentWebViewPackage()
                            isPackageEnabled(GOOGLE_WEBVIEW_PACKAGE_NAME) -> getPackageInfoOrNull(GOOGLE_WEBVIEW_PACKAGE_NAME)
                            isPackageEnabled(AOSP_WEBVIEW_PACKAGE_NAME) -> getPackageInfoOrNull(AOSP_WEBVIEW_PACKAGE_NAME)
                            else -> null
                        }
                        val chromePackage: PackageInfo? = if (webViewPackage != null || Build.VERSION.SDK_INT < 24) {
                            null
                        } else {
                            getPackageInfoOrNull(CHROME_PACKAGE_NAME)
                        }
                        val selfPackage = getPackageInfoOrNull(mContext.packageName)
                        if (selfPackage != null) {
                            val sb = StringBuilder()
                            sb.append("Lithium version: ")
                            sb.append(selfPackage.versionName)
                            sb.append(if (ProManager.isUnlocked(mContext)) " (Pro)" else "")
                            sb.append(" (")
                            @Suppress("DEPRECATION")
                            sb.append(selfPackage.versionCode)
                            sb.append(")\n")
                            writer.write(sb.toString())
                        }
                        writer.write("Android version: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})\n")
                        if (Build.VERSION.SDK_INT >= 23) {
                            writer.write("Android security patch level: ${Build.VERSION.SECURITY_PATCH}\n")
                        }
                        if (webViewPackage != null) {
                            val label = webViewPackage.applicationInfo?.loadLabel(mContext.packageManager)?.toString() ?: "(No app label)"
                            @Suppress("DEPRECATION")
                            writer.write("WebView provider: $label ${webViewPackage.versionName} (${webViewPackage.packageName} ${webViewPackage.versionCode})\n")
                        }
                        if (chromePackage != null) {
                            @Suppress("DEPRECATION")
                            writer.write("Chrome version: ${chromePackage.versionName} (${chromePackage.versionCode})\n")
                        }
                        writer.write("Device name: ${Build.MODEL} (${Build.DEVICE})\n")
                        writer.flush()
                        FileProvider.getUriForFile(mContext, App.FILE_PROVIDER, file)
                    }
                }
            } catch (e: IOException) {
                Log.e(TAG, "Failed to write info file", e)
                null
            }
        }
    }

    companion object {
        private const val AOSP_WEBVIEW_PACKAGE_NAME = "com.android.webview"
        private const val CHROME_PACKAGE_NAME = "com.android.chrome"
        private const val GOOGLE_WEBVIEW_PACKAGE_NAME = "com.google.android.webview"
        private const val TAG = "BaseActivity"
    }
}
