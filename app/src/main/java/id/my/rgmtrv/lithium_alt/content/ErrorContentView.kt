package id.my.rgmtrv.lithium_alt.content

import android.content.Context
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import id.my.rgmtrv.lithium_alt.R
import id.my.rgmtrv.lithium_alt.book.EPubBook

class ErrorContentView(
    context: Context,
    ePubBook: EPubBook,
    contentClient: ContentClient,
    private val mLayoutResId: Int
) : ContentView(context, ePubBook, contentClient) {

    private var mLastTouchX = 0
    private var mLastTouchY = 0
    private var mUrlView: TextView? = null

    override fun init() {
        val inflater = mContext.getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
        val view = inflater.inflate(mLayoutResId, this as ViewGroup, false)
        view.isSoundEffectsEnabled = false
        view.setOnTouchListener { _, motionEvent ->
            if (motionEvent.action == MotionEvent.ACTION_DOWN) {
                mLastTouchX = motionEvent.x.toInt()
                mLastTouchY = motionEvent.y.toInt()
            }
            false
        }
        view.setOnClickListener {
            mContentClient.onPagePress(mLastTouchX, mLastTouchY)
        }
        mUrlView = view.findViewById(R.id.url)
        addView(view)
    }

    override fun loadUrl(url: String) {
        mUrlView?.text = url
        mContentClient.onLoadDone()
    }
}
