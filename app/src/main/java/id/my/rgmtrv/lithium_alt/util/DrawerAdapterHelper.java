package id.my.rgmtrv.lithium_alt.util;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import id.my.rgmtrv.lithium_alt.R;

public class DrawerAdapterHelper {
    public static View inflateView(Context context, ViewGroup viewGroup) {
        View viewInflate = ((LayoutInflater) context.getSystemService("layout_inflater")).inflate(R.layout.drawer_item, viewGroup, false);
        viewInflate.setTag(new ViewHolder(viewInflate));
        return viewInflate;
    }

    public static void bindView(Context context, View view, int i, String str, boolean z) {
        ViewHolder viewHolder = (ViewHolder) view.getTag();
        viewHolder.iconView.setImageResource(i);
        viewHolder.titleView.setText(str);
        viewHolder.itemView.setActivated(z);
    }

    public static class ViewHolder {
        public ImageView iconView;
        public View itemView;
        public TextView titleView;

        public ViewHolder(View view) {
            this.itemView = view;
            this.iconView = (ImageView) view.findViewById(R.id.icon);
            this.titleView = (TextView) view.findViewById(R.id.title);
        }
    }
}
