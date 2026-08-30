package id.my.rgmtrv.lithium_alt.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.View;
import android.widget.FrameLayout;
import id.my.rgmtrv.lithium_alt.R;

public class ConstrainedContainerView extends FrameLayout {
    private int mMaxHeight;

    public ConstrainedContainerView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        TypedArray typedArrayObtainStyledAttributes = context.obtainStyledAttributes(attributeSet, R.styleable.ConstrainedContainerView, 0, 0);
        this.mMaxHeight = typedArrayObtainStyledAttributes.getDimensionPixelSize(0, 0);
        typedArrayObtainStyledAttributes.recycle();
    }

    public void setMaxHeight(int i) {
        this.mMaxHeight = i;
    }

    @Override // android.widget.FrameLayout, android.view.View
    protected void onMeasure(int i, int i2) {
        int iMin;
        int mode = View.MeasureSpec.getMode(i2);
        int size = View.MeasureSpec.getSize(i2);
        if (mode != 0) {
            iMin = Math.min(size, this.mMaxHeight);
        } else {
            iMin = this.mMaxHeight;
        }
        if (this.mMaxHeight > 0) {
            i2 = View.MeasureSpec.makeMeasureSpec(iMin, Integer.MIN_VALUE);
        }
        super.onMeasure(i, i2);
    }
}
