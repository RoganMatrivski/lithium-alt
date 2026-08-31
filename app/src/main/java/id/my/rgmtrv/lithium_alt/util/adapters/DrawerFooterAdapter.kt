package id.my.rgmtrv.lithium_alt.util.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.TextView
import id.my.rgmtrv.lithium_alt.R

class DrawerFooterAdapter(private val mContext: Context) : BaseAdapter() {
    private val iconResIds = intArrayOf(R.drawable.ic_drawer_settings, R.drawable.ic_drawer_feedback)
    private val titleResIds = intArrayOf(R.string.action_settings, R.string.action_feedback)

    override fun getItem(position: Int): Any? = null

    override fun getItemId(position: Int): Long = 0L

    override fun getCount(): Int = titleResIds.size

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = convertView ?: LayoutInflater.from(mContext).inflate(R.layout.drawer_item, parent, false).apply {
            tag = ViewHolder(this)
        }
        val viewHolder = view.tag as ViewHolder
        viewHolder.iconView.setImageResource(iconResIds[position])
        viewHolder.titleView.setText(titleResIds[position])
        return view
    }

    private class ViewHolder(view: View) {
        val iconView: ImageView = view.findViewById(R.id.icon)
        val titleView: TextView = view.findViewById(R.id.title)
    }
}
