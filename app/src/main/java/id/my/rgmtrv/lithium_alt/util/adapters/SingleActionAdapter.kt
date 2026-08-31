package id.my.rgmtrv.lithium_alt.util.adapters

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import id.my.rgmtrv.lithium_alt.util.DrawerAdapterHelper

class SingleActionAdapter(
    private val mContext: Context,
    private val mIconId: Int,
    private val mTitleId: Int
) : BaseAdapter() {

    override fun getCount(): Int = 1

    override fun getItem(position: Int): Any? = null

    override fun getItemId(position: Int): Long = 0L

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = convertView ?: DrawerAdapterHelper.inflateView(mContext, parent)
        DrawerAdapterHelper.bindView(mContext, view, mIconId, mContext.getString(mTitleId), false)
        return view
    }
}
