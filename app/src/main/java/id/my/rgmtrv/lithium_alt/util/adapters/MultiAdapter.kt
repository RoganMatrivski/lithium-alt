package id.my.rgmtrv.lithium_alt.util.adapters

import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter

class MultiAdapter : BaseAdapter() {
    private var mCurrentSize = 0
    private val mSources = mutableListOf<SourceInfo>()

    class Projection {
        @JvmField var adapter: BaseAdapter? = null
        @JvmField var index: Int = 0
        @JvmField var source: SourceInfo? = null
    }

    override fun areAllItemsEnabled(): Boolean = false

    fun addAdapter(baseAdapter: BaseAdapter?) {
        if (baseAdapter != null) {
            mSources.add(SourceInfo(baseAdapter))
        }
    }

    override fun getCount(): Int = mCurrentSize

    override fun getItem(position: Int): Any? {
        val projection = getProjection(position)
        return projection.adapter?.getItem(projection.index)
    }

    override fun getItemId(position: Int): Long {
        val projection = getProjection(position)
        return projection.adapter?.getItemId(projection.index) ?: 0L
    }

    override fun isEnabled(position: Int): Boolean {
        val projection = getProjection(position)
        return projection.adapter?.isEnabled(projection.index) ?: false
    }

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View? {
        val projection = getProjection(position)
        return projection.adapter?.getView(projection.index, convertView, parent)
    }

    override fun getViewTypeCount(): Int {
        var count = 0
        for (source in mSources) {
            count += source.adapter.viewTypeCount
        }
        return if (count > 0) count else 1
    }

    override fun getItemViewType(position: Int): Int {
        val projection = getProjection(position)
        var count = 0
        for (source in mSources) {
            if (projection.source === source) {
                break
            }
            count += source.adapter.viewTypeCount
        }
        return count + (projection.source?.adapter?.getItemViewType(projection.index) ?: 0)
    }

    override fun notifyDataSetChanged() {
        var total = 0
        for (sourceInfo in mSources) {
            if (sourceInfo.enabled) {
                sourceInfo.adapter.notifyDataSetChanged()
                sourceInfo.curStartIndex = total
                sourceInfo.curCount = sourceInfo.adapter.count
                total += sourceInfo.curCount
            }
        }
        mCurrentSize = total
        super.notifyDataSetChanged()
    }

    fun getProjection(position: Int): Projection {
        val projection = Projection()
        for (sourceInfo in mSources) {
            if (sourceInfo.enabled && position >= sourceInfo.curStartIndex && position < sourceInfo.curStartIndex + sourceInfo.curCount) {
                projection.source = sourceInfo
                projection.adapter = sourceInfo.adapter
                projection.index = position - sourceInfo.curStartIndex
                break
            }
        }
        if (projection.source != null) {
            return projection
        }
        throw IndexOutOfBoundsException("getProjection() called with out of bounds index=$position, size=$mCurrentSize")
    }

    fun setEnabled(baseAdapter: BaseAdapter?, enabled: Boolean) {
        if (baseAdapter == null) return
        for (sourceInfo in mSources) {
            if (sourceInfo.adapter === baseAdapter) {
                sourceInfo.enabled = enabled
                return
            }
        }
    }

    class SourceInfo(val adapter: BaseAdapter) {
        var curCount: Int = 0
        var curStartIndex: Int = 0
        var enabled: Boolean = true
    }
}
