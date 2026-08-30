package id.my.rgmtrv.lithium_alt.content;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.FrameLayout;
import android.widget.ImageView;
import id.my.rgmtrv.lithium_alt.book.EPubBook;
import id.my.rgmtrv.lithium_alt.util.AppExecutors;
import id.my.rgmtrv.lithium_alt.util.Utils;
import java.io.InputStream;

public class BitmapContentView extends ContentView {
    private ImageView mImageView;

    public BitmapContentView(Context context, EPubBook ePubBook, ContentView.ContentClient contentClient) {
        super(context, ePubBook, contentClient);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void init() {
        ImageView imageView = new ImageView(this.mContext);
        this.mImageView = imageView;
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-1, -1);
        int iDpToPx = Utils.dpToPx(this.mContext, 10);
        layoutParams.rightMargin = iDpToPx;
        layoutParams.leftMargin = iDpToPx;
        layoutParams.bottomMargin = iDpToPx;
        layoutParams.topMargin = iDpToPx;
        addView(this.mImageView, layoutParams);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void loadUrl(String str) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            InputStream stream = BitmapContentView.this.mBook.getInputStreamForFile(str);
            final Bitmap bitmap = stream != null ? BitmapFactory.decodeStream(stream) : null;
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (BitmapContentView.this.mImageView != null) {
                    BitmapContentView.this.mImageView.setImageBitmap(bitmap);
                }
                if (BitmapContentView.this.mContentClient != null) {
                    BitmapContentView.this.mContentClient.onLoadDone();
                }
            });
        });
    }
}
