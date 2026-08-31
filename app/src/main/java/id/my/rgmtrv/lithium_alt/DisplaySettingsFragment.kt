package id.my.rgmtrv.lithium_alt

import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.view.ViewCompat
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import id.my.rgmtrv.lithium_alt.db.ThemesTable
import id.my.rgmtrv.lithium_alt.fonts.Font
import id.my.rgmtrv.lithium_alt.fonts.Fonts
import id.my.rgmtrv.lithium_alt.fonts.FontsAdapter
import id.my.rgmtrv.lithium_alt.model.ProManager
import id.my.rgmtrv.lithium_alt.themes.AppThemeManager
import id.my.rgmtrv.lithium_alt.themes.Theme
import id.my.rgmtrv.lithium_alt.themes.ThemeManager
import id.my.rgmtrv.lithium_alt.themes.ThemesActivity
import id.my.rgmtrv.lithium_alt.util.Utils
import id.my.rgmtrv.lithium_alt.widget.ExpansionScrollView
import java.util.Locale
import kotlin.math.roundToInt

class DisplaySettingsFragment : Fragment(), View.OnClickListener, SeekBar.OnSeekBarChangeListener, AdapterView.OnItemSelectedListener {

    private var mBrightnessAutoButton: ImageButton? = null
    private var mBrightnessSeekBar: SeekBar? = null
    private var mContentFeatures: Int = 0
    private var mDefaultMargin: Int = 0
    private var mEndPadding: View? = null
    private var mExpandButton: ImageButton? = null
    private var mFixedLayout: Boolean = false
    private var mFixedLayoutNoteView: View? = null
    private var mFlowAutoButton: Button? = null
    private var mFlowPagedButton: Button? = null
    private var mFlowScrolledButton: Button? = null
    private var mFlowStyleView: View? = null
    private var mFontsAdapter: FontsAdapter? = null
    private var mFontsSpinner: Spinner? = null
    private var mFontsView: View? = null
    private var mLanguage: String? = null
    private var mLineSpacingDecButton: ImageButton? = null
    private var mLineSpacingIncButton: ImageButton? = null
    private var mLineSpacingValueView: TextView? = null
    private var mLineSpacingView: View? = null
    private var mMarginDecButton: ImageButton? = null
    private var mMarginIncButton: ImageButton? = null
    private var mMarginValueView: TextView? = null
    private var mMarginView: View? = null
    private var mMoreSection: ViewGroup? = null
    private var mOnSettingChangedListener: OnSettingChangedListener? = null
    private var mPrefs: SharedPreferences? = null
    private var mTextAlignJustifyButton: ImageButton? = null
    private var mTextAlignStartButton: ImageButton? = null
    private var mTextAlignValueView: TextView? = null
    private var mTextAlignView: View? = null
    private var mTextSizeDecButton: ImageButton? = null
    private var mTextSizeIncButton: ImageButton? = null
    private var mTextSizeValueView: TextView? = null
    private var mTextSizeView: View? = null
    private var mThemeListView: RecyclerView? = null
    private var mThemeManager: ThemeManager? = null
    private var mThemeView: View? = null
    private var mThemesAdapter: ThemesAdapter? = null
    private var mThemesLaunched: Boolean = false

    interface OnSettingChangedListener {
        fun onBrightnessChanged()
        fun onBrightnessPreview(brightness: Float)
        fun onFlowStyleChanged(flow: String)
        fun onFontChanged(font: Font?)
        fun onLineSpacingChanged(lineSpacing: Float)
        fun onMarginChanged(margin: Int)
        fun onTextAlignChanged(align: Int)
        fun onTextSizeChanged(textSize: Int)
        fun onThemeChanged()
    }

    override fun onNothingSelected(parent: AdapterView<*>?) {}

