package id.my.rgmtrv.lithium_alt.util.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter

open class SingleViewAdapter(
    private val mContext: Context,
    private val mResId: Int
) : BaseAdapter() {

    open fun bindView(view: View) {}

    override fun getCount(): Int = 1

    override fun getItem(position: Int): Any? = null

    override fun getItemId(position: Int): Long = 0L

    override fun isEnabled(position: Int): Boolean = false

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = convertView ?: LayoutInflater.from(mContext).inflate(mResId, parent, false)
        bindView(view)
        return view
    }
}
