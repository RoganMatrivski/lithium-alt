package id.my.rgmtrv.lithium_alt.util;

import android.content.Context;

public class ThemeUtils {
    public static boolean isInDarkMode(Context context) {
        return (context.getResources().getConfiguration().uiMode & 48) == 32;
    }
}
