package id.my.rgmtrv.lithium_alt.annotations

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import id.my.rgmtrv.lithium_alt.R
import java.util.ArrayList

class SelectionToolbarOverflowAdapter(
    private val mContext: Context,
    private val mListener: Listener
) : RecyclerView.Adapter<SelectionToolbarOverflowAdapter.Holder>() {

    private var mActions: List<Action> = ArrayList()
    private var mTopToBottom: Boolean = false

    class Action {
        @JvmField var className: String? = null
        @JvmField var name: String? = null
        @JvmField var packageName: String? = null
    }

    interface Listener {
        fun onActionClick(action: Action)
        fun onOverflowBack()
    }

    fun setActions(actions: List<Action>) {
        this.mActions = actions
    }

    fun setTopToBottom(topToBottom: Boolean) {
        this.mTopToBottom = topToBottom
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val layout = if (viewType == 0) R.layout.selection_toolbar_overflow_action else R.layout.selection_toolbar_overflow_back
        return Holder(LayoutInflater.from(mContext).inflate(layout, parent, false))
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        var pos = position
        if (holder.nameView != null) {
            if (mTopToBottom) {
                pos--
            }
            val action = mActions[pos]
            holder.nameView?.text = action.name
            holder.itemView.setOnClickListener {
                mListener.onActionClick(action)
            }
        } else {
            holder.backView?.setOnClickListener {
                mListener.onOverflowBack()
            }
        }
    }

    override fun getItemCount(): Int {
        return mActions.size + 1
    }

    override fun getItemViewType(position: Int): Int {
        if (mTopToBottom && position == 0) {
            return 1
        }
        return if (mTopToBottom || position != mActions.size) 0 else 1
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        var backView: ImageButton? = view.findViewById(R.id.back)
        var nameView: TextView? = view.findViewById(R.id.name)
    }
}
