package id.my.rgmtrv.lithium_alt.widget

import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.MenuItem
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import id.my.rgmtrv.lithium_alt.R
import id.my.rgmtrv.lithium_alt.util.Utils

class SearchBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.appcompat.R.attr.toolbarStyle
) : NavigationTintedToolbar(context, attrs, defStyleAttr),
    TextWatcher,
    TextView.OnEditorActionListener,
    Toolbar.OnMenuItemClickListener,
    View.OnClickListener {

    private var mClearItem: MenuItem? = null
    private var mContext: Context = context
    private var mExtraMenuListener: Toolbar.OnMenuItemClickListener? = null
    private var mListener: SearchBarListener? = null
    private lateinit var mQueryView: EditText
    private var mVoiceItem: MenuItem? = null

    interface SearchBarListener {
        fun onSearchBack()
        fun onSearchClearHistoryClicked()
        fun onSearchQueryChanged(query: String)
        fun onSearchSubmitted(query: String)
        fun onSearchVoiceClicked()
    }

    init {
        init(context, attrs)
    }

    private fun init(context: Context, attrs: AttributeSet?) {
        this.mContext = context
        setNavigationIcon(R.drawable.ic_arrow_up)
        setNavigationContentDescription(R.string.action_search_up)
        val pad = Utils.dpToPx(mContext, 16)
        mQueryView = EditText(mContext).apply {
            id = R.id.search_query
            background = null
            imeOptions = 268435459
            inputType = 1
            textSize = 18.0f
            setPadding(pad, 0, pad, 0)
            setHintTextColor(ContextCompat.getColor(mContext, R.color.text_hint))
            addTextChangedListener(this@SearchBarView)
            setOnEditorActionListener(this@SearchBarView)
        }
        addView(mQueryView, Toolbar.LayoutParams(-1, -1))
        contentInsetStartWithNavigation = 0
        if (attrs != null) {
            val a = context.obtainStyledAttributes(attrs, R.styleable.SearchBarView, 0, 0)
            mQueryView.hint = a.getString(0)
            a.recycle()
        }
        setOnMenuItemClickListener(this)
        setNavigationOnClickListener(this)
        inflateMenu(R.menu.search_bar)
        mClearItem = menu.findItem(R.id.clear)
        mVoiceItem = menu.findItem(R.id.voice)
    }

    fun setListener(listener: SearchBarListener?) {
        this.mListener = listener
    }

    fun addExtraMenuResource(menuResId: Int, listener: Toolbar.OnMenuItemClickListener?) {
        this.mExtraMenuListener = listener
        inflateMenu(menuResId)
    }

    fun activate() {
        mQueryView.setText("")
        mQueryView.requestFocus()
        val imm = mContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showSoftInput(mQueryView, 1)
    }

    fun deactivate() {
        val imm = mContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(mQueryView.windowToken, 2)
    }

    fun setQueryAndSubmit(query: String) {
        mQueryView.setText(query)
        mQueryView.setSelection(query.length)
        submit()
    }

    override fun onClick(v: View?) {
        mListener?.onSearchBack()
    }

    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

    override fun afterTextChanged(s: Editable?) {
        val len = s?.length ?: 0
        mClearItem?.isVisible = (len != 0)
        mVoiceItem?.isVisible = (len == 0)
        mListener?.onSearchQueryChanged(s?.toString()?.trim() ?: "")
    }

    override fun onEditorAction(v: TextView?, actionId: Int, event: KeyEvent?): Boolean {
        submit()
        return true
    }

    private fun submit() {
        val trimmed = mQueryView.text.toString().trim()
        if (trimmed.isEmpty()) {
            return
        }
        mListener?.onSearchSubmitted(trimmed)
        val imm = mContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(mQueryView.windowToken, 2)
    }

    override fun onMenuItemClick(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.clear -> activate()
            R.id.clear_history -> mListener?.onSearchClearHistoryClicked()
            R.id.voice -> mListener?.onSearchVoiceClicked()
        }
        val extra = mExtraMenuListener
        if (extra == null) {
            return true
        }
        extra.onMenuItemClick(item)
        return true
    }
}
