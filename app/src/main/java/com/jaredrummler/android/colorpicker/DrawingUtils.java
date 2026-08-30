package com.jaredrummler.android.colorpicker;

import id.my.rgmtrv.lithium_alt.R;

import android.content.Context;
import android.util.TypedValue;


final class DrawingUtils {
    DrawingUtils() {
    }

    static int dpToPx(Context context, float f) {
        float fApplyDimension = TypedValue.applyDimension(1, f, context.getResources().getDisplayMetrics());
        double d = fApplyDimension;
        Double.isNaN(d);
        int i = (int) (d + 0.5d);
        if (i != 0 || fApplyDimension <= 0.0f) {
            return i;
        }
        return 1;
    }
}
