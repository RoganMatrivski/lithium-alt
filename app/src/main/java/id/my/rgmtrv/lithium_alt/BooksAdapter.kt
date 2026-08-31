package id.my.rgmtrv.lithium_alt

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.TimeInterpolator
import android.database.Cursor
import android.graphics.Color
import android.text.Spannable
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.view.ActionMode
import androidx.core.content.ContextCompat
import androidx.interpolator.view.animation.FastOutLinearInInterpolator
import androidx.interpolator.view.animation.LinearOutSlowInInterpolator
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.RequestManager
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import id.my.rgmtrv.lithium_alt.db.BooksTable
import id.my.rgmtrv.lithium_alt.util.ActionModeMultiCallback
import id.my.rgmtrv.lithium_alt.util.ThemeUtils
import java.util.regex.Pattern

class BooksAdapter(
    private val mActivity: AppCompatActivity,
    private val mOnItemClickListener: OnItemClickListener,
    private val mMultiChoiceModeListener: ActionModeMultiCallback
) : RecyclerView.Adapter<BooksAdapter.ViewHolder>() {

    private var mCursor: Cursor? = null
    private val mDarkMode: Boolean = ThemeUtils.isInDarkMode(mActivity)
    private var mFreeformMultiSelect: Boolean = false
    private val mGlide: RequestManager = Glide.with(mActivity)
    private var mLayoutMode: Int = 0
    private var mMultiChoiceActionMode: ActionMode? = null
    private var mMultiSelect: Boolean = false
    private var mSearchPattern: Pattern? = null
    private var mSearchQuery: String? = null
    private val mIndexes = CursorIndexContainer()
    private var mCheckedItemIds: MutableList<Long> = ArrayList()
    private var mMultiSelectCancelledIds: MutableList<Long> = ArrayList()

    val checkedItemIds: List<Long>
        get() = mCheckedItemIds

    fun interface OnItemClickListener {
        fun onItemClick(view: View, id: Long)
    }

    init {
        setHasStableIds(true)
    }

    fun swapCursor(cursor: Cursor?) {
        val oldCursor = mCursor
        if (oldCursor != null) {
            oldCursor.close()
        }
        mCursor = cursor
        if (cursor != null) {
            mIndexes.id = cursor.getColumnIndexOrThrow("_id")
            mIndexes.title = cursor.getColumnIndexOrThrow(BooksTable.COLUMN_TITLE)
            mIndexes.creator = cursor.getColumnIndexOrThrow(BooksTable.COLUMN_CREATOR)
            mIndexes.cover = cursor.getColumnIndexOrThrow(BooksTable.COLUMN_COVER)
            mIndexes.coverBackground = cursor.getColumnIndexOrThrow(BooksTable.COLUMN_COVER_BACKGROUND)
        }
        if (mMultiChoiceActionMode != null) {
            if (cursor == null) {
                endMultiSelect()
                return
            }
            val ids = ArrayList<Long>()
            while (cursor.moveToNext()) {
                ids.add(cursor.getLong(mIndexes.id))
            }
            val it = mCheckedItemIds.iterator()
            while (it.hasNext()) {
                if (!ids.contains(it.next())) {
                    it.remove()
                }
            }
            if (mCheckedItemIds.isEmpty()) {
                endMultiSelect()
            }
        }
    }

    fun setLayoutMode(layoutMode: Int) {
        mLayoutMode = layoutMode
        notifyDataSetChanged()
    }

    private fun highlightSearchQuery(text: String): Spannable {
        val spannable = Spannable.Factory.getInstance().newSpannable(text)
        val pattern = mSearchPattern ?: return spannable
        val matcher = pattern.matcher(text)
        while (matcher.find()) {
            spannable.setSpan(StyleSpan(1), matcher.start(), matcher.end(), 0)
        }
        return spannable
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val layoutRes = if (mLayoutMode == LAYOUT_GRID) R.layout.books_grid_item else R.layout.books_list_item
        return ViewHolder(LayoutInflater.from(mActivity).inflate(layoutRes, parent, false))
    }

    override fun getItemViewType(position: Int): Int {
        return if (mLayoutMode == LAYOUT_GRID) LAYOUT_GRID else LAYOUT_LIST
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val cursor = mCursor ?: return
        if (!cursor.moveToPosition(position)) {
            throw IllegalStateException("Couldn't move cursor to position $position (cursor size=${cursor.count})")
        }
        val title = cursor.getString(mIndexes.title) ?: ""
        var creator = cursor.getString(mIndexes.creator)
        if (creator == null) {
            creator = mActivity.getString(R.string.book_no_creator)
        }
        val query = mSearchQuery
        if (!query.isNullOrBlank()) {
            holder.titleView.text = highlightSearchQuery(title)
            holder.creatorView.text = highlightSearchQuery(creator)
        } else {
            holder.titleView.text = title
            holder.creatorView.text = creator
        }
        val cover = cursor.getString(mIndexes.cover)
        var color = cursor.getInt(mIndexes.coverBackground)
        var color2 = -1
        if (mDarkMode) {
            color = ContextCompat.getColor(mActivity, R.color.book_item_background_color)
        } else if (color == 0) {
            color2 = ContextCompat.getColor(mActivity, R.color.black_high)
            color = -986896
        }
        val rgb = Color.rgb(
            (Color.red(color) * 0.8f).toInt(),
            (Color.green(color) * 0.8f).toInt(),
            (Color.blue(color) * 0.8f).toInt()
        )
        if (cover != null) {
            mGlide.load(cover).transition(DrawableTransitionOptions.withCrossFade(100)).into(holder.coverView)
        } else {
            mGlide.clear(holder.coverView)
            holder.coverView.setImageBitmap(null)
        }
        if (mLayoutMode == LAYOUT_GRID) {
            holder.titleView.setTextColor(color2)
            holder.creatorView.setTextColor(color2)
            holder.footerView.setBackgroundColor(color)
        } else if (mDarkMode) {
            holder.footerView.setBackgroundColor(color)
        }
        holder.coverContainerView.setBackgroundColor(rgb)
        holder.noCoverView.visibility = if (cover != null) View.GONE else View.VISIBLE
        val isChecked = mCheckedItemIds.contains(cursor.getLong(mIndexes.id))
        if (isChecked != holder.itemView.isActivated) {
            if (holder.itemView.windowVisibility == View.VISIBLE) {
                holder.setChecked(isChecked)
            } else {
                holder.setCheckedInstant(isChecked)
            }
        }
    }

    override fun getItemCount(): Int = mCursor?.count ?: 0

    override fun getItemId(position: Int): Long {
        val cursor = mCursor ?: return 0L
        if (!cursor.moveToPosition(position)) {
            throw IllegalStateException("Couldn't move cursor to position $position (cursor size=${cursor.count})")
        }
        return cursor.getLong(mIndexes.id)
    }

    fun getCheckedItemIds(): ArrayList<Long> = ArrayList(mCheckedItemIds)

    fun setFreeformMultiSelect(freeform: Boolean) {
        if (freeform) {
            if (mMultiSelect) {
                if (mFreeformMultiSelect) {
                    return
                }
                endMultiSelect()
            }
            mMultiSelectCancelledIds = ArrayList()
            mMultiSelect = true
            mFreeformMultiSelect = true
            return
        }
        endMultiSelect()
    }

    fun endMultiSelect() {
        if (mMultiSelect) {
            mMultiChoiceActionMode?.finish()
            mMultiChoiceActionMode = null
            if (mCheckedItemIds.isNotEmpty()) {
                mMultiSelectCancelledIds = ArrayList(mCheckedItemIds)
                mCheckedItemIds.clear()
                notifyDataSetChanged()
            }
            mMultiSelect = false
            mFreeformMultiSelect = false
        }
    }

    fun restoreSelectionState(list: MutableList<Long>) {
        mMultiSelect = true
        mCheckedItemIds = list
        val actionMode = mActivity.startSupportActionMode(mMultiChoiceModeListener)
        mMultiChoiceActionMode = actionMode
        if (actionMode != null) {
            mMultiChoiceModeListener.onCheckedItemsChanged(actionMode)
        }
    }

    fun selectAll() {
        val cursor = mCursor ?: return
        if (cursor.count == 0) return
        mCheckedItemIds.clear()
        cursor.moveToPosition(-1)
        while (cursor.moveToNext()) {
            mCheckedItemIds.add(cursor.getLong(mIndexes.id))
        }
        if (!mMultiSelect) {
            mMultiSelect = true
            mMultiChoiceActionMode = mActivity.startSupportActionMode(mMultiChoiceModeListener)
        }
        mMultiChoiceActionMode?.let { mMultiChoiceModeListener.onCheckedItemsChanged(it) }
        notifyDataSetChanged()
    }

    fun setSearchQuery(query: String?) {
        mSearchQuery = query
        if (query != null) {
            mSearchPattern = Pattern.compile(Pattern.quote(query), Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE)
        }
    }

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view), View.OnClickListener, View.OnLongClickListener {
        val titleView: TextView = view.findViewById(R.id.title)
        val creatorView: TextView = view.findViewById(R.id.creator)
        val coverContainerView: View = view.findViewById(R.id.cover_container)
        val coverView: ImageView = view.findViewById(R.id.cover)
        val noCoverView: View = view.findViewById(R.id.noCover)
        val footerView: View = view.findViewById(R.id.footer)
        val selectedView: View = view.findViewById(R.id.selected_scrim)
        val selectedCheck: View = view.findViewById(R.id.selected_check)

        init {
            view.setOnClickListener(this)
            view.setOnLongClickListener(this)
        }

        override fun onClick(v: View) {
            if (mMultiSelect) {
                setCheckedAndChangeState(!mCheckedItemIds.contains(itemId))
                if (mCheckedItemIds.isEmpty() && !mFreeformMultiSelect) {
                    endMultiSelect()
                }
                return
            }
            mOnItemClickListener.onItemClick(v, itemId)
        }

        override fun onLongClick(v: View): Boolean {
            if (mMultiSelect) {
                return false
            }
            mMultiChoiceActionMode = mActivity.startSupportActionMode(mMultiChoiceModeListener)
            mMultiSelectCancelledIds = ArrayList()
            mMultiSelect = true
            setCheckedAndChangeState(true)
            return true
        }

        fun setChecked(checked: Boolean) {
            itemView.isActivated = checked
            animateCheckedState(checked)
        }

        fun setCheckedAndChangeState(checked: Boolean) {
            if (checked) {
                mCheckedItemIds.add(itemId)
            } else {
                mCheckedItemIds.remove(itemId)
            }
            setChecked(checked)
            mMultiChoiceActionMode?.let { mMultiChoiceModeListener.onCheckedItemsChanged(it) }
        }

        fun animateCheckedState(checked: Boolean) {
            val interpolator: TimeInterpolator = if (checked) {
                LinearOutSlowInInterpolator()
            } else {
                FastOutLinearInInterpolator()
            }
            if (checked) {
                selectedView.animate().cancel()
                selectedView.visibility = View.VISIBLE
                selectedView.alpha = 0.0f
                selectedView.animate().alpha(1.0f).setDuration(150L).setInterpolator(interpolator).setListener(null)
                selectedCheck.animate().cancel()
                selectedCheck.visibility = View.VISIBLE
                selectedCheck.scaleX = 0.0f
                selectedCheck.scaleY = 0.0f
                selectedCheck.alpha = 0.0f
                selectedCheck.animate().scaleX(1.0f).scaleY(1.0f).alpha(1.0f).setDuration(150L).setInterpolator(interpolator).setListener(null)
            } else {
                selectedView.animate().cancel()
                selectedView.animate().alpha(0.0f).setDuration(80L).setInterpolator(interpolator).setListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        selectedView.visibility = View.GONE
                    }
                })
                selectedCheck.animate().cancel()
                selectedCheck.animate().scaleX(0.0f).scaleY(0.0f).alpha(1.0f).setDuration(80L).setInterpolator(interpolator).setListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        selectedCheck.visibility = View.GONE
                    }
                })
            }
        }

        fun resetCheckedProperties() {
            selectedView.animate().cancel()
            selectedView.alpha = 1.0f
            selectedCheck.animate().cancel()
            selectedCheck.scaleX = 1.0f
            selectedCheck.scaleY = 1.0f
        }

        fun setCheckedInstant(checked: Boolean) {
            itemView.isActivated = checked
            resetCheckedProperties()
            selectedView.visibility = if (checked) View.VISIBLE else View.GONE
            selectedCheck.visibility = if (checked) View.VISIBLE else View.GONE
        }
    }

    private class CursorIndexContainer {
        var cover: Int = 0
        var coverBackground: Int = 0
        var creator: Int = 0
        var id: Int = 0
        var title: Int = 0
    }

    companion object {
        const val LAYOUT_GRID = 0
        const val LAYOUT_LIST = 1
    }
}
