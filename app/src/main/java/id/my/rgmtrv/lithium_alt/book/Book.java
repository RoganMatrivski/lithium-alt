package id.my.rgmtrv.lithium_alt.book;

import android.content.Context;
import android.graphics.Bitmap;
import id.my.rgmtrv.lithium_alt.exceptions.BookLoadException;
import id.my.rgmtrv.lithium_alt.exceptions.UnsupportedBookException;
import id.my.rgmtrv.lithium_alt.util.Utils;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public abstract class Book {
    public static final int DIRECTION_LTR = 0;
    public static final int DIRECTION_RTL = 1;
    public static final int THUMBNAIL_SIZE = 320;

    public abstract void close();

    public abstract TocEntry findTocEntry(String str);

    public abstract Bitmap getCoverBitmap(Context context);

    public abstract String getCreator();

    public abstract String getLanguage();

    public abstract int getPageDirection();

    public abstract Set<Integer> getPaperPages();

    public abstract SearchProvider getSearchProvider();

    public abstract String getTitle();

    public abstract List<TocEntry> getTocEntries();

    protected abstract void load(String str) throws BookLoadException;

    public static Book create(String str) throws BookLoadException {
        if (str.startsWith("content://") || str.toLowerCase().endsWith(".epub")) {
            EPubBook ePubBook = new EPubBook();
            ePubBook.load(str);
            return ePubBook;
        }
        int lastDot = str.lastIndexOf(".");
        String ext = lastDot >= 0 ? str.substring(lastDot + 1).toLowerCase() : "";
        throw new UnsupportedBookException(ext + " is unsupported.");
    }

    protected Bitmap scaleToThumbnail(Context context, Bitmap bitmap) {
        int i;
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int iDpToPx = Utils.dpToPx(context, THUMBNAIL_SIZE);
        if (width > height) {
            i = (int) ((height / width) * iDpToPx);
        } else {
            int i2 = (int) ((width / height) * iDpToPx);
            i = iDpToPx;
            iDpToPx = i2;
        }
        if (iDpToPx == 0 || i == 0) {
            return bitmap;
        }
        Bitmap bitmapCreateScaledBitmap = Bitmap.createScaledBitmap(bitmap, iDpToPx, i, true);
        if (bitmapCreateScaledBitmap != bitmap) {
            bitmap.recycle();
        }
        return bitmapCreateScaledBitmap;
    }

    public int getMaxPaperPage() {
        Iterator<Integer> it = getPaperPages().iterator();
        int i = 0;
        while (it.hasNext()) {
            int iIntValue = it.next().intValue();
            if (iIntValue > i) {
                i = iIntValue;
            }
        }
        return i;
    }
}
