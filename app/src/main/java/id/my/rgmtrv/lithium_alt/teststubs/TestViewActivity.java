package id.my.rgmtrv.lithium_alt.teststubs;

import android.app.Activity;
import android.os.Bundle;

public class TestViewActivity extends Activity {
    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().addFlags(2621568);
    }
}
