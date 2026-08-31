package id.my.rgmtrv.lithium_alt.themes

import android.content.Context
import android.content.DialogInterface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.util.Log
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import id.my.rgmtrv.lithium_alt.BaseActivity
import id.my.rgmtrv.lithium_alt.R
import id.my.rgmtrv.lithium_alt.model.ProManager
import id.my.rgmtrv.lithium_alt.util.HtmlCompat
import id.my.rgmtrv.lithium_alt.util.Utils

class ThemesActivity : BaseActivity(), ThemeEditColorView.OnColorChangedListener, View.OnClickListener {

    private var mActivateButton: Button? = null
    private var mBackgroundColorView: ThemeEditColorView? = null
    private var mLinkColorView: ThemeEditColorView? = null
    private var mListAdapter: Adapter? = null
    private var mManager: ThemeManager? = null
    private var mMoreView: ImageButton? = null
    private var mNameView: TextView? = null
    private var mNoThemesView: View? = null
    private var mPreviewView: TextView? = null
    private var mRenameView: ImageButton? = null
    private var mTextColorView: ThemeEditColorView? = null
    private var mTheme: Theme? = null
    private var mThemeFrameView: View? = null
    private var mThemeList: MutableList<Theme> = ArrayList()
    private var mUseDarkChromeView: CheckBox? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_themes)
        setDisplayUpButton(true)
        if (!ProManager.isUnlocked(this)) {
            finish()
            return
        }
        if (Build.VERSION.SDK_INT < 21) {
            findViewById<View>(R.id.kk_divider)?.visibility = View.VISIBLE
        }
        val themeManager = ThemeManager.getInstance(this)
        mManager = themeManager
        mThemeList = themeManager.themes.toMutableList()
        val recyclerView = findViewById<RecyclerView>(R.id.list)
        recyclerView.layoutManager = LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false)
        val adapter = Adapter(this)
        mListAdapter = adapter
        recyclerView.adapter = adapter

        mThemeFrameView = findViewById(R.id.theme_frame)
        mNoThemesView = findViewById(R.id.no_themes)
        mNameView = findViewById(R.id.name)
        mActivateButton = findViewById<Button>(R.id.activate_button)?.also { it.setOnClickListener(this) }
        mRenameView = findViewById<ImageButton>(R.id.rename_button)?.also { it.setOnClickListener(this) }
        mMoreView = findViewById<ImageButton>(R.id.more_button)?.also { it.setOnClickListener(this) }
        mPreviewView = findViewById<TextView>(R.id.preview)?.also {
            it.text = HtmlCompat.fromHtml(getString(R.string.theme_preview_text))
        }

        mBackgroundColorView = findViewById<ThemeEditColorView>(R.id.background_color)?.also { setupColorView(it) }
        mTextColorView = findViewById<ThemeEditColorView>(R.id.text_color)?.also { setupColorView(it) }
        mLinkColorView = findViewById<ThemeEditColorView>(R.id.link_color)?.also { setupColorView(it) }
        mUseDarkChromeView = findViewById<CheckBox>(R.id.use_dark_chrome)?.also { cb ->
            cb.setOnCheckedChangeListener { _, isChecked ->
                val theme = mTheme ?: return@setOnCheckedChangeListener
                theme.darkChrome = isChecked
                mManager?.updateThemeDarkChrome(theme.id, isChecked)
            }
        }

        if (mThemeList.isNotEmpty()) {
            val extras = intent?.extras
            val targetId: Long = when {
                savedInstanceState != null && savedInstanceState.containsKey("id") -> savedInstanceState.getLong("id")
                extras != null && extras.containsKey(EXTRA_THEME_ID) -> extras.getLong(EXTRA_THEME_ID)
                else -> mThemeList[0].id
            }
            if (!selectTheme(targetId)) {
                selectTheme(mThemeList[0].id)
            }
            hideNoThemes()
        } else {
            showNoThemes()
        }
    }

    private fun showNoThemes() {
        mThemeFrameView?.visibility = View.GONE
        mNoThemesView?.visibility = View.VISIBLE
    }

    private fun hideNoThemes() {
        mThemeFrameView?.visibility = View.VISIBLE
        mNoThemesView?.visibility = View.GONE
    }

    private fun setupColorView(view: ThemeEditColorView) {
        val fm = supportFragmentManager
        val tag = "color_${view.id}"
        view.setFragmentManager(fm)
        view.setFragmentTag(tag)
        view.setOnColorChangedListener(this)
        val fragment = fm.findFragmentByTag(tag)
        if (fragment != null) {
            view.onFragmentRestored(fragment)
        }
    }

    private fun selectTheme(id: Long): Boolean {
        val theme = findThemeWithId(id) ?: run {
            Log.e(TAG, "No such theme $id")
            return false
        }
        mTheme = theme
        mNameView?.text = theme.name
        mBackgroundColorView?.setColor(theme.backgroundColor)
        mTextColorView?.setColor(theme.textColor)
        mLinkColorView?.setColor(theme.linkColor)
        mUseDarkChromeView?.isChecked = theme.darkChrome
        updatePreview()
        updateActivateButton()
        mListAdapter?.notifyDataSetChanged()
        return true
    }

    private fun updatePreview() {
        val theme = mTheme ?: return
        mPreviewView?.setBackgroundColor(theme.backgroundColor or ViewCompat.MEASURED_STATE_MASK)
        mPreviewView?.setTextColor(theme.textColor or ViewCompat.MEASURED_STATE_MASK)
        mPreviewView?.setLinkTextColor(theme.linkColor or ViewCompat.MEASURED_STATE_MASK)
    }

    private fun updateActivateButton() {
        val theme = mTheme ?: return
        val isActive = theme.id == mManager?.themeId
        val drawable: Drawable? = if (isActive) {
            ContextCompat.getDrawable(this, R.drawable.ic_theme_active)?.let { d ->
                val wrapped = DrawableCompat.wrap(d)
                DrawableCompat.setTint(wrapped, ContextCompat.getColor(this, R.color.app_secondary))
                wrapped
            }
        } else null

        mActivateButton?.setCompoundDrawablesRelativeWithIntrinsicBounds(drawable, null, null, null)
        mActivateButton?.setText(if (isActive) R.string.theme_active else R.string.theme_activate)
        mActivateButton?.isEnabled = !isActive
    }

    private fun refreshThemes() {
        mThemeList = (mManager?.themes ?: emptyList()).toMutableList()
        mListAdapter?.notifyDataSetChanged()
    }

    private fun findThemeWithId(id: Long): Theme? {
        return mThemeList.firstOrNull { it.id == id }
    }

    fun onThemeClick(id: Long) {
        selectTheme(id)
    }

    override fun onColorChanged(view: View, color: Int) {
        val theme = mTheme ?: return
        when (view) {
            mBackgroundColorView -> {
                theme.backgroundColor = color
                mManager?.updateThemeColor(theme.id, 0, color)
            }
            mTextColorView -> {
                theme.textColor = color
                mManager?.updateThemeColor(theme.id, 1, color)
            }
            mLinkColorView -> {
                theme.linkColor = color
                mManager?.updateThemeColor(theme.id, 2, color)
            }
        }
        updatePreview()
        refreshThemes()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mTheme?.let { outState.putLong("id", it.id) }
    }

    override fun onClick(v: View?) {
        if (v == mRenameView) {
            showRenameDialog()
            return
        }
        if (v == mMoreView) {
            showMoreMenu()
        } else if (v == mActivateButton) {
            mTheme?.let { mManager?.setTheme(it.id) }
            updateActivateButton()
        }
    }

    private fun showMoreMenu() {
        val moreView = mMoreView ?: return
        val popupMenu = PopupMenu(this, moreView)
        popupMenu.inflate(R.menu.theme)
        popupMenu.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.delete) {
                showDeleteDialog()
                true
            } else {
                false
            }
        }
        popupMenu.show()
    }

    fun showRenameDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_theme_name, null, false)
        val editText = view.findViewById<EditText>(R.id.name)
        val theme = mTheme ?: return
        editText.setText(theme.name)
        editText.selectAll()
        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.theme_rename_dialog_title)
            .setNegativeButton(R.string.theme_rename_dialog_cancel, null)
            .setPositiveButton(R.string.theme_rename_dialog_ok) { _, _ ->
                val name = editText.text.toString().trim()
                if (!TextUtils.isEmpty(name)) {
                    theme.name = name
                    mNameView?.text = name
                    mManager?.updateThemeName(theme.id, name)
                    refreshThemes()
                }
            }
            .setView(view)
            .create()
        dialog.window?.setSoftInputMode(4)
        editText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun afterTextChanged(s: Editable?) {
                dialog.getButton(DialogInterface.BUTTON_POSITIVE)?.isEnabled = !editText.text.toString().trim().isEmpty()
            }
        })
        editText.setOnEditorActionListener { _, _, _ ->
            dialog.getButton(DialogInterface.BUTTON_POSITIVE)?.callOnClick()
            true
        }
        dialog.show()
    }

    fun showNewDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_theme_name, null, false)
        val editText = view.findViewById<EditText>(R.id.name)
        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.theme_new_dialog_title)
            .setNegativeButton(R.string.theme_new_dialog_cancel, null)
            .setPositiveButton(R.string.theme_new_dialog_ok) { _, _ ->
                val name = editText.text.toString().trim()
                if (!TextUtils.isEmpty(name)) {
                    val manager = mManager ?: return@setPositiveButton
                    val theme = mTheme
                    val newId = if (theme != null) {
                        manager.newThemeCloned(theme, name)
                    } else {
                        manager.newTheme(name, 0, ViewCompat.MEASURED_SIZE_MASK, 15785577, true)
                    }
                    if (newId > 0) {
                        refreshThemes()
                        selectTheme(newId)
                        hideNoThemes()
                    } else {
                        Log.e(TAG, "Failed to create new theme.")
                    }
                }
            }
            .setView(view)
            .create()
        dialog.window?.setSoftInputMode(4)
        editText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun afterTextChanged(s: Editable?) {
                dialog.getButton(DialogInterface.BUTTON_POSITIVE)?.isEnabled = !editText.text.toString().trim().isEmpty()
            }
        })
        editText.setOnEditorActionListener { _, _, _ ->
            dialog.getButton(DialogInterface.BUTTON_POSITIVE)?.callOnClick()
            true
        }
        dialog.show()
        dialog.getButton(DialogInterface.BUTTON_POSITIVE)?.isEnabled = false
    }

    private fun showDeleteDialog() {
        AlertDialog.Builder(this)
            .setMessage(R.string.theme_delete_dialog_message)
            .setNegativeButton(R.string.theme_delete_dialog_cancel, null)
            .setPositiveButton(R.string.theme_delete_dialog_ok) { _, _ -> deleteCurrentTheme() }
            .show()
    }

    private fun deleteCurrentTheme() {
        val theme = mTheme ?: return
        var idx = -1
        for (i in mThemeList.indices) {
            if (mThemeList[i].id == theme.id) {
                idx = i
                break
            }
        }
        mManager?.deleteTheme(theme.id)
        refreshThemes()
        if (mThemeList.isEmpty()) {
            mTheme = null
            showNoThemes()
        } else if (idx < 1) {
            selectTheme(mThemeList[0].id)
        } else if (idx < mThemeList.size) {
            selectTheme(mThemeList[idx].id)
        } else {
            selectTheme(mThemeList[idx - 1].id)
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.themes, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (super.onOptionsItemSelected(item)) {
            return true
        }
        if (item.itemId == R.id.reset) {
            showResetDialog()
            return true
        }
        return false
    }

    private fun showResetDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.themes_reset_dialog_title)
            .setMessage(R.string.themes_reset_dialog_message)
            .setNegativeButton(R.string.themes_reset_dialog_cancel, null)
            .setPositiveButton(R.string.themes_reset_dialog_ok) { _, _ ->
                mManager?.resetToDefaults(true)
                refreshThemes()
                if (mThemeList.isNotEmpty()) {
                    selectTheme(mThemeList[0].id)
                }
                hideNoThemes()
            }
            .show()
    }

    inner class Adapter(private val mContext: Context) : RecyclerView.Adapter<ViewHolder>() {

        init {
            setHasStableIds(true)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val layoutRes = if (viewType == TYPE_THEME) R.layout.themes_theme_item else R.layout.themes_theme_add_item
            return ViewHolder(LayoutInflater.from(mContext).inflate(layoutRes, parent, false))
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            if (position == mThemeList.size) {
                return
            }
            val theme = mThemeList[position]
            val compound = holder.compound ?: return
            compound.text = theme.name
            compound.isActivated = mTheme != null && mTheme!!.id == theme.id
            val color = theme.backgroundColor or ViewCompat.MEASURED_STATE_MASK
            val drawable = ContextCompat.getDrawable(mContext, R.drawable.themes_theme_circle)?.mutate() as? GradientDrawable
            if (drawable != null) {
                drawable.setColor(color)
                drawable.setStroke(
                    Utils.dpToPx(mContext, 1),
                    ColorUtils.compositeColors(ContextCompat.getColor(mContext, R.color.color_circle_stroke_overlay), color)
                )
                compound.setCompoundDrawablesWithIntrinsicBounds(null, drawable, null, null)
            }
        }

        override fun getItemCount(): Int = mThemeList.size + 1

        override fun getItemViewType(position: Int): Int {
            return if (position < mThemeList.size) TYPE_THEME else TYPE_ADD
        }

        override fun getItemId(position: Int): Long {
            if (position == mThemeList.size) {
                return -1L
            }
            return mThemeList[position].id
        }
    }

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val compound: TextView? = view as? TextView

        init {
            view.setOnClickListener {
                val id = itemId
                if (id != -1L) {
                    onThemeClick(id)
                } else {
                    showNewDialog()
                }
            }
        }
    }

    companion object {
        const val EXTRA_THEME_ID = "theme_id"
        private const val TAG = "ThemesActivity"
        private const val TYPE_THEME = 0
        private const val TYPE_ADD = 1
    }
}
