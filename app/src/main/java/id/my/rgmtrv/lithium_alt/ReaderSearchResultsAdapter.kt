package id.my.rgmtrv.lithium_alt

import android.content.Context
import android.text.Spannable
import android.text.style.ForegroundColorSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import id.my.rgmtrv.lithium_alt.book.SearchResult

class ReaderSearchResultsAdapter(private val mContext: Context) : RecyclerView.Adapter<ReaderSearchResultsAdapter.ViewHolder>() {

    private var mLoading = true
    private var mOnClickListener: OnClickListener? = null
    private var mResults: List<SearchResult> = ArrayList()

    fun interface OnClickListener {
        fun onSearchResultClick(searchResult: SearchResult)
    }

    fun setOnClickListener(onClickListener: OnClickListener?) {
        this.mOnClickListener = onClickListener
    }

    fun finished(list: List<SearchResult>) {
        this.mResults = list
        this.mLoading = false
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(viewGroup: ViewGroup, viewType: Int): ViewHolder {
        return when (viewType) {
            TYPE_ITEM -> ViewHolder(LayoutInflater.from(mContext).inflate(R.layout.reader_search_result, viewGroup, false))
            TYPE_ITEM_TOC -> ViewHolder(LayoutInflater.from(mContext).inflate(R.layout.reader_search_result_toc, viewGroup, false))
            else -> ViewHolder(LayoutInflater.from(mContext).inflate(R.layout.reader_search_header, viewGroup, false))
        }
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, position: Int) {
        if (getItemViewType(position) != TYPE_HEADER) {
            val searchResult = mResults[position - 1]
            val spannable = Spannable.Factory.getInstance().newSpannable(searchResult.snippet)
            spannable.setSpan(
                ForegroundColorSpan(ContextCompat.getColor(mContext, R.color.app_secondary)),
                searchResult.snippetIndexStart,
                searchResult.snippetIndexEnd,
                0
            )
            viewHolder.snippet?.text = spannable
            viewHolder.itemView.setOnClickListener {
                mOnClickListener?.onSearchResultClick(searchResult)
            }
            return
        }
        if (mLoading) {
            viewHolder.info?.setText(R.string.reader_search_searching)
            viewHolder.progressBar?.visibility = View.VISIBLE
        } else {
            viewHolder.info?.text = mContext.resources.getQuantityString(
                R.plurals.reader_search_results,
                mResults.size,
                mResults.size
            )
            viewHolder.progressBar?.visibility = View.INVISIBLE
        }
    }

    override fun getItemCount(): Int = mResults.size + 1

    override fun getItemViewType(position: Int): Int {
        if (position == 0) {
            return TYPE_HEADER
        }
        return if (mResults[position - 1].type == 0) TYPE_ITEM else TYPE_ITEM_TOC
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView? = view.findViewById(R.id.title)
        val snippet: TextView? = view.findViewById(R.id.snippet)
        val info: TextView? = view.findViewById(R.id.info)
        val progressBar: ProgressBar? = view.findViewById(R.id.progress)
    }

    companion object {
        private const val TYPE_HEADER = 2
        private const val TYPE_ITEM = 0
        private const val TYPE_ITEM_TOC = 1
    }
}
