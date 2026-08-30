package id.my.rgmtrv.lithium_alt.util;

import android.text.Html;
import android.text.Spanned;

public class HtmlCompat {
    public static Spanned fromHtml(String str) {
        return Html.fromHtml(str);
    }
}
