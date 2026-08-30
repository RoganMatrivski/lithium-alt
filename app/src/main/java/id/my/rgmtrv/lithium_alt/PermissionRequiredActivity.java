package id.my.rgmtrv.lithium_alt;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import id.my.rgmtrv.lithium_alt.util.ThemeUtils;

public class PermissionRequiredActivity extends BaseActivity implements View.OnClickListener {
    private static final int PERMISSION_REQUEST_CODE = 1;
    private Button mContinueButton;
    private boolean mDeniedPermanently;
    private Button mExitButton;
    private View mReasonView;

    @Override // id.my.rgmtrv.lithium_alt.BaseActivity, androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onCreate(Bundle bundle) {
        setRequiresPermissions(false);
        super.onCreate(bundle);
        getWindow().setStatusBarColor(getColor(R.color.surface_status_bar_color));
        if (!ThemeUtils.isInDarkMode(this)) {
            View decorView = getWindow().getDecorView();
            decorView.setSystemUiVisibility(decorView.getSystemUiVisibility() | 8192);
        }
        setContentView(R.layout.permission_required);
        View viewFindViewById = findViewById(R.id.reason);
        this.mReasonView = viewFindViewById;
        viewFindViewById.setVisibility(8);
        Button button = (Button) findViewById(R.id.exit);
        this.mExitButton = button;
        button.setOnClickListener(this);
        Button button2 = (Button) findViewById(R.id.next);
        this.mContinueButton = button2;
        button2.setOnClickListener(this);
        if (shouldShowRequestPermissionRationale("android.permission.READ_EXTERNAL_STORAGE")) {
            this.mReasonView.setVisibility(0);
            return;
        }
        if (bundle == null) {
            if (Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageLegacy()) {
                askForPermission();
                return;
            } else {
                this.mReasonView.setVisibility(0);
                return;
            }
        }
        if (bundle.getBoolean("reason_shown")) {
            this.mReasonView.setVisibility(0);
        }
    }

    private void askForPermission() {
        if (Build.VERSION.SDK_INT >= 30 && !Environment.isExternalStorageLegacy()) {
            startActivity(new Intent("android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION").setData(Uri.parse("package:" + getPackageName())));
            return;
        }
        requestPermissions(new String[]{"android.permission.READ_EXTERNAL_STORAGE", "android.permission.WRITE_EXTERNAL_STORAGE"}, 1);
    }

    @Override // androidx.fragment.app.FragmentActivity, android.app.Activity, androidx.core.app.ActivityCompat.OnRequestPermissionsResultCallback
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        if (i != 1) {
            return;
        }
        if (iArr.length > 0 && iArr[0] == 0 && iArr[1] == 0) {
            continueToApp();
            return;
        }
        if (this.mReasonView.getVisibility() == 8) {
            showReasonView();
        }
        if (shouldShowRequestPermissionRationale("android.permission.READ_EXTERNAL_STORAGE")) {
            return;
        }
        if (getPackageManager().resolveActivity(getAppSettingsIntent(), 65536) != null) {
            this.mDeniedPermanently = true;
            this.mContinueButton.setText(R.string.permissions_app_settings);
        }
    }

    private void continueToApp() {
        startActivity(new Intent(this, (Class<?>) MainActivity.class));
        finish();
    }

    private void showReasonView() {
        this.mReasonView.setVisibility(0);
        this.mReasonView.setAlpha(0.0f);
        this.mReasonView.animate().alpha(1.0f).setDuration(500L).setInterpolator(new DecelerateInterpolator()).start();
    }

    @Override // android.view.View.OnClickListener
    public void onClick(View view) {
        if (view == this.mExitButton) {
            finish();
        } else if (view == this.mContinueButton) {
            if (this.mDeniedPermanently) {
                startActivity(getAppSettingsIntent());
            } else {
                askForPermission();
            }
        }
    }

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onSaveInstanceState(Bundle bundle) {
        super.onSaveInstanceState(bundle);
        bundle.putBoolean("reason_shown", this.mReasonView.getVisibility() == 0);
    }

    @Override // id.my.rgmtrv.lithium_alt.BaseActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        if (checkCriticalPermissions()) {
            continueToApp();
        }
    }

    private Intent getAppSettingsIntent() {
        Intent intent = new Intent();
        intent.setAction("android.settings.APPLICATION_DETAILS_SETTINGS");
        intent.setData(Uri.parse("package:" + getApplicationInfo().packageName));
        return intent;
    }
}
