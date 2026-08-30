package id.my.rgmtrv.lithium_alt.util;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.BitmapFactory;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.View;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import org.apache.commons.codec.binary.Hex;
import org.apache.commons.codec.digest.DigestUtils;

public class Utils {
    public static String md5Hex(InputStream inputStream) throws IOException {
        return new String(Hex.encodeHex(DigestUtils.md5(inputStream)));
    }

    public static int dpToPx(Context context, int i) {
        return (int) ((i * context.getResources().getDisplayMetrics().density) + 0.5f);
    }

    public static String getExtensionFromUrl(String str) {
        String strStripHashFromUrl = stripHashFromUrl(str);
        int iLastIndexOf = strStripHashFromUrl.lastIndexOf(".");
        if (iLastIndexOf == -1) {
            return null;
        }
        return strStripHashFromUrl.substring(iLastIndexOf + 1);
    }

    public static String stripHashFromUrl(String str) {
        int iIndexOf = str.indexOf("#");
        return iIndexOf > -1 ? str.substring(0, iIndexOf) : str;
    }

    public static String getPathFromUrl(String str) {
        int iLastIndexOf = str.lastIndexOf("/");
        return iLastIndexOf == -1 ? "" : str.substring(0, iLastIndexOf + 1);
    }

    public static boolean equalsAnyIgnoreCase(String str, String... strArr) {
        for (String str2 : strArr) {
            if (str2.equalsIgnoreCase(str)) {
                return true;
            }
        }
        return false;
    }

    public static String normalizePath(String str) {
        String[] strArrSplit = str.split("/");
        ArrayList arrayList = new ArrayList();
        for (String str2 : strArrSplit) {
            if ("..".equals(str2)) {
                if (arrayList.size() > 0) {
                    arrayList.remove(arrayList.size() - 1);
                }
            } else if (!".".equals(str2)) {
                arrayList.add(str2);
            }
        }
        return TextUtils.join("/", arrayList);
    }

    public static void animateBackgroundToColor(final View view, int i) {
        Drawable background = view.getBackground();
        ValueAnimator valueAnimatorOfObject = ValueAnimator.ofObject(new ArgbEvaluator(), Integer.valueOf((background == null || !(background instanceof ColorDrawable)) ? 0 : ((ColorDrawable) background).getColor()), Integer.valueOf(i));
        valueAnimatorOfObject.setDuration(200L);
        valueAnimatorOfObject.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { 
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public final void onAnimationUpdate(ValueAnimator valueAnimator) {
                view.setBackgroundColor(((Integer) valueAnimator.getAnimatedValue()).intValue());
            }
        });
        valueAnimatorOfObject.start();
    }

    public static int calculateInSampleSize(BitmapFactory.Options options, int i, int i2) {
        int i3 = options.outHeight;
        int i4 = options.outWidth;
        int i5 = 1;
        if (i3 > i2 || i4 > i) {
            int i6 = i3 / 2;
            int i7 = i4 / 2;
            while (i6 / i5 >= i2 && i7 / i5 >= i) {
                i5 *= 2;
            }
        }
        return i5;
    }

    public static boolean copyFile(File file, File file2) {
        try (FileInputStream in = new FileInputStream(file);
             FileOutputStream out = new FileOutputStream(file2)) {
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }
}
