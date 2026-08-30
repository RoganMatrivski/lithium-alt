package id.my.rgmtrv.lithium_alt;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.WebView;
import android.widget.Toast;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.view.ActionMode;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.view.ViewCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import id.my.rgmtrv.lithium_alt.model.ProManager;
import id.my.rgmtrv.lithium_alt.themes.AppThemeManager;
import id.my.rgmtrv.lithium_alt.util.AsyncHelper;
import id.my.rgmtrv.lithium_alt.util.Utils;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.util.ArrayList;

public class BaseActivity extends AppCompatActivity {
    private static final String AOSP_WEBVIEW_PACKAGE_NAME = "com.android.webview";
    private static final String CHROME_PACKAGE_NAME = "com.android.chrome";
    private static final String GOOGLE_WEBVIEW_PACKAGE_NAME = "com.google.android.webview";
    private static final String TAG = "BaseActivity";
    private DrawerLayout mDrawerLayout;
    private boolean mProState;
    private Toolbar mToolbar;
    private boolean mUseScreenSettings;
    private AsyncHelper mAsync = new AsyncHelper();
    private boolean mToolbarHasElevation = true;
    private boolean mToolbarVisible = true;
    private boolean mRequiresPermissions = true;

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        if (this.mRequiresPermissions && !checkCriticalPermissions()) {
            startActivity(new Intent(this, (Class<?>) PermissionRequiredActivity.class));
            finish();
        }
        this.mProState = ProManager.isUnlocked(this);
    }

    @Override // androidx.appcompat.app.AppCompatActivity, android.app.Activity
    public void setContentView(int i) {
        super.setContentView(i);
        Toolbar toolbar = (Toolbar) findViewById(R.id.toolbar);
        this.mToolbar = toolbar;
        setToolbar(toolbar);
        ViewGroup viewGroup = (ViewGroup) findViewById(android.R.id.content);
        if (viewGroup == null || viewGroup.getChildCount() <= 0) {
            return;
        }
        View childAt = viewGroup.getChildAt(0);
        if (childAt instanceof DrawerLayout) {
            this.mDrawerLayout = (DrawerLayout) childAt;
        }
    }

    protected void setToolbarHasElevation(boolean z) {
        this.mToolbarHasElevation = z;
    }

    protected void setToolbarVisible(boolean z) {
        this.mToolbarVisible = z;
        this.mToolbar.setVisibility(z ? 0 : 4);
    }

    protected void setUseScreenSettings(boolean z) {
        this.mUseScreenSettings = z;
    }

    protected void setRequiresPermissions(boolean z) {
        this.mRequiresPermissions = z;
    }

    public void setNoWindowBackground() {
        getWindow().setBackgroundDrawable(null);
    }

    public Toolbar getToolbar() {
        return this.mToolbar;
    }

    public void setToolbar(Toolbar toolbar) {
        this.mToolbar = toolbar;
        if (toolbar != null) {
            if (this.mToolbarHasElevation) {
                ViewCompat.setElevation(toolbar, Utils.dpToPx(this, 4));
            }
            setSupportActionBar(this.mToolbar);
        }
    }

    public void setDisplayUpButton(boolean z) {
        ActionBar supportActionBar = getSupportActionBar();
        if (supportActionBar != null) {
            supportActionBar.setDisplayHomeAsUpEnabled(z);
        }
    }

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.appcompat.app.AppCompatCallback
    public void onSupportActionModeStarted(ActionMode actionMode) {
        super.onSupportActionModeStarted(actionMode);
        Window window = getWindow();
        View viewFindViewById = window.findViewById(R.id.action_mode_bar);
        if (viewFindViewById != null) {
            ViewCompat.setElevation(viewFindViewById, ((this.mToolbar != null && this.mToolbarVisible) || !this.mToolbarHasElevation) ? 0 : Utils.dpToPx(this, 4));
        }
        if (Build.VERSION.SDK_INT >= 21) {
            int color = ContextCompat.getColor(this, R.color.action_mode_color_status_bg);
            if (ViewCompat.isLaidOut(window.getDecorView())) {
                ObjectAnimator.ofArgb(window, "statusBarColor", getStatusBarColor(), color).start();
            } else {
                window.setStatusBarColor(color);
            }
        }
    }

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.appcompat.app.AppCompatCallback
    public void onSupportActionModeFinished(ActionMode actionMode) {
        super.onSupportActionModeFinished(actionMode);
        if (Build.VERSION.SDK_INT >= 21) {
            resetStatusBarColor();
        }
    }

    private void resetStatusBarColor() {
        ObjectAnimator objectAnimatorOfArgb = ObjectAnimator.ofArgb(getWindow(), "statusBarColor", getStatusBarColor());
        objectAnimatorOfArgb.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animator) {
                if (BaseActivity.this.mDrawerLayout != null) {
                    BaseActivity.this.mDrawerLayout.postDelayed(() -> BaseActivity.this.getWindow().setStatusBarColor(0), 30L);
                }
            }
        });
        objectAnimatorOfArgb.start();
    }

    private int getStatusBarColor() {
        DrawerLayout drawerLayout = this.mDrawerLayout;
        if (drawerLayout != null) {
            Drawable statusBarBackgroundDrawable = drawerLayout.getStatusBarBackgroundDrawable();
            if (statusBarBackgroundDrawable instanceof ColorDrawable) {
                return ((ColorDrawable) statusBarBackgroundDrawable).getColor();
            }
        }
        return getWindow().getStatusBarColor();
    }

    @Override // androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onPause() {
        super.onPause();
        this.mProState = ProManager.isUnlocked(this);
    }

    @Override // androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        updateScreenSettings();
        ProManager.checkIfNecessary(this);
        if (this.mProState != ProManager.isUnlocked(this)) {
            onProStateChanged();
        }
    }

    protected void onProStateChanged() {
        Log.e(TAG, "onProStateChanged");
    }

    protected void updateScreenSettings() {
        if (this.mUseScreenSettings) {
            SharedPreferences defaultSharedPreferences = PreferenceManager.getDefaultSharedPreferences(this);
            findViewById(android.R.id.content).setKeepScreenOn(defaultSharedPreferences.getBoolean("keep_screen_on", true));
            String string = defaultSharedPreferences.getString("screen_rotation", AppThemeManager.VALUE_AUTO);
            int i = -1;
            if ("portrait".equals(string)) {
                i = 1;
            } else if ("landscape".equals(string)) {
                i = 0;
            }
            try {
                setRequestedOrientation(i);
            } catch (IllegalStateException e) {
                String message = e.getMessage();
                if (message != null && message.contains("fullscreen")) {
                    Log.e(TAG, "Failed to set orientation.", e);
                } else {
                    throw e;
                }
            }
            setScreenBrightness(defaultSharedPreferences.getFloat("brightness", 0.5f), defaultSharedPreferences.getBoolean("brightness_auto", true));
        }
    }

    protected void setScreenBrightness(float f, boolean z) {
        if (Build.VERSION.SDK_INT < 19) {
            f = Math.max(0.01f, f);
        }
        Window window = getWindow();
        WindowManager.LayoutParams attributes = window.getAttributes();
        if (z) {
            f = -1.0f;
        }
        attributes.screenBrightness = f;
        window.setAttributes(attributes);
    }

    public boolean checkCriticalPermissions() {
        if (Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageLegacy()) {
            return ContextCompat.checkSelfPermission(this, "android.permission.READ_EXTERNAL_STORAGE") == 0 && ContextCompat.checkSelfPermission(this, "android.permission.WRITE_EXTERNAL_STORAGE") == 0;
        }
        return Environment.isExternalStorageManager();
    }

    public void startFeedback(final Runnable runnable) {
        final ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage(getString(R.string.feedback_wait_dialog_message));
        progressDialog.show();
        final View decorView = getWindow().getDecorView();
        decorView.setDrawingCacheEnabled(true);
        this.mAsync.run(new FeedbackTask(this, decorView.getDrawingCache()), new AsyncHelper.OnDone() { 
            @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.OnDone
            public final void onTaskDone(Object obj) {
                lambda$startFeedback$0$BaseActivity(progressDialog, decorView, runnable, (ArrayList) obj);
            }
        });
    }

    public  void lambda$startFeedback$0$BaseActivity(ProgressDialog progressDialog, View view, Runnable runnable, ArrayList arrayList) {
        progressDialog.dismiss();
        view.setDrawingCacheEnabled(false);
        Intent intent = new Intent("android.intent.action.SEND_MULTIPLE");
        intent.setType("plain/text");
        intent.putExtra("android.intent.extra.EMAIL", new String[]{"faultexceptionapps@gmail.com"});
        intent.putExtra("android.intent.extra.SUBJECT", "Lithium Feedback");
        intent.putParcelableArrayListExtra("android.intent.extra.STREAM", arrayList);
        intent.addFlags(1);
        if (getPackageManager().queryIntentActivities(intent, 65536).size() > 0) {
            startActivity(intent);
        } else {
            Toast.makeText(this, R.string.feedback_no_intent_handler, 0).show();
        }
        if (runnable != null) {
            runnable.run();
        }
    }

    public void showFeedbackDialog() {
        new AlertDialog.Builder(this).setTitle(R.string.feedback_dialog_title).setMessage(R.string.feedback_dialog_text).setNegativeButton(R.string.feedback_dialog_cancel, (DialogInterface.OnClickListener) null).setPositiveButton(R.string.feedback_dialog_ok, new DialogInterface.OnClickListener() { 
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                lambda$showFeedbackDialog$1$BaseActivity(dialogInterface, i);
            }
        }).show();
    }

    public  void lambda$showFeedbackDialog$1$BaseActivity(DialogInterface dialogInterface, int i) {
        startFeedback(null);
    }

    @Override // android.app.Activity
    public boolean onOptionsItemSelected(MenuItem menuItem) {
        int itemId = menuItem.getItemId();
        if (itemId == 16908332) {
            supportFinishAfterTransition();
            return true;
        }
        if (itemId == R.id.feedback) {
            showFeedbackDialog();
            return true;
        }
        if (itemId == R.id.settings) {
            startActivity(new Intent(this, (Class<?>) SettingsActivity.class));
        }
        return super.onOptionsItemSelected(menuItem);
    }

    private static class FeedbackTask extends AsyncHelper.Task<ArrayList<Uri>> {
        private Context mContext;
        private Bitmap mScreenshot;

        public FeedbackTask(Context context, Bitmap bitmap) {
            this.mContext = context.getApplicationContext();
            this.mScreenshot = bitmap;
        }

        @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.Task
        public ArrayList<Uri> run() {
            File file = new File(this.mContext.getFilesDir(), "feedback");
            if (!file.exists() && !file.mkdirs()) {
                Log.e(BaseActivity.TAG, "Failed to make feedback dirs.");
            }
            ArrayList<Uri> arrayList = new ArrayList<>();
            Uri logcatUri = getLogcatUri();
            Uri infoUri = getInfoUri();
            Uri screenshotUri = getScreenshotUri();
            if (logcatUri != null) {
                arrayList.add(logcatUri);
            }
            if (infoUri != null) {
                arrayList.add(infoUri);
            }
            if (screenshotUri != null) {
                arrayList.add(screenshotUri);
            }
            return arrayList;
        }

        private Uri getLogcatUri() {
            File file = new File(this.mContext.getFilesDir(), "feedback/lithium.log.txt");
            try {
                int iWaitFor = Runtime.getRuntime().exec(new String[]{"logcat", "-d", "-v", "time", "-f", file.getAbsolutePath()}).waitFor();
                if (iWaitFor == 0) {
                    return FileProvider.getUriForFile(this.mContext, App.FILE_PROVIDER, file);
                }
                Log.e(BaseActivity.TAG, "Logcat retrieval failed, code: " + iWaitFor);
                return null;
            } catch (IOException e) {
                e.printStackTrace();
                return null;
            } catch (InterruptedException e2) {
                e2.printStackTrace();
                return null;
            }
        }

        
        private Uri getScreenshotUri() {
            if (this.mScreenshot == null) {
                return null;
            }
            File dir = new File(this.mContext.getFilesDir(), "feedback");
            dir.mkdirs();
            File file = new File(dir, "lithium.screenshot.png");
            try (FileOutputStream fileOutputStream = new FileOutputStream(file)) {
                if (this.mScreenshot.compress(Bitmap.CompressFormat.PNG, 100, fileOutputStream)) {
                    return FileProvider.getUriForFile(this.mContext, App.FILE_PROVIDER, file);
                }
            } catch (IOException e) {
                Log.e(BaseActivity.TAG, "Failed to save screenshot", e);
            }
            return null;
        }

        private PackageInfo getPackageInfoOrNull(String str) {
            try {
                return this.mContext.getPackageManager().getPackageInfo(str, 0);
            } catch (PackageManager.NameNotFoundException unused) {
                return null;
            }
        }

        private boolean isPackageEnabled(String str) {
            try {
                ApplicationInfo applicationInfo = this.mContext.getPackageManager().getApplicationInfo(str, 0);
                if (applicationInfo != null) {
                    return applicationInfo.enabled;
                }
            } catch (PackageManager.NameNotFoundException unused) {
            }
            return false;
        }

        private Uri getInfoUri() {
            File dir = new File(this.mContext.getFilesDir(), "feedback");
            dir.mkdirs();
            File file = new File(dir, "lithium.info.txt");
            try (FileOutputStream fileOutputStream = new FileOutputStream(file);
                 OutputStreamWriter outputStreamWriter = new OutputStreamWriter(fileOutputStream)) {
                PackageInfo packageInfoOrNull;
                PackageInfo packageInfoOrNull2 = getPackageInfoOrNull(this.mContext.getPackageName());
                if (Build.VERSION.SDK_INT >= 26) {
                    packageInfoOrNull = WebView.getCurrentWebViewPackage();
                } else if (isPackageEnabled(BaseActivity.GOOGLE_WEBVIEW_PACKAGE_NAME)) {
                    packageInfoOrNull = getPackageInfoOrNull(BaseActivity.GOOGLE_WEBVIEW_PACKAGE_NAME);
                } else {
                    packageInfoOrNull = isPackageEnabled(BaseActivity.AOSP_WEBVIEW_PACKAGE_NAME) ? getPackageInfoOrNull(BaseActivity.AOSP_WEBVIEW_PACKAGE_NAME) : null;
                }
                PackageInfo packageInfoOrNull3 = (packageInfoOrNull != null || Build.VERSION.SDK_INT < 24) ? null : getPackageInfoOrNull(BaseActivity.CHROME_PACKAGE_NAME);
                if (packageInfoOrNull2 != null) {
                    StringBuilder sb = new StringBuilder();
                    sb.append("Lithium version: ");
                    sb.append(packageInfoOrNull2.versionName);
                    sb.append(ProManager.isUnlocked(this.mContext) ? " (Pro)" : "");
                    sb.append(" (");
                    sb.append(packageInfoOrNull2.versionCode);
                    sb.append(")\n");
                    outputStreamWriter.write(sb.toString());
                }
                outputStreamWriter.write("Android version: " + Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + ")\n");
                if (Build.VERSION.SDK_INT >= 23) {
                    outputStreamWriter.write("Android security patch level: " + Build.VERSION.SECURITY_PATCH + "\n");
                }
                if (packageInfoOrNull != null) {
                    outputStreamWriter.write("WebView provider: " + (packageInfoOrNull.applicationInfo != null ? packageInfoOrNull.applicationInfo.loadLabel(this.mContext.getPackageManager()).toString() : "(No app label)") + " " + packageInfoOrNull.versionName + " (" + packageInfoOrNull.packageName + " " + packageInfoOrNull.versionCode + ")\n");
                }
                if (packageInfoOrNull3 != null) {
                    outputStreamWriter.write("Chrome version: " + packageInfoOrNull3.versionName + " (" + packageInfoOrNull3.versionCode + ")\n");
                }
                outputStreamWriter.write("Device name: " + Build.MODEL + " (" + Build.DEVICE + ")\n");
                outputStreamWriter.flush();
                return FileProvider.getUriForFile(this.mContext, App.FILE_PROVIDER, file);
            } catch (IOException e) {
                Log.e(BaseActivity.TAG, "Failed to write info file", e);
                return null;
            }
        }
    }
}
