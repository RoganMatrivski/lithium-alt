package id.my.rgmtrv.lithium_alt.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView
import id.my.rgmtrv.lithium_alt.R

class RecentSearchesAdapter(private val mContext: Context) : BaseAdapter() {
    private var mQueries: List<String> = ArrayList()

    override fun getItem(position: Int): Any? = null

    override fun getItemId(position: Int): Long = 0L

    fun setQueries(list: List<String>?) {
        this.mQueries = list ?: emptyList()
        notifyDataSetChanged()
    }

    fun getQuery(position: Int): String = mQueries[position]

    override fun getCount(): Int = mQueries.size

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = convertView ?: LayoutInflater.from(mContext).inflate(R.layout.recent_search_item, parent, false)
        (view as TextView).text = mQueries[position]
        return view
    }
}
