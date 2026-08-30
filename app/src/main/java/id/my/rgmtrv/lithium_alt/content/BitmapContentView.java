package id.my.rgmtrv.lithium_alt.content;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.AsyncTask;
import android.widget.FrameLayout;
import android.widget.ImageView;
import id.my.rgmtrv.lithium_alt.book.EPubBook;
import id.my.rgmtrv.lithium_alt.util.Utils;

public class BitmapContentView extends ContentView {
    private ImageView mImageView;
    private AsyncTask<String, Void, Bitmap> mLoadBitmapAsyncTask;

    public BitmapContentView(Context context, EPubBook ePubBook, ContentView.ContentClient contentClient) {
        super(context, ePubBook, contentClient);
        this.mLoadBitmapAsyncTask = new AsyncTask<String, Void, Bitmap>() { 
            
            @Override // android.os.AsyncTask
            public Bitmap doInBackground(String... strArr) {
                return BitmapFactory.decodeStream(BitmapContentView.this.mBook.getInputStreamForFile(strArr[0]));
            }

            
            @Override // android.os.AsyncTask
            public void onPostExecute(Bitmap bitmap) {
                BitmapContentView.this.mImageView.setImageBitmap(bitmap);
                BitmapContentView.this.mContentClient.onLoadDone();
            }
        };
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
        this.mLoadBitmapAsyncTask.execute(str);
    }
}
