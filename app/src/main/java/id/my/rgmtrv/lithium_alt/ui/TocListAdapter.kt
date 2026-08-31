package id.my.rgmtrv.lithium_alt.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import id.my.rgmtrv.lithium_alt.R
import id.my.rgmtrv.lithium_alt.book.TocEntry
import id.my.rgmtrv.lithium_alt.util.Utils

class TocListAdapter(
    private val mContext: Context,
    private val mOnClickListener: OnClickListener
) : RecyclerView.Adapter<TocListAdapter.ViewHolder>() {

    private var mAllEntries: List<TocEntry>? = null
    private var mCurrentEntry: TocEntry? = null
    private var mEntries: MutableList<TocEntry> = ArrayList()
    private val mExpandedRoots: MutableSet<TocEntry> = HashSet()

    fun interface OnClickListener {
        fun onTocEntryClick(tocEntry: TocEntry)
    }

    override fun getItemId(position: Int): Long = 0L

    fun setEntries(list: List<TocEntry>) {
        this.mAllEntries = list
        this.mEntries.clear()
        for (tocEntry in list) {
            if (tocEntry.parent == null) {
                this.mEntries.add(tocEntry)
            }
        }
        notifyDataSetChanged()
    }

    private fun updateEntries() {
        val all = mAllEntries ?: return
        val addedIndices = ArrayList<Int>()
        val removedIndices = ArrayList<Int>()
        val newEntries = ArrayList<TocEntry>()
        var index = 0
        for (tocEntry in all) {
            val parent = tocEntry.parent
            if (parent == null || mExpandedRoots.contains(parent)) {
                newEntries.add(tocEntry)
                if (!mEntries.contains(tocEntry)) {
                    addedIndices.add(index)
                }
                index++
            } else {
                val existingIndex = mEntries.indexOf(tocEntry)
                if (existingIndex != -1) {
                    removedIndices.add(0, existingIndex)
                }
            }
        }
        this.mEntries = newEntries
        for (removed in removedIndices) {
            notifyItemRemoved(removed)
        }
        for (added in addedIndices) {
            notifyItemInserted(added)
        }
    }

    fun setCurrentEntry(tocEntry: TocEntry?) {
        val expandedParents = HashSet<TocEntry>()
        if (tocEntry != null) {
            var curr = tocEntry.parent
            while (curr != null) {
                if (mExpandedRoots.add(curr)) {
                    expandedParents.add(curr)
                }
                curr = curr.parent
            }
        }
        if (expandedParents.isNotEmpty()) {
            updateEntries()
        }
        for (i in 0 until mEntries.size) {
            val entry = mEntries[i]
            if (entry == mCurrentEntry || entry == tocEntry || expandedParents.contains(entry)) {
                notifyItemChanged(i)
            }
        }
        this.mCurrentEntry = tocEntry
    }

    fun toggleRoot(tocEntry: TocEntry): Boolean {
        val isExpanded: Boolean
        if (mExpandedRoots.contains(tocEntry)) {
            collapseRoot(tocEntry)
            isExpanded = false
        } else {
            mExpandedRoots.add(tocEntry)
            isExpanded = true
        }
        updateEntries()
        return isExpanded
    }

    private fun collapseRoot(tocEntry: TocEntry) {
        mExpandedRoots.remove(tocEntry)
        tocEntry.children?.let { children ->
            for (child in children) {
                collapseRoot(child)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(LayoutInflater.from(mContext).inflate(R.layout.toc_list_item, parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val tocEntry = mEntries[position]
        holder.title.text = tocEntry.title
        holder.itemView.isActivated = (tocEntry == mCurrentEntry)
        holder.title.setPadding(tocEntry.depth * Utils.dpToPx(mContext, 20), 0, 0, 0)
        val hasChildren = tocEntry.children?.isNotEmpty() == true
        holder.expand.visibility = if (hasChildren) View.VISIBLE else View.GONE
        holder.setExpanded(mExpandedRoots.contains(tocEntry))
    }

    override fun getItemCount(): Int = mEntries.size

    fun getFinalPosition(tocEntry: TocEntry): Int = mEntries.indexOf(tocEntry)

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.title)
        val expand: ImageView = view.findViewById(R.id.expand)

        init {
            view.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    mOnClickListener.onTocEntryClick(mEntries[pos])
                }
            }
            expand.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    setExpanded(toggleRoot(mEntries[pos]))
                }
            }
        }

        fun setExpanded(expanded: Boolean) {
            expand.setImageResource(if (expanded) R.drawable.ic_expand_less else R.drawable.ic_expand_more)
            expand.contentDescription = if (expanded) {
                mContext.getString(R.string.contents_collapse_desc)
            } else {
                mContext.getString(R.string.contents_expand_desc)
            }
        }
    }
}
