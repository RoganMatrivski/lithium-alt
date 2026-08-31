package id.my.rgmtrv.lithium_alt.util

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import id.my.rgmtrv.lithium_alt.R

object DrawerAdapterHelper {
    @JvmStatic
    fun inflateView(context: Context, viewGroup: ViewGroup?): View {
        val inflater = context.getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
        val view = inflater.inflate(R.layout.drawer_item, viewGroup, false)
        view.tag = ViewHolder(view)
        return view
    }

    @JvmStatic
    fun bindView(context: Context?, view: View, iconRes: Int, title: String?, isActivated: Boolean) {
        val viewHolder = view.tag as ViewHolder
        viewHolder.iconView.setImageResource(iconRes)
        viewHolder.titleView.text = title
        viewHolder.itemView.isActivated = isActivated
    }

    class ViewHolder(val itemView: View) {
        val iconView: ImageView = itemView.findViewById(R.id.icon)
        val titleView: TextView = itemView.findViewById(R.id.title)
    }
}
