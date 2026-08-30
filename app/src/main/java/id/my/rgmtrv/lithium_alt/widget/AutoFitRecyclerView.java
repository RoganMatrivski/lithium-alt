package id.my.rgmtrv.lithium_alt.widget;

import android.content.Context;
import android.util.AttributeSet;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class AutoFitRecyclerView extends RecyclerView {
    private int mPaddingLeft;
    private int mPaddingRight;
    private int mSpanWidth;

    public AutoFitRecyclerView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        this.mPaddingLeft = getPaddingLeft();
        this.mPaddingRight = getPaddingRight();
    }

    public void setSpanWidth(int i) {
        this.mSpanWidth = i;
    }

    @Override // androidx.recyclerview.widget.RecyclerView, android.view.View
    protected void onMeasure(int i, int i2) {
        super.onMeasure(i, i2);
        if (!(getLayoutManager() instanceof GridLayoutManager)) {
            setPadding(this.mPaddingLeft, getPaddingTop(), this.mPaddingRight, getPaddingBottom());
            return;
        }
        int measuredWidth = (getMeasuredWidth() - this.mPaddingLeft) - this.mPaddingRight;
        int i3 = measuredWidth / this.mSpanWidth;
        if (i3 > 0) {
            ((GridLayoutManager) getLayoutManager()).setSpanCount(i3);
        }
        int i4 = measuredWidth - (i3 * this.mSpanWidth);
        if (i4 > 0) {
            int i5 = i4 / 2;
            setPadding(this.mPaddingLeft + i5, getPaddingTop(), this.mPaddingRight + i5, getPaddingBottom());
        } else {
            setPadding(this.mPaddingLeft, getPaddingTop(), this.mPaddingRight, getPaddingRight());
        }
    }
}
