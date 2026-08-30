package id.my.rgmtrv.lithium_alt.sync;

import android.content.Context;
import android.os.Build;
import android.util.AttributeSet;
import android.widget.ProgressBar;

public class SyncNowProgressBar extends ProgressBar {
    public SyncNowProgressBar(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
    }

    @Override // android.widget.ProgressBar, android.view.View
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (Build.VERSION.SDK_INT >= 24) {
            onVisibilityAggregated(false);
        }
    }
}
