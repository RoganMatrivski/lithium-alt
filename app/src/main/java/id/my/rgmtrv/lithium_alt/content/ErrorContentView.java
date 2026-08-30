package id.my.rgmtrv.lithium_alt.content;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import id.my.rgmtrv.lithium_alt.R;
import id.my.rgmtrv.lithium_alt.book.EPubBook;

public class ErrorContentView extends ContentView {
    private int mLastTouchX;
    private int mLastTouchY;
    private int mLayoutResId;
    private TextView mUrlView;

    public ErrorContentView(Context context, EPubBook ePubBook, ContentView.ContentClient contentClient, int i) {
        super(context, ePubBook, contentClient);
        this.mLayoutResId = i;
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void init() {
        View viewInflate = ((LayoutInflater) this.mContext.getSystemService("layout_inflater")).inflate(this.mLayoutResId, (ViewGroup) this, false);
        viewInflate.setSoundEffectsEnabled(false);
        viewInflate.setOnTouchListener(new View.OnTouchListener() { 
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return lambda$init$0$ErrorContentView(view, motionEvent);
            }
        });
        viewInflate.setOnClickListener(new View.OnClickListener() { 
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                lambda$init$1$ErrorContentView(view);
            }
        });
        this.mUrlView = (TextView) viewInflate.findViewById(R.id.url);
        addView(viewInflate);
    }

    public  boolean lambda$init$0$ErrorContentView(View view, MotionEvent motionEvent) {
        if (motionEvent.getAction() != 0) {
            return false;
        }
        this.mLastTouchX = (int) motionEvent.getX();
        this.mLastTouchY = (int) motionEvent.getY();
        return false;
    }

    public  void lambda$init$1$ErrorContentView(View view) {
        this.mContentClient.onPagePress(this.mLastTouchX, this.mLastTouchY);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void loadUrl(String str) {
        this.mUrlView.setText(str);
        this.mContentClient.onLoadDone();
    }
}
