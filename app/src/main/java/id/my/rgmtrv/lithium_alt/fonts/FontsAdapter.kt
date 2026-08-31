package id.my.rgmtrv.lithium_alt.fonts

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView
import id.my.rgmtrv.lithium_alt.R

class FontsAdapter(private val mContext: Context) : BaseAdapter() {
    private var mFonts: List<Font> = ArrayList()

    override fun getItemId(position: Int): Long = 0L

    fun setFonts(list: List<Font>) {
        this.mFonts = list
        notifyDataSetChanged()
    }

    override fun getCount(): Int = mFonts.size + 1

    override fun getItem(position: Int): Font? {
        return if (position > 0) {
            mFonts[position - 1]
        } else {
            null
        }
    }

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = convertView ?: LayoutInflater.from(mContext).inflate(R.layout.display_font_list_item, parent, false)
        val font = getItem(position)
        val textView = view.findViewById<TextView>(R.id.name)
        if (font != null && font.regular != null) {
            textView.typeface = Fonts.getTypeface(mContext, font.regular!!)
            textView.text = font.name
        } else {
            textView.typeface = null
            textView.setText(R.string.display_settings_font_original)
        }
        return view
    }

    fun indexOf(font: Font): Int = mFonts.indexOf(font)
}
