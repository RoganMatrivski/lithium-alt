package id.my.rgmtrv.lithium_alt

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import androidx.core.content.ContextCompat
import id.my.rgmtrv.lithium_alt.util.ThemeUtils

class PermissionRequiredActivity : BaseActivity(), View.OnClickListener {

    private var mContinueButton: Button? = null
    private var mDeniedPermanently: Boolean = false
    private var mExitButton: Button? = null
    private var mReasonView: View? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        setRequiresPermissions(false)
        super.onCreate(savedInstanceState)
        window.statusBarColor = ContextCompat.getColor(this, R.color.surface_status_bar_color)
        if (!ThemeUtils.isInDarkMode(this)) {
            val decorView = window.decorView
            @Suppress("DEPRECATION")
            decorView.systemUiVisibility = decorView.systemUiVisibility or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        }
        setContentView(R.layout.permission_required)
        val reason = findViewById<View>(R.id.reason)
        mReasonView = reason
        reason.visibility = View.GONE
        mExitButton = findViewById<Button>(R.id.exit)?.also { it.setOnClickListener(this) }
        mContinueButton = findViewById<Button>(R.id.next)?.also { it.setOnClickListener(this) }

        if (shouldShowRequestPermissionRationale("android.permission.READ_EXTERNAL_STORAGE")) {
            mReasonView?.visibility = View.VISIBLE
            return
        }
        if (savedInstanceState == null) {
            if (Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageLegacy()) {
                askForPermission()
                return
            } else {
                mReasonView?.visibility = View.VISIBLE
                return
            }
        }
        if (savedInstanceState.getBoolean("reason_shown")) {
            mReasonView?.visibility = View.VISIBLE
        }
    }

    private fun askForPermission() {
        if (Build.VERSION.SDK_INT >= 30 && !Environment.isExternalStorageLegacy()) {
            startActivity(
                Intent("android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION")
                    .setData(Uri.parse("package:$packageName"))
            )
            return
        }
        requestPermissions(
            arrayOf("android.permission.READ_EXTERNAL_STORAGE", "android.permission.WRITE_EXTERNAL_STORAGE"),
            PERMISSION_REQUEST_CODE
        )
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != PERMISSION_REQUEST_CODE) {
            return
        }
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED && grantResults[1] == PackageManager.PERMISSION_GRANTED) {
            continueToApp()
            return
        }
        if (mReasonView?.visibility == View.GONE) {
            showReasonView()
        }
        if (shouldShowRequestPermissionRationale("android.permission.READ_EXTERNAL_STORAGE")) {
            return
        }
        if (packageManager.resolveActivity(getAppSettingsIntent(), PackageManager.MATCH_DEFAULT_ONLY) != null) {
            mDeniedPermanently = true
            mContinueButton?.setText(R.string.permissions_app_settings)
        }
    }

    private fun continueToApp() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun showReasonView() {
        mReasonView?.apply {
            visibility = View.VISIBLE
            alpha = 0.0f
            animate().alpha(1.0f).setDuration(500L).setInterpolator(DecelerateInterpolator()).start()
        }
    }

    override fun onClick(v: View) {
        if (v == mExitButton) {
            finish()
        } else if (v == mContinueButton) {
            if (mDeniedPermanently) {
                startActivity(getAppSettingsIntent())
            } else {
                askForPermission()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("reason_shown", mReasonView?.visibility == View.VISIBLE)
    }

    override fun onResume() {
        super.onResume()
        if (checkCriticalPermissions()) {
            continueToApp()
        }
    }

    private fun getAppSettingsIntent(): Intent {
        return Intent("android.settings.APPLICATION_DETAILS_SETTINGS").apply {
            data = Uri.parse("package:${applicationInfo.packageName}")
        }
    }

    companion object {
        private const val PERMISSION_REQUEST_CODE = 1
    }
}