    override fun onStartTrackingTouch(seekBar: SeekBar?) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val activity = requireActivity()
        mPrefs = PreferenceManager.getDefaultSharedPreferences(activity)
        mDefaultMargin = resources.getInteger(R.integer.default_margin_pc)
        mThemeManager = ThemeManager.getInstance(activity)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val expansionScrollView = inflater.inflate(R.layout.fragment_display_settings, container, false) as ExpansionScrollView
        mFixedLayoutNoteView = expansionScrollView.findViewById(R.id.fixedLayoutNote)
        mTextSizeView = expansionScrollView.findViewById(R.id.text_size)
        mTextSizeValueView = expansionScrollView.findViewById(R.id.textSizeValue)
        
        mTextSizeIncButton = expansionScrollView.findViewById<ImageButton>(R.id.textSizeIncrease)?.also { btn ->
            btn.setOnClickListener(this)
            btn.drawable?.let { btn.setImageDrawable(DrawableCompat.wrap(it.mutate())) }
        }
        mTextSizeDecButton = expansionScrollView.findViewById<ImageButton>(R.id.textSizeDecrease)?.also { btn ->
            btn.setOnClickListener(this)
            btn.drawable?.let { btn.setImageDrawable(DrawableCompat.wrap(it.mutate())) }
        }

        mMarginView = expansionScrollView.findViewById(R.id.margin)
        mMarginValueView = expansionScrollView.findViewById(R.id.marginValue)
        mMarginIncButton = expansionScrollView.findViewById<ImageButton>(R.id.marginIncrease)?.also { btn ->
            btn.setOnClickListener(this)
            btn.drawable?.let { btn.setImageDrawable(DrawableCompat.wrap(it.mutate())) }
        }
        mMarginDecButton = expansionScrollView.findViewById<ImageButton>(R.id.marginDecrease)?.also { btn ->
            btn.setOnClickListener(this)
            btn.drawable?.let { btn.setImageDrawable(DrawableCompat.wrap(it.mutate())) }
        }

        mLineSpacingView = expansionScrollView.findViewById(R.id.line_spacing)
        mLineSpacingValueView = expansionScrollView.findViewById(R.id.lineSpacingValue)
        mLineSpacingIncButton = expansionScrollView.findViewById<ImageButton>(R.id.lineSpacingIncrease)?.also { btn ->
            btn.setOnClickListener(this)
            btn.drawable?.let { btn.setImageDrawable(DrawableCompat.wrap(it.mutate())) }
        }
        mLineSpacingDecButton = expansionScrollView.findViewById<ImageButton>(R.id.lineSpacingDecrease)?.also { btn ->
            btn.setOnClickListener(this)
            btn.drawable?.let { btn.setImageDrawable(DrawableCompat.wrap(it.mutate())) }
        }

        mTextAlignView = expansionScrollView.findViewById(R.id.text_align)
        mTextAlignValueView = expansionScrollView.findViewById(R.id.text_align_value)
        mTextAlignStartButton = expansionScrollView.findViewById<ImageButton>(R.id.text_align_start)?.also { btn ->
            btn.setOnClickListener(this)
            btn.drawable?.let { btn.setImageDrawable(DrawableCompat.wrap(it.mutate())) }
        }
        mTextAlignJustifyButton = expansionScrollView.findViewById<ImageButton>(R.id.text_align_justify)?.also { btn ->
            btn.setOnClickListener(this)
            btn.drawable?.let { btn.setImageDrawable(DrawableCompat.wrap(it.mutate())) }
        }

        mBrightnessAutoButton = expansionScrollView.findViewById<ImageButton>(R.id.brightness_auto)?.also { btn ->
            btn.setOnClickListener(this)
            btn.drawable?.let { btn.setImageDrawable(DrawableCompat.wrap(it)) }
        }
        mBrightnessSeekBar = expansionScrollView.findViewById<SeekBar>(R.id.brightness_seek)?.also { seek ->
            seek.setOnSeekBarChangeListener(this)
            seek.thumb?.let { thumb ->
                val wrapped = DrawableCompat.wrap(thumb)
                seek.thumb = wrapped
                DrawableCompat.setTint(wrapped, ContextCompat.getColor(inflater.context, R.color.app_secondary))
            }
        }

