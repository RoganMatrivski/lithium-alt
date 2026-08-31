package id.my.rgmtrv.lithium_alt.content

import android.content.Context
import android.graphics.BitmapFactory
import android.widget.FrameLayout
import android.widget.ImageView
import id.my.rgmtrv.lithium_alt.book.EPubBook
import id.my.rgmtrv.lithium_alt.util.AppExecutors
import id.my.rgmtrv.lithium_alt.util.Utils

class BitmapContentView(
    context: Context,
    ePubBook: EPubBook,
    contentClient: ContentClient
) : ContentView(context, ePubBook, contentClient) {

    private var mImageView: ImageView? = null

    override fun init() {
        val imageView = ImageView(mContext)
        mImageView = imageView
        imageView.scaleType = ImageView.ScaleType.FIT_CENTER
        val marginPx = Utils.dpToPx(mContext, 10)
        val layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT).apply {
            rightMargin = marginPx
            leftMargin = marginPx
            bottomMargin = marginPx
            topMargin = marginPx
        }
        addView(mImageView, layoutParams)
    }

    override fun loadUrl(url: String) {
        AppExecutors.getInstance().diskIO().execute {
            val stream = mBook.getInputStreamForFile(url)
            val bitmap = if (stream != null) BitmapFactory.decodeStream(stream) else null
            AppExecutors.getInstance().mainThread().execute {
                mImageView?.setImageBitmap(bitmap)
                mContentClient.onLoadDone()
            }
        }
    }
}
