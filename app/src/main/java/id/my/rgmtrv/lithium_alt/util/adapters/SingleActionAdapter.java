package id.my.rgmtrv.lithium_alt.util.adapters;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import id.my.rgmtrv.lithium_alt.util.DrawerAdapterHelper;

public class SingleActionAdapter extends BaseAdapter {
    private Context mContext;
    private int mIconId;
    private int mTitleId;

    @Override // android.widget.Adapter
    public int getCount() {
        return 1;
    }

    @Override // android.widget.Adapter
    public Object getItem(int i) {
        return null;
    }

    @Override // android.widget.Adapter
    public long getItemId(int i) {
        return 0L;
    }

    public SingleActionAdapter(Context context, int i, int i2) {
        this.mContext = context;
        this.mIconId = i;
        this.mTitleId = i2;
    }

    @Override // android.widget.Adapter
    public View getView(int i, View view, ViewGroup viewGroup) {
        if (view == null) {
            view = DrawerAdapterHelper.inflateView(this.mContext, viewGroup);
        }
        Context context = this.mContext;
        DrawerAdapterHelper.bindView(context, view, this.mIconId, context.getString(this.mTitleId), false);
        return view;
    }
}