        mThemeView = expansionScrollView.findViewById(R.id.theme)
        mThemeListView = expansionScrollView.findViewById<RecyclerView>(R.id.theme_list)?.also { rv ->
            rv.layoutManager = LinearLayoutManager(inflater.context, LinearLayoutManager.HORIZONTAL, false)
            rv.overScrollMode = View.OVER_SCROLL_NEVER
            val adapter = ThemesAdapter(inflater.context)
            mThemesAdapter = adapter
            mThemeManager?.let { tm ->
                adapter.setThemes(tm.themes)
                adapter.setCurrentThemeId(tm.themeId)
            }
            rv.adapter = adapter
        }

        mFontsView = expansionScrollView.findViewById(R.id.font)
        mFontsSpinner = expansionScrollView.findViewById<Spinner>(R.id.font_spinner)?.also { spinner ->
            val adapter = FontsAdapter(inflater.context)
            mFontsAdapter = adapter
            spinner.adapter = adapter
            spinner.onItemSelectedListener = this
        }

        mFlowStyleView = expansionScrollView.findViewById(R.id.flow)
        mFlowAutoButton = expansionScrollView.findViewById<Button>(R.id.flow_auto)?.also { btn ->
            btn.setOnClickListener(this)
            val drawables = btn.compoundDrawables
            if (drawables[1] != null) {
                val wrapped = DrawableCompat.wrap(drawables[1])
                btn.setCompoundDrawables(null, wrapped, null, null)
                DrawableCompat.setTintList(wrapped, AppCompatResources.getColorStateList(inflater.context, R.color.display_settings_control_color_selector))
            }
        }
        mFlowPagedButton = expansionScrollView.findViewById<Button>(R.id.flow_paged)?.also { btn ->
            btn.setOnClickListener(this)
            val drawables = btn.compoundDrawables
            if (drawables[1] != null) {
                val wrapped = DrawableCompat.wrap(drawables[1])
                btn.setCompoundDrawables(null, wrapped, null, null)
                DrawableCompat.setTintList(wrapped, AppCompatResources.getColorStateList(inflater.context, R.color.display_settings_control_color_selector))
            }
        }
        mFlowScrolledButton = expansionScrollView.findViewById<Button>(R.id.flow_scrolled)?.also { btn ->
            btn.setOnClickListener(this)
            val drawables = btn.compoundDrawables
            if (drawables[1] != null) {
                val wrapped = DrawableCompat.wrap(drawables[1])
                btn.setCompoundDrawables(null, wrapped, null, null)
                DrawableCompat.setTintList(wrapped, AppCompatResources.getColorStateList(inflater.context, R.color.display_settings_control_color_selector))
            }
        }

        mEndPadding = expansionScrollView.findViewById(R.id.end_padding)
        mExpandButton = expansionScrollView.findViewById(R.id.expand_more)
        mMoreSection = expansionScrollView.findViewById(R.id.more_section)

        mExpandButton?.setOnClickListener {
            mMoreSection?.visibility = View.VISIBLE
            mExpandButton?.visibility = View.GONE
            expansionScrollView.addOnLayoutChangeListener(object : View.OnLayoutChangeListener {
                override fun onLayoutChange(
                    v: View?,
                    left: Int,
                    top: Int,
                    right: Int,
                    bottom: Int,
                    oldLeft: Int,
                    oldTop: Int,
                    oldRight: Int,
                    oldBottom: Int
                ) {
                    expansionScrollView.removeOnLayoutChangeListener(this)
                    mExpandButton?.let { expansionScrollView.smoothScrollTo(0, it.y.toInt()) }
                }
            })
        }
        expansionScrollView.setExpandButtonAndContainer(mExpandButton, mMoreSection)

