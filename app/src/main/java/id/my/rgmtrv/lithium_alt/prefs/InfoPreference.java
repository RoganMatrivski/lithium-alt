package id.my.rgmtrv.lithium_alt.prefs;

import android.content.Context;
import android.util.AttributeSet;
import androidx.preference.Preference;
import id.my.rgmtrv.lithium_alt.R;

public class InfoPreference extends Preference {
    public InfoPreference(Context context, AttributeSet attributeSet, int i, int i2) {
        super(context, attributeSet, i, i2);
        init();
    }

    public InfoPreference(Context context, AttributeSet attributeSet, int i) {
        super(context, attributeSet, i);
        init();
    }

    public InfoPreference(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        init();
    }

    public InfoPreference(Context context) {
        super(context);
        init();
    }

    private void init() {
        setLayoutResource(R.layout.preference_info);
        setSelectable(false);
    }
}
