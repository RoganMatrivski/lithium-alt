package id.my.rgmtrv.lithium_alt;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import androidx.preference.PreferenceManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.SpinnerAdapter;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import id.my.rgmtrv.lithium_alt.db.ThemesTable;
import id.my.rgmtrv.lithium_alt.fonts.Font;
import id.my.rgmtrv.lithium_alt.fonts.Fonts;
import id.my.rgmtrv.lithium_alt.fonts.FontsAdapter;
import id.my.rgmtrv.lithium_alt.model.ProManager;
import id.my.rgmtrv.lithium_alt.themes.AppThemeManager;
import id.my.rgmtrv.lithium_alt.themes.Theme;
import id.my.rgmtrv.lithium_alt.themes.ThemeManager;
import id.my.rgmtrv.lithium_alt.themes.ThemesActivity;
import id.my.rgmtrv.lithium_alt.util.Utils;
import id.my.rgmtrv.lithium_alt.widget.ExpansionScrollView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DisplaySettingsFragment extends Fragment implements View.OnClickListener, SeekBar.OnSeekBarChangeListener, AdapterView.OnItemSelectedListener {
    private static final float LINE_SPACING_MAX = 2.0f;
    private static final float LINE_SPACING_MIN = 1.3f;
    private static final int MARGIN_MAX = 10;
    private static final int MARGIN_MIN = 0;
    private static final String STATE_EXPANDED = "expanded";
    private static final String STATE_FEATURES = "features";
    private static final String STATE_FIXED_LAYOUT = "fixed_layout";
    private static final String STATE_LANGUAGE = "language";
    private static final int TEXT_SIZE_MAX = 260;
    private static final int TEXT_SIZE_MIN = 80;
    private ImageButton mBrightnessAutoButton;
    private SeekBar mBrightnessSeekBar;
    private int mContentFeatures;
    private int mDefaultMargin;
    private View mEndPadding;
    private ImageButton mExpandButton;
    private boolean mFixedLayout;
    private View mFixedLayoutNoteView;
    private Button mFlowAutoButton;
    private Button mFlowPagedButton;
    private Button mFlowScrolledButton;
    private View mFlowStyleView;
    private FontsAdapter mFontsAdapter;
    private Spinner mFontsSpinner;
    private View mFontsView;
    private String mLanguage;
    private ImageButton mLineSpacingDecButton;
    private ImageButton mLineSpacingIncButton;
    private TextView mLineSpacingValueView;
    private View mLineSpacingView;
    private ImageButton mMarginDecButton;
    private ImageButton mMarginIncButton;
    private TextView mMarginValueView;
    private View mMarginView;
    private ViewGroup mMoreSection;
    private OnSettingChangedListener mOnSettingChangedListener;
    private SharedPreferences mPrefs;
    private ImageButton mTextAlignJustifyButton;
    private ImageButton mTextAlignStartButton;
    private TextView mTextAlignValueView;
    private View mTextAlignView;
    private ImageButton mTextSizeDecButton;
    private ImageButton mTextSizeIncButton;
    private TextView mTextSizeValueView;
    private View mTextSizeView;
    private RecyclerView mThemeListView;
    private ThemeManager mThemeManager;
    private View mThemeView;
    private ThemesAdapter mThemesAdapter;
    private boolean mThemesLaunched;

    public interface OnSettingChangedListener {
        void onBrightnessChanged();

        void onBrightnessPreview(float f);

        void onFlowStyleChanged(String str);

        void onFontChanged(Font font);

        void onLineSpacingChanged(float f);

        void onMarginChanged(int i);

        void onTextAlignChanged(int i);

        void onTextSizeChanged(int i);

        void onThemeChanged();
    }

    @Override // android.widget.AdapterView.OnItemSelectedListener
    public void onNothingSelected(AdapterView<?> adapterView) {
    }

    @Override // android.widget.SeekBar.OnSeekBarChangeListener
    public void onStartTrackingTouch(SeekBar seekBar) {
    }

    @Override // androidx.fragment.app.Fragment
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.mPrefs = PreferenceManager.getDefaultSharedPreferences(getActivity());
        this.mDefaultMargin = getResources().getInteger(R.integer.default_margin_pc);
        this.mThemeManager = ThemeManager.getInstance(getActivity());
    }

    @Override // androidx.fragment.app.Fragment
    public View onCreateView(LayoutInflater layoutInflater, ViewGroup viewGroup, Bundle bundle) {
        final ExpansionScrollView expansionScrollView = (ExpansionScrollView) layoutInflater.inflate(R.layout.fragment_display_settings, viewGroup, false);
        this.mFixedLayoutNoteView = expansionScrollView.findViewById(R.id.fixedLayoutNote);
        this.mTextSizeView = expansionScrollView.findViewById(R.id.text_size);
        this.mTextSizeValueView = (TextView) expansionScrollView.findViewById(R.id.textSizeValue);
        ImageButton imageButton = (ImageButton) expansionScrollView.findViewById(R.id.textSizeIncrease);
        this.mTextSizeIncButton = imageButton;
        imageButton.setOnClickListener(this);
        ImageButton imageButton2 = this.mTextSizeIncButton;
        imageButton2.setImageDrawable(DrawableCompat.wrap(imageButton2.getDrawable().mutate()));
        ImageButton imageButton3 = (ImageButton) expansionScrollView.findViewById(R.id.textSizeDecrease);
        this.mTextSizeDecButton = imageButton3;
        imageButton3.setOnClickListener(this);
        ImageButton imageButton4 = this.mTextSizeDecButton;
        imageButton4.setImageDrawable(DrawableCompat.wrap(imageButton4.getDrawable().mutate()));
        this.mMarginView = expansionScrollView.findViewById(R.id.margin);
        this.mMarginValueView = (TextView) expansionScrollView.findViewById(R.id.marginValue);
        ImageButton imageButton5 = (ImageButton) expansionScrollView.findViewById(R.id.marginIncrease);
        this.mMarginIncButton = imageButton5;
        imageButton5.setOnClickListener(this);
        ImageButton imageButton6 = this.mMarginIncButton;
        imageButton6.setImageDrawable(DrawableCompat.wrap(imageButton6.getDrawable().mutate()));
        ImageButton imageButton7 = (ImageButton) expansionScrollView.findViewById(R.id.marginDecrease);
        this.mMarginDecButton = imageButton7;
        imageButton7.setOnClickListener(this);
        ImageButton imageButton8 = this.mMarginDecButton;
        imageButton8.setImageDrawable(DrawableCompat.wrap(imageButton8.getDrawable().mutate()));
        this.mLineSpacingView = expansionScrollView.findViewById(R.id.line_spacing);
        this.mLineSpacingValueView = (TextView) expansionScrollView.findViewById(R.id.lineSpacingValue);
        ImageButton imageButton9 = (ImageButton) expansionScrollView.findViewById(R.id.lineSpacingIncrease);
        this.mLineSpacingIncButton = imageButton9;
        imageButton9.setOnClickListener(this);
        ImageButton imageButton10 = this.mLineSpacingIncButton;
        imageButton10.setImageDrawable(DrawableCompat.wrap(imageButton10.getDrawable().mutate()));
        ImageButton imageButton11 = (ImageButton) expansionScrollView.findViewById(R.id.lineSpacingDecrease);
        this.mLineSpacingDecButton = imageButton11;
        imageButton11.setOnClickListener(this);
        ImageButton imageButton12 = this.mLineSpacingDecButton;
        imageButton12.setImageDrawable(DrawableCompat.wrap(imageButton12.getDrawable().mutate()));
        this.mTextAlignView = expansionScrollView.findViewById(R.id.text_align);
        this.mTextAlignValueView = (TextView) expansionScrollView.findViewById(R.id.text_align_value);
        ImageButton imageButton13 = (ImageButton) expansionScrollView.findViewById(R.id.text_align_start);
        this.mTextAlignStartButton = imageButton13;
        imageButton13.setOnClickListener(this);
        ImageButton imageButton14 = this.mTextAlignStartButton;
        imageButton14.setImageDrawable(DrawableCompat.wrap(imageButton14.getDrawable().mutate()));
        ImageButton imageButton15 = (ImageButton) expansionScrollView.findViewById(R.id.text_align_justify);
        this.mTextAlignJustifyButton = imageButton15;
        imageButton15.setOnClickListener(this);
        ImageButton imageButton16 = this.mTextAlignJustifyButton;
        imageButton16.setImageDrawable(DrawableCompat.wrap(imageButton16.getDrawable().mutate()));
        ImageButton imageButton17 = (ImageButton) expansionScrollView.findViewById(R.id.brightness_auto);
        this.mBrightnessAutoButton = imageButton17;
        imageButton17.setOnClickListener(this);
        ImageButton imageButton18 = this.mBrightnessAutoButton;
        imageButton18.setImageDrawable(DrawableCompat.wrap(imageButton18.getDrawable()));
        SeekBar seekBar = (SeekBar) expansionScrollView.findViewById(R.id.brightness_seek);
        this.mBrightnessSeekBar = seekBar;
        seekBar.setOnSeekBarChangeListener(this);
        SeekBar seekBar2 = this.mBrightnessSeekBar;
        seekBar2.setThumb(DrawableCompat.wrap(seekBar2.getThumb()));
        DrawableCompat.setTint(this.mBrightnessSeekBar.getThumb(), ContextCompat.getColor(layoutInflater.getContext(), R.color.app_secondary));
        this.mThemeView = expansionScrollView.findViewById(R.id.theme);
        RecyclerView recyclerView = (RecyclerView) expansionScrollView.findViewById(R.id.theme_list);
        this.mThemeListView = recyclerView;
        recyclerView.setLayoutManager(new LinearLayoutManager(layoutInflater.getContext(), 0, false));
        this.mThemeListView.setOverScrollMode(2);
        ThemesAdapter themesAdapter = new ThemesAdapter(layoutInflater.getContext());
        this.mThemesAdapter = themesAdapter;
        themesAdapter.setThemes(this.mThemeManager.getThemes());
        this.mThemesAdapter.setCurrentThemeId(this.mThemeManager.getThemeId());
        this.mThemeListView.setAdapter(this.mThemesAdapter);
        this.mFontsView = expansionScrollView.findViewById(R.id.font);
        this.mFontsSpinner = (Spinner) expansionScrollView.findViewById(R.id.font_spinner);
        FontsAdapter fontsAdapter = new FontsAdapter(layoutInflater.getContext());
        this.mFontsAdapter = fontsAdapter;
        this.mFontsSpinner.setAdapter((SpinnerAdapter) fontsAdapter);
        this.mFontsSpinner.setOnItemSelectedListener(this);
        this.mFlowStyleView = expansionScrollView.findViewById(R.id.flow);
        Button button = (Button) expansionScrollView.findViewById(R.id.flow_auto);
        this.mFlowAutoButton = button;
        button.setOnClickListener(this);
        Button button2 = this.mFlowAutoButton;
        button2.setCompoundDrawables(null, DrawableCompat.wrap(button2.getCompoundDrawables()[1]), null, null);
        DrawableCompat.setTintList(this.mFlowAutoButton.getCompoundDrawables()[1], AppCompatResources.getColorStateList(layoutInflater.getContext(), R.color.display_settings_control_color_selector));
        Button button3 = (Button) expansionScrollView.findViewById(R.id.flow_paged);
        this.mFlowPagedButton = button3;
        button3.setOnClickListener(this);
        Button button4 = this.mFlowPagedButton;
        button4.setCompoundDrawables(null, DrawableCompat.wrap(button4.getCompoundDrawables()[1]), null, null);
        DrawableCompat.setTintList(this.mFlowPagedButton.getCompoundDrawables()[1], AppCompatResources.getColorStateList(layoutInflater.getContext(), R.color.display_settings_control_color_selector));
        Button button5 = (Button) expansionScrollView.findViewById(R.id.flow_scrolled);
        this.mFlowScrolledButton = button5;
        button5.setOnClickListener(this);
        Button button6 = this.mFlowScrolledButton;
        button6.setCompoundDrawables(null, DrawableCompat.wrap(button6.getCompoundDrawables()[1]), null, null);
        DrawableCompat.setTintList(this.mFlowScrolledButton.getCompoundDrawables()[1], AppCompatResources.getColorStateList(layoutInflater.getContext(), R.color.display_settings_control_color_selector));
        this.mEndPadding = expansionScrollView.findViewById(R.id.end_padding);
        this.mExpandButton = (ImageButton) expansionScrollView.findViewById(R.id.expand_more);
        this.mMoreSection = (ViewGroup) expansionScrollView.findViewById(R.id.more_section);
        this.mExpandButton.setOnClickListener(new View.OnClickListener() { 
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                DisplaySettingsFragment.this.mMoreSection.setVisibility(0);
                DisplaySettingsFragment.this.mExpandButton.setVisibility(8);
                expansionScrollView.addOnLayoutChangeListener(new View.OnLayoutChangeListener() { 
                    @Override // android.view.View.OnLayoutChangeListener
                    public void onLayoutChange(View view2, int i, int i2, int i3, int i4, int i5, int i6, int i7, int i8) {
                        expansionScrollView.removeOnLayoutChangeListener(this);
                        expansionScrollView.smoothScrollTo(0, (int) DisplaySettingsFragment.this.mExpandButton.getY());
                    }
                });
            }
        });
        expansionScrollView.setExpandButtonAndContainer(this.mExpandButton, this.mMoreSection);
        if (bundle != null) {
            this.mContentFeatures = bundle.getInt(STATE_FEATURES);
            this.mFixedLayout = bundle.getBoolean(STATE_FIXED_LAYOUT);
            String string = bundle.getString(STATE_LANGUAGE);
            this.mLanguage = string;
            if (string != null) {
                this.mFontsAdapter.setFonts(Fonts.getCompatibleFonts(string));
                this.mFontsAdapter.notifyDataSetChanged();
            }
            if (bundle.getBoolean(STATE_EXPANDED)) {
                update();
                this.mMoreSection.setVisibility(0);
                this.mExpandButton.setVisibility(8);
            }
        }
        return expansionScrollView;
    }

    @Override // androidx.fragment.app.Fragment
    public void onSaveInstanceState(Bundle bundle) {
        super.onSaveInstanceState(bundle);
        bundle.putInt(STATE_FEATURES, this.mContentFeatures);
        bundle.putBoolean(STATE_FIXED_LAYOUT, this.mFixedLayout);
        bundle.putString(STATE_LANGUAGE, this.mLanguage);
        bundle.putBoolean(STATE_EXPANDED, this.mMoreSection.getVisibility() == 0);
    }

    @Override // androidx.fragment.app.Fragment
    public void onResume() {
        super.onResume();
        update();
        if (this.mThemesLaunched) {
            this.mThemesAdapter.setThemes(this.mThemeManager.getThemes());
            this.mThemesAdapter.setCurrentThemeId(this.mThemeManager.getThemeId());
            this.mThemesAdapter.notifyDataSetChanged();
            this.mOnSettingChangedListener.onThemeChanged();
        }
    }

    public void update() {
        if (isAdded()) {
            this.mFixedLayoutNoteView.setVisibility(this.mFixedLayout ? 0 : 8);
            setVisibilityForFeature(this.mTextSizeView, 1);
            setVisibilityForFeature(this.mMarginView, 2);
            setVisibilityForFeature(this.mLineSpacingView, 8);
            setVisibilityForFeature(this.mFontsView, 4);
            setVisibilityForFeature(this.mTextAlignView, 16);
            int i = this.mPrefs.getInt("textSize", 100);
            this.mTextSizeDecButton.setEnabled(i > 80);
            this.mTextSizeIncButton.setEnabled(i < TEXT_SIZE_MAX);
            this.mTextSizeValueView.setText(getString(R.string.display_settings_value_percentage, Integer.valueOf(i)));
            int i2 = this.mPrefs.getInt("margin", this.mDefaultMargin);
            this.mMarginDecButton.setEnabled(i2 > 0);
            this.mMarginIncButton.setEnabled(i2 < 10);
            this.mMarginValueView.setText(getString(R.string.display_settings_value_percentage, Integer.valueOf(i2)));
            float f = this.mPrefs.getFloat("line_spacing", 1.5f);
            this.mLineSpacingDecButton.setEnabled(f > LINE_SPACING_MIN);
            this.mLineSpacingIncButton.setEnabled(f < LINE_SPACING_MAX);
            this.mLineSpacingValueView.setText(String.format(Locale.getDefault(), "%.1f", Float.valueOf(f)));
            this.mFlowStyleView.setVisibility(this.mFixedLayout ? 8 : 0);
            updateFlowButtons();
            updateBrightnessAuto();
            updateBrightnessBar();
            updateTextAlign();
            updateExpandButton();
        }
    }

    public void onProStateChanged() {
        this.mThemesAdapter.notifyDataSetChanged();
    }

    private void updateFlowButtons() {
        if (isAdded()) {
            String string = this.mPrefs.getString("page_flow", AppThemeManager.VALUE_AUTO);
            this.mFlowAutoButton.setActivated(AppThemeManager.VALUE_AUTO.equals(string));
            this.mFlowPagedButton.setActivated("paged".equals(string));
            this.mFlowScrolledButton.setActivated("scrolled".equals(string));
        }
    }

    public void updateBrightnessAuto() {
        if (isAdded()) {
            boolean z = this.mPrefs.getBoolean("brightness_auto", true);
            this.mBrightnessAutoButton.setActivated(z);
            int i = z ? 128 : 255;
            this.mBrightnessSeekBar.getThumb().setAlpha(i);
            this.mBrightnessSeekBar.getProgressDrawable().setAlpha(i);
        }
    }

    public void updateBrightnessBar() {
        this.mBrightnessSeekBar.setProgress(Math.round(this.mPrefs.getFloat("brightness", 0.5f) * 100.0f));
    }

    private void updateTextAlign() {
        int i;
        int i2 = this.mPrefs.getInt("text_align", 0);
        if (i2 != 1) {
            i = i2 != 2 ? R.string.display_settings_text_align_default : R.string.display_settings_text_align_justify;
        } else {
            i = R.string.display_settings_text_align_start;
        }
        this.mTextAlignValueView.setText(i);
        this.mTextAlignStartButton.setActivated(i2 == 1);
        this.mTextAlignJustifyButton.setActivated(i2 == 2);
    }

    private void updateExpandButton() {
        boolean z;
        if (this.mMoreSection.getVisibility() == 0) {
            return;
        }
        int i = 0;
        while (true) {
            if (i >= this.mMoreSection.getChildCount()) {
                z = false;
                break;
            } else {
                if (this.mMoreSection.getChildAt(i).getVisibility() == 0) {
                    z = true;
                    break;
                }
                i++;
            }
        }
        this.mExpandButton.setVisibility(z ? 0 : 8);
        this.mEndPadding.setVisibility(z ? 8 : 4);
    }

    public void setOnSettingChangedListener(OnSettingChangedListener onSettingChangedListener) {
        this.mOnSettingChangedListener = onSettingChangedListener;
    }

    public void setFixedLayout(boolean z) {
        this.mFixedLayout = z;
        update();
    }

    public void setFeatures(int i) {
        this.mContentFeatures = i;
        update();
    }

    public void setLanguage(String str) {
        this.mLanguage = str;
        this.mFontsAdapter.setFonts(Fonts.getCompatibleFonts(str));
        this.mFontsAdapter.notifyDataSetChanged();
    }

    public void setCurrentFont(Font font) {
        this.mFontsSpinner.setOnItemSelectedListener(null);
        this.mFontsSpinner.setSelection(font != null ? this.mFontsAdapter.indexOf(font) + 1 : 0, false);
        this.mFontsSpinner.setOnItemSelectedListener(this);
    }

    private void setVisibilityForFeature(View view, int i) {
        view.setVisibility(!this.mFixedLayout && (i & this.mContentFeatures) > 0 ? 0 : 8);
    }

    @Override // android.view.View.OnClickListener
    public void onClick(View view) {
        ImageButton imageButton;
        int i = 0;
        if (view == this.mTextSizeIncButton || view == this.mTextSizeDecButton) {
            int iMax = Math.max(80, Math.min(this.mPrefs.getInt("textSize", 100) + (view != this.mTextSizeIncButton ? -10 : 10), TEXT_SIZE_MAX));
            this.mPrefs.edit().putInt("textSize", iMax).apply();
            this.mTextSizeDecButton.setEnabled(iMax > 80);
            this.mTextSizeIncButton.setEnabled(iMax < TEXT_SIZE_MAX);
            this.mTextSizeValueView.setText(getString(R.string.display_settings_value_percentage, Integer.valueOf(iMax)));
            this.mOnSettingChangedListener.onTextSizeChanged(iMax);
            return;
        }
        if (view == this.mMarginIncButton || view == this.mMarginDecButton) {
            int iMax2 = Math.max(0, Math.min(this.mPrefs.getInt("margin", this.mDefaultMargin) + (view == this.mMarginIncButton ? 1 : -1), 10));
            this.mPrefs.edit().putInt("margin", iMax2).apply();
            this.mMarginDecButton.setEnabled(iMax2 > 0);
            this.mMarginIncButton.setEnabled(iMax2 < 10);
            this.mMarginValueView.setText(getString(R.string.display_settings_value_percentage, Integer.valueOf(iMax2)));
            this.mOnSettingChangedListener.onMarginChanged(iMax2);
            return;
        }
        if (view == this.mLineSpacingIncButton || view == this.mLineSpacingDecButton) {
            float fMax = Math.max(LINE_SPACING_MIN, Math.min(this.mPrefs.getFloat("line_spacing", 1.5f) + (view == this.mLineSpacingIncButton ? 0.1f : -0.1f), LINE_SPACING_MAX));
            this.mPrefs.edit().putFloat("line_spacing", fMax).apply();
            this.mLineSpacingDecButton.setEnabled(fMax > LINE_SPACING_MIN);
            this.mLineSpacingIncButton.setEnabled(fMax < LINE_SPACING_MAX);
            this.mLineSpacingValueView.setText(String.format(Locale.getDefault(), "%.1f", Float.valueOf(fMax)));
            this.mOnSettingChangedListener.onLineSpacingChanged(fMax);
            return;
        }
        if (view == this.mTextAlignStartButton || view == this.mTextAlignJustifyButton) {
            int i2 = this.mPrefs.getInt("text_align", 0);
            SharedPreferences.Editor editorEdit = this.mPrefs.edit();
            ImageButton imageButton2 = this.mTextAlignStartButton;
            if ((view != imageButton2 || i2 != 1) && (view != (imageButton = this.mTextAlignJustifyButton) || i2 != 2)) {
                if (view == imageButton2) {
                    i = 1;
                } else {
                    i = view == imageButton ? 2 : i2;
                }
            }
            editorEdit.putInt("text_align", i);
            editorEdit.apply();
            updateTextAlign();
            this.mOnSettingChangedListener.onTextAlignChanged(i);
            return;
        }
        if (view == this.mFlowAutoButton || view == this.mFlowPagedButton || view == this.mFlowScrolledButton) {
            SharedPreferences sharedPreferences = this.mPrefs;
            String str = AppThemeManager.VALUE_AUTO;
            String string = sharedPreferences.getString("page_flow", AppThemeManager.VALUE_AUTO);
            if (AppThemeManager.VALUE_AUTO.equals(string) && view == this.mFlowAutoButton) {
                return;
            }
            if ("paged".equals(string) && view == this.mFlowPagedButton) {
                return;
            }
            if ("scrolled".equals(string) && view == this.mFlowScrolledButton) {
                return;
            }
            SharedPreferences.Editor editorEdit2 = this.mPrefs.edit();
            if (view != this.mFlowAutoButton) {
                if (view == this.mFlowPagedButton) {
                    str = "paged";
                } else {
                    str = view == this.mFlowScrolledButton ? "scrolled" : string;
                }
            }
            editorEdit2.putString("page_flow", str);
            editorEdit2.apply();
            updateFlowButtons();
            this.mOnSettingChangedListener.onFlowStyleChanged(str);
            return;
        }
        if (view == this.mBrightnessAutoButton) {
            saveAutoBrightness(!this.mPrefs.getBoolean("brightness_auto", true));
            updateBrightnessAuto();
            this.mOnSettingChangedListener.onBrightnessChanged();
        }
    }

    private void saveBrightnessValue(float f) {
        this.mPrefs.edit().putFloat("brightness", f).apply();
    }

    private void saveAutoBrightness(boolean z) {
        this.mPrefs.edit().putBoolean("brightness_auto", z).apply();
    }

    @Override // android.widget.SeekBar.OnSeekBarChangeListener
    public void onProgressChanged(SeekBar seekBar, int i, boolean z) {
        if (z) {
            this.mOnSettingChangedListener.onBrightnessPreview(i / 100.0f);
            if (this.mPrefs.getBoolean("brightness_auto", true)) {
                saveAutoBrightness(false);
                updateBrightnessAuto();
            }
        }
    }

    @Override // android.widget.SeekBar.OnSeekBarChangeListener
    public void onStopTrackingTouch(SeekBar seekBar) {
        saveBrightnessValue(seekBar.getProgress() / 100.0f);
    }

    public void onThemeClick(long j) {
        this.mThemeManager.setTheme(j);
        this.mOnSettingChangedListener.onThemeChanged();
        this.mThemesAdapter.setCurrentThemeId(j);
        this.mThemesAdapter.notifyDataSetChanged();
    }

    public void onMoreThemesClick() {
        Context context = getContext();
        if (!ProManager.isUnlocked(context)) {
            new AlertDialog.Builder(context).setMessage(R.string.display_settings_theme_more_upgrade_required_message).setNegativeButton(R.string.display_settings_theme_more_upgrade_required_cancel, (DialogInterface.OnClickListener) null).setPositiveButton(R.string.display_settings_theme_more_upgrade_required_upgrade, new DialogInterface.OnClickListener() { 
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    lambda$onMoreThemesClick$0$DisplaySettingsFragment(dialogInterface, i);
                }
            }).show();
            return;
        }
        Intent intent = new Intent(context, (Class<?>) ThemesActivity.class);
        long themeId = this.mThemeManager.getThemeId();
        if (themeId > 0) {
            intent.putExtra(ThemesActivity.EXTRA_THEME_ID, themeId);
        }
        startActivity(intent);
        this.mThemesLaunched = true;
    }

    public  void lambda$onMoreThemesClick$0$DisplaySettingsFragment(DialogInterface dialogInterface, int i) {
        startActivity(ProManager.getUpgradeIntent(ThemesTable.TABLE_NAME));
    }

    @Override // android.widget.AdapterView.OnItemSelectedListener
    public void onItemSelected(AdapterView<?> adapterView, View view, int i, long j) {
        Font font = (Font) this.mFontsAdapter.getItem(i);
        this.mOnSettingChangedListener.onFontChanged(font);
        this.mPrefs.edit().putString("font", font != null ? font.name : null).apply();
    }

    public class ThemesAdapter extends RecyclerView.Adapter<DisplaySettingsFragment.ThemesAdapter.ViewHolder> {
        private static final int TYPE_MENU = 1;
        private static final int TYPE_THEME = 0;
        private Context mContext;
        private long mCurrentThemeId;
        private List<Theme> mThemes = new ArrayList();

        public ThemesAdapter(Context context) {
            this.mContext = context;
            setHasStableIds(true);
        }

        public void setThemes(List<Theme> list) {
            this.mThemes = list;
        }

        public void setCurrentThemeId(long j) {
            this.mCurrentThemeId = j;
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public int getItemCount() {
            return this.mThemes.size() + 2;
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public long getItemId(int i) {
            if (i <= 0 || i > this.mThemes.size()) {
                return 0L;
            }
            return this.mThemes.get(i - 1).id;
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public int getItemViewType(int i) {
            return i <= this.mThemes.size() ? 0 : 1;
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public ViewHolder onCreateViewHolder(ViewGroup viewGroup, int i) {
            return new ViewHolder(LayoutInflater.from(this.mContext).inflate(i == 0 ? R.layout.display_theme_list_item : R.layout.display_theme_list_item_menu, viewGroup, false));
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public void onBindViewHolder(ViewHolder viewHolder, int i) {
            if (getItemViewType(i) == 1) {
                return;
            }
            Theme theme = i > 0 ? this.mThemes.get(i - 1) : null;
            long j = theme != null ? theme.id : 0L;
            int i2 = ViewCompat.MEASURED_STATE_MASK;
            int i3 = theme != null ? theme.backgroundColor | ViewCompat.MEASURED_STATE_MASK : -1;
            GradientDrawable gradientDrawable = (GradientDrawable) ContextCompat.getDrawable(this.mContext, R.drawable.display_theme_circle).mutate();
            gradientDrawable.setColor(i3);
            gradientDrawable.setStroke(Utils.dpToPx(this.mContext, 1), ColorUtils.compositeColors(ContextCompat.getColor(this.mContext, R.color.color_circle_stroke_overlay), i3));
            viewHolder.icon.setImageDrawable(gradientDrawable);
            viewHolder.icon.setContentDescription(theme != null ? theme.name : this.mContext.getString(R.string.display_settings_theme_none));
            viewHolder.checked.setVisibility(j == this.mCurrentThemeId ? 0 : 8);
            boolean z = ColorUtils.calculateLuminance(i3) > 0.5d;
            Drawable drawable = viewHolder.checked.getDrawable();
            if (!z) {
                i2 = -1;
            }
            DrawableCompat.setTint(drawable, i2);
        }

        protected class ViewHolder extends RecyclerView.ViewHolder {
            ImageView checked;
            ImageView icon;

            public ViewHolder(View view) {
                super(view);
                ImageView imageView = (ImageView) view.findViewById(R.id.icon);
                this.icon = imageView;
                if (imageView == null) {
                    view.setOnClickListener(new View.OnClickListener() { 
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view2) {
                            lambda$new$0$DisplaySettingsFragment$ThemesAdapter$ViewHolder(view2);
                        }
                    });
                    return;
                }
                ImageView imageView2 = (ImageView) view.findViewById(R.id.checked);
                this.checked = imageView2;
                imageView2.setImageDrawable(DrawableCompat.wrap(imageView2.getDrawable().mutate()));
                view.setOnClickListener(new View.OnClickListener() { 
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view2) {
                        lambda$new$1$DisplaySettingsFragment$ThemesAdapter$ViewHolder(view2);
                    }
                });
            }

            public  void lambda$new$0$DisplaySettingsFragment$ThemesAdapter$ViewHolder(View view) {
                DisplaySettingsFragment.this.onMoreThemesClick();
            }

            public  void lambda$new$1$DisplaySettingsFragment$ThemesAdapter$ViewHolder(View view) {
                DisplaySettingsFragment.this.onThemeClick(getItemId());
            }
        }
    }
}