        if (savedInstanceState != null) {
            mContentFeatures = savedInstanceState.getInt(STATE_FEATURES)
            mFixedLayout = savedInstanceState.getBoolean(STATE_FIXED_LAYOUT)
            val lang = savedInstanceState.getString(STATE_LANGUAGE)
            mLanguage = lang
            if (lang != null) {
                mFontsAdapter?.setFonts(Fonts.getCompatibleFonts(lang))
                mFontsAdapter?.notifyDataSetChanged()
            }
            if (savedInstanceState.getBoolean(STATE_EXPANDED)) {
                update()
                mMoreSection?.visibility = View.VISIBLE
                mExpandButton?.visibility = View.GONE
            }
        }
        return expansionScrollView
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_FEATURES, mContentFeatures)
        outState.putBoolean(STATE_FIXED_LAYOUT, mFixedLayout)
        outState.putString(STATE_LANGUAGE, mLanguage)
        outState.putBoolean(STATE_EXPANDED, mMoreSection?.visibility == View.VISIBLE)
    }

    override fun onResume() {
        super.onResume()
        update()
        if (mThemesLaunched) {
            val tm = mThemeManager ?: return
            mThemesAdapter?.setThemes(tm.themes)
            mThemesAdapter?.setCurrentThemeId(tm.themeId)
            mThemesAdapter?.notifyDataSetChanged()
            mOnSettingChangedListener?.onThemeChanged()
        }
    }

    fun update() {
        if (!isAdded) return
        val prefs = mPrefs ?: return
        mFixedLayoutNoteView?.visibility = if (mFixedLayout) View.VISIBLE else View.GONE
        mTextSizeView?.let { setVisibilityForFeature(it, 1) }
        mMarginView?.let { setVisibilityForFeature(it, 2) }
        mLineSpacingView?.let { setVisibilityForFeature(it, 8) }
        mFontsView?.let { setVisibilityForFeature(it, 4) }
        mTextAlignView?.let { setVisibilityForFeature(it, 16) }

        val textSize = prefs.getInt("textSize", 100)
        mTextSizeDecButton?.isEnabled = textSize > 80
        mTextSizeIncButton?.isEnabled = textSize < TEXT_SIZE_MAX
        mTextSizeValueView?.text = getString(R.string.display_settings_value_percentage, textSize)

        val margin = prefs.getInt("margin", mDefaultMargin)
        mMarginDecButton?.isEnabled = margin > 0
        mMarginIncButton?.isEnabled = margin < 10
        mMarginValueView?.text = getString(R.string.display_settings_value_percentage, margin)

        val lineSpacing = prefs.getFloat("line_spacing", 1.5f)
        mLineSpacingDecButton?.isEnabled = lineSpacing > LINE_SPACING_MIN
        mLineSpacingIncButton?.isEnabled = lineSpacing < LINE_SPACING_MAX
        mLineSpacingValueView?.text = String.format(Locale.getDefault(), "%.1f", lineSpacing)

        mFlowStyleView?.visibility = if (mFixedLayout) View.GONE else View.VISIBLE
        updateFlowButtons()
        updateBrightnessAuto()
        updateBrightnessBar()
        updateTextAlign()
        updateExpandButton()
    }

    fun onProStateChanged() {
        mThemesAdapter?.notifyDataSetChanged()
    }

    private fun updateFlowButtons() {
        if (!isAdded) return
        val pageFlow = mPrefs?.getString("page_flow", AppThemeManager.VALUE_AUTO)
        mFlowAutoButton?.isActivated = AppThemeManager.VALUE_AUTO == pageFlow
        mFlowPagedButton?.isActivated = "paged" == pageFlow
        mFlowScrolledButton?.isActivated = "scrolled" == pageFlow
    }

    fun updateBrightnessAuto() {
        if (!isAdded) return
        val auto = mPrefs?.getBoolean("brightness_auto", true) ?: true
        mBrightnessAutoButton?.isActivated = auto
        val alpha = if (auto) 128 else 255
        mBrightnessSeekBar?.thumb?.alpha = alpha
        mBrightnessSeekBar?.progressDrawable?.alpha = alpha
    }

    fun updateBrightnessBar() {
        val brightness = mPrefs?.getFloat("brightness", 0.5f) ?: 0.5f
        mBrightnessSeekBar?.progress = (brightness * 100.0f).roundToInt()
    }

    private fun updateTextAlign() {
        val align = mPrefs?.getInt("text_align", 0) ?: 0
        val textRes = when (align) {
            1 -> R.string.display_settings_text_align_start
            2 -> R.string.display_settings_text_align_justify
            else -> R.string.display_settings_text_align_default
        }
        mTextAlignValueView?.setText(textRes)
        mTextAlignStartButton?.isActivated = align == 1
        mTextAlignJustifyButton?.isActivated = align == 2
    }

    private fun updateExpandButton() {
        val moreSection = mMoreSection ?: return
        if (moreSection.visibility == View.VISIBLE) return
        var hasVisibleChild = false
        for (i in 0 until moreSection.childCount) {
            if (moreSection.getChildAt(i).visibility == View.VISIBLE) {
                hasVisibleChild = true
                break
            }
        }
        mExpandButton?.visibility = if (hasVisibleChild) View.VISIBLE else View.GONE
        mEndPadding?.visibility = if (hasVisibleChild) View.GONE else View.INVISIBLE
    }

    fun setOnSettingChangedListener(listener: OnSettingChangedListener?) {
        mOnSettingChangedListener = listener
    }

    fun setFixedLayout(fixed: Boolean) {
        mFixedLayout = fixed
        update()
    }

    fun setFeatures(features: Int) {
        mContentFeatures = features
        update()
    }

    fun setLanguage(lang: String?) {
        mLanguage = lang
        if (lang != null) {
            mFontsAdapter?.setFonts(Fonts.getCompatibleFonts(lang))
            mFontsAdapter?.notifyDataSetChanged()
        }
    }

    fun setCurrentFont(font: Font?) {
        mFontsSpinner?.onItemSelectedListener = null
        val position = if (font != null && mFontsAdapter != null) mFontsAdapter!!.indexOf(font) + 1 else 0
        mFontsSpinner?.setSelection(position, false)
        mFontsSpinner?.onItemSelectedListener = this
    }

    private fun setVisibilityForFeature(view: View, featureMask: Int) {
        view.visibility = if (!mFixedLayout && (featureMask and mContentFeatures) > 0) View.VISIBLE else View.GONE
    }

    override fun onClick(v: View) {
        val prefs = mPrefs ?: return
        if (v == mTextSizeIncButton || v == mTextSizeDecButton) {
            val delta = if (v == mTextSizeIncButton) 10 else -10
            val newSize = (prefs.getInt("textSize", 100) + delta).coerceIn(80, TEXT_SIZE_MAX)
            prefs.edit().putInt("textSize", newSize).apply()
            mTextSizeDecButton?.isEnabled = newSize > 80
            mTextSizeIncButton?.isEnabled = newSize < TEXT_SIZE_MAX
            mTextSizeValueView?.text = getString(R.string.display_settings_value_percentage, newSize)
            mOnSettingChangedListener?.onTextSizeChanged(newSize)
            return
        }
        if (v == mMarginIncButton || v == mMarginDecButton) {
            val delta = if (v == mMarginIncButton) 1 else -1
            val newMargin = (prefs.getInt("margin", mDefaultMargin) + delta).coerceIn(0, 10)
            prefs.edit().putInt("margin", newMargin).apply()
            mMarginDecButton?.isEnabled = newMargin > 0
            mMarginIncButton?.isEnabled = newMargin < 10
            mMarginValueView?.text = getString(R.string.display_settings_value_percentage, newMargin)
            mOnSettingChangedListener?.onMarginChanged(newMargin)
            return
        }
        if (v == mLineSpacingIncButton || v == mLineSpacingDecButton) {
            val delta = if (v == mLineSpacingIncButton) 0.1f else -0.1f
            val newSpacing = (prefs.getFloat("line_spacing", 1.5f) + delta).coerceIn(LINE_SPACING_MIN, LINE_SPACING_MAX)
            prefs.edit().putFloat("line_spacing", newSpacing).apply()
            mLineSpacingDecButton?.isEnabled = newSpacing > LINE_SPACING_MIN
            mLineSpacingIncButton?.isEnabled = newSpacing < LINE_SPACING_MAX
            mLineSpacingValueView?.text = String.format(Locale.getDefault(), "%.1f", newSpacing)
            mOnSettingChangedListener?.onLineSpacingChanged(newSpacing)
            return
        }
        if (v == mTextAlignStartButton || v == mTextAlignJustifyButton) {
            val currentAlign = prefs.getInt("text_align", 0)
            val newAlign = when {
                v == mTextAlignStartButton && currentAlign == 1 -> 0
                v == mTextAlignJustifyButton && currentAlign == 2 -> 0
                v == mTextAlignStartButton -> 1
                v == mTextAlignJustifyButton -> 2
                else -> currentAlign
            }
            prefs.edit().putInt("text_align", newAlign).apply()
            updateTextAlign()
            mOnSettingChangedListener?.onTextAlignChanged(newAlign)
            return
        }
        if (v == mFlowAutoButton || v == mFlowPagedButton || v == mFlowScrolledButton) {
            val currentFlow = prefs.getString("page_flow", AppThemeManager.VALUE_AUTO)
            if (AppThemeManager.VALUE_AUTO == currentFlow && v == mFlowAutoButton) return
            if ("paged" == currentFlow && v == mFlowPagedButton) return
            if ("scrolled" == currentFlow && v == mFlowScrolledButton) return

            val newFlow = when (v) {
                mFlowPagedButton -> "paged"
                mFlowScrolledButton -> "scrolled"
                else -> AppThemeManager.VALUE_AUTO
            }
            prefs.edit().putString("page_flow", newFlow).apply()
            updateFlowButtons()
            mOnSettingChangedListener?.onFlowStyleChanged(newFlow)
            return
        }
        if (v == mBrightnessAutoButton) {
            val newAuto = !prefs.getBoolean("brightness_auto", true)
            saveAutoBrightness(newAuto)
            updateBrightnessAuto()
            mOnSettingChangedListener?.onBrightnessChanged()
        }
    }

    private fun saveBrightnessValue(brightness: Float) {
        mPrefs?.edit()?.putFloat("brightness", brightness)?.apply()
    }

    private fun saveAutoBrightness(auto: Boolean) {
        mPrefs?.edit()?.putBoolean("brightness_auto", auto)?.apply()
    }

    override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
        if (fromUser) {
            val brightness = progress / 100.0f
            mOnSettingChangedListener?.onBrightnessPreview(brightness)
            if (mPrefs?.getBoolean("brightness_auto", true) == true) {
                saveAutoBrightness(false)
                updateBrightnessAuto()
            }
        }
    }

    override fun onStopTrackingTouch(seekBar: SeekBar) {
        saveBrightnessValue(seekBar.progress / 100.0f)
    }

    fun onThemeClick(id: Long) {
        mThemeManager?.setTheme(id)
        mOnSettingChangedListener?.onThemeChanged()
        mThemesAdapter?.setCurrentThemeId(id)
        mThemesAdapter?.notifyDataSetChanged()
    }

    fun onMoreThemesClick() {
        val context = context ?: return
        if (!ProManager.isUnlocked(context)) {
            AlertDialog.Builder(context)
                .setMessage(R.string.display_settings_theme_more_upgrade_required_message)
                .setNegativeButton(R.string.display_settings_theme_more_upgrade_required_cancel, null as DialogInterface.OnClickListener?)
                .setPositiveButton(R.string.display_settings_theme_more_upgrade_required_upgrade) { _, _ ->
                    startActivity(ProManager.getUpgradeIntent(ThemesTable.TABLE_NAME))
                }
                .show()
            return
        }
        val intent = Intent(context, ThemesActivity::class.java)
        val themeId = mThemeManager?.themeId ?: 0L
        if (themeId > 0) {
            intent.putExtra(ThemesActivity.EXTRA_THEME_ID, themeId)
        }
        startActivity(intent)
        mThemesLaunched = true
    }

    override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
        val font = mFontsAdapter?.getItem(position) as? Font
        mOnSettingChangedListener?.onFontChanged(font)
        mPrefs?.edit()?.putString("font", font?.name)?.apply()
    }

    inner class ThemesAdapter(private val mContext: Context) : RecyclerView.Adapter<ThemesAdapter.ViewHolder>() {

        private var mCurrentThemeId: Long = 0L
        private var mThemes: List<Theme> = ArrayList()

        init {
            setHasStableIds(true)
        }

        fun setThemes(list: List<Theme>) {
            mThemes = list
        }

        fun setCurrentThemeId(id: Long) {
            mCurrentThemeId = id
        }

        override fun getItemCount(): Int = mThemes.size + 2

        override fun getItemId(position: Int): Long {
            if (position <= 0 || position > mThemes.size) {
                return 0L
            }
            return mThemes[position - 1].id
        }

        override fun getItemViewType(position: Int): Int {
            return if (position <= mThemes.size) TYPE_THEME else TYPE_MENU
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val layoutRes = if (viewType == TYPE_THEME) R.layout.display_theme_list_item else R.layout.display_theme_list_item_menu
            return ViewHolder(LayoutInflater.from(mContext).inflate(layoutRes, parent, false))
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            if (getItemViewType(position) == TYPE_MENU) {
                return
            }
            val theme = if (position > 0) mThemes[position - 1] else null
            val themeId = theme?.id ?: 0L
            var tintColor = ViewCompat.MEASURED_STATE_MASK
            val bgColor = if (theme != null) (theme.backgroundColor or ViewCompat.MEASURED_STATE_MASK) else -1
            val drawable = ContextCompat.getDrawable(mContext, R.drawable.display_theme_circle)?.mutate() as? GradientDrawable
            if (drawable != null) {
                drawable.setColor(bgColor)
                drawable.setStroke(
                    Utils.dpToPx(mContext, 1),
                    ColorUtils.compositeColors(ContextCompat.getColor(mContext, R.color.color_circle_stroke_overlay), bgColor)
                )
                holder.icon?.setImageDrawable(drawable)
            }
            holder.icon?.contentDescription = theme?.name ?: mContext.getString(R.string.display_settings_theme_none)
            holder.checked?.visibility = if (themeId == mCurrentThemeId) View.VISIBLE else View.GONE
            val isLight = ColorUtils.calculateLuminance(bgColor) > 0.5
            if (!isLight) {
                tintColor = -1
            }
            holder.checked?.drawable?.let { DrawableCompat.setTint(it, tintColor) }
        }

        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val checked: ImageView? = view.findViewById(R.id.checked)
            val icon: ImageView? = view.findViewById(R.id.icon)

            init {
                if (icon == null) {
                    view.setOnClickListener {
                        onMoreThemesClick()
                    }
                } else {
                    checked?.let { it.setImageDrawable(DrawableCompat.wrap(it.drawable.mutate())) }
                    view.setOnClickListener {
                        onThemeClick(itemId)
                    }
                }
            }
        }
    }

    companion object {
        private const val LINE_SPACING_MAX = 2.0f
        private const val LINE_SPACING_MIN = 1.3f
        private const val MARGIN_MAX = 10
        private const val MARGIN_MIN = 0
        private const val STATE_EXPANDED = "expanded"
        private const val STATE_FEATURES = "features"
        private const val STATE_FIXED_LAYOUT = "fixed_layout"
        private const val STATE_LANGUAGE = "language"
        private const val TEXT_SIZE_MAX = 260
        private const val TEXT_SIZE_MIN = 80
        private const val TYPE_MENU = 1
        private const val TYPE_THEME = 0
    }
}
