package id.my.rgmtrv.lithium_alt.sync;

import android.os.Bundle;
import id.my.rgmtrv.lithium_alt.BaseActivity;
import id.my.rgmtrv.lithium_alt.R;

public class SyncActivity extends BaseActivity {
    @Override // id.my.rgmtrv.lithium_alt.BaseActivity, androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setContentView(R.layout.activity_sync);
        setDisplayUpButton(true);
    }

    @Override // id.my.rgmtrv.lithium_alt.BaseActivity
    protected void onProStateChanged() {
        super.onProStateChanged();
        ((SyncSettingsFragment) getSupportFragmentManager().findFragmentById(R.id.content)).onProStateChanged();
    }
}
