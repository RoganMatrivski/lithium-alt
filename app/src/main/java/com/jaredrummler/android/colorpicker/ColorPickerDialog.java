package com.jaredrummler.android.colorpicker;

import id.my.rgmtrv.lithium_alt.R;

import android.content.Context;
import android.content.DialogInterface;
import android.content.res.TypedArray;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentActivity;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.ViewCompat;
import java.util.Arrays;
import java.util.Locale;


public class ColorPickerDialog extends DialogFragment implements View.OnTouchListener, ColorPickerView.OnColorChangedListener, TextWatcher {
    static final int ALPHA_THRESHOLD = 165;
    private static final String ARG_ALLOW_CUSTOM = "allowCustom";
    private static final String ARG_ALLOW_PRESETS = "allowPresets";
    private static final String ARG_ALPHA = "alpha";
    private static final String ARG_COLOR = "color";
    private static final String ARG_COLOR_SHAPE = "colorShape";
    private static final String ARG_CUSTOM_BUTTON_TEXT = "customButtonText";
    private static final String ARG_DIALOG_TITLE = "dialogTitle";
    private static final String ARG_ID = "id";
    private static final String ARG_PRESETS = "presets";
    private static final String ARG_PRESETS_BUTTON_TEXT = "presetsButtonText";
    private static final String ARG_SELECTED_BUTTON_TEXT = "selectedButtonText";
    private static final String ARG_SHOW_COLOR_SHADES = "showColorShades";
    private static final String ARG_TYPE = "dialogType";
    public static final int[] MATERIAL_COLORS = {-769226, -1499549, -54125, -6543440, -10011977, -12627531, -14575885, -16537100, -16728876, -16738680, -11751600, -7617718, -3285959, -5317, -16121, -26624, -8825528, -10453621, -6381922};
    public static final int TYPE_CUSTOM = 0;
    public static final int TYPE_PRESETS = 1;
    ColorPaletteAdapter adapter;
    int color;
    ColorPickerView colorPicker;
    ColorPickerDialogListener colorPickerDialogListener;
    int colorShape;
    private int customButtonStringRes;
    int dialogId;
    int dialogType;
    private boolean fromEditText;
    EditText hexEditText;
    ColorPanelView newColorPanel;
    int[] presets;
    private int presetsButtonStringRes;
    FrameLayout rootView;
    LinearLayout shadesLayout;
    boolean showAlphaSlider;
    boolean showColorShades;
    TextView transparencyPercText;
    SeekBar transparencySeekBar;

    
    public @interface DialogType {
    }

    @Override // android.text.TextWatcher
    public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
    }

    @Override // android.text.TextWatcher
    public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
    }

    public static Builder newBuilder() {
        return new Builder();
    }

    
    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
        if (this.colorPickerDialogListener == null && (context instanceof ColorPickerDialogListener)) {
            this.colorPickerDialogListener = (ColorPickerDialogListener) context;
        }
    }

    @Override
    public android.app.Dialog onCreateDialog(Bundle bundle) {
        int i;
        this.dialogId = getArguments().getInt(ARG_ID);
        this.showAlphaSlider = getArguments().getBoolean(ARG_ALPHA);
        this.showColorShades = getArguments().getBoolean(ARG_SHOW_COLOR_SHADES);
        this.colorShape = getArguments().getInt(ARG_COLOR_SHAPE);
        if (bundle == null) {
            this.color = getArguments().getInt("color");
            this.dialogType = getArguments().getInt(ARG_TYPE);
        } else {
            this.color = bundle.getInt("color");
            this.dialogType = bundle.getInt(ARG_TYPE);
        }
        FrameLayout frameLayout = new FrameLayout(getActivity());
        this.rootView = frameLayout;
        int i2 = this.dialogType;
        if (i2 == 0) {
            frameLayout.addView(createPickerView());
        } else if (i2 == 1) {
            frameLayout.addView(createPresetsView());
        }
        int i3 = getArguments().getInt(ARG_SELECTED_BUTTON_TEXT);
        if (i3 == 0) {
            i3 = R.string.cpv_select;
        }
        AlertDialog.Builder positiveButton = new AlertDialog.Builder(getActivity()).setView(this.rootView).setPositiveButton(i3, new DialogInterface.OnClickListener() { 
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i4) {
                ColorPickerDialog.this.colorPickerDialogListener.onColorSelected(ColorPickerDialog.this.dialogId, ColorPickerDialog.this.color);
            }
        });
        int i4 = getArguments().getInt(ARG_DIALOG_TITLE);
        if (i4 != 0) {
            positiveButton.setTitle(i4);
        }
        this.presetsButtonStringRes = getArguments().getInt(ARG_PRESETS_BUTTON_TEXT);
        this.customButtonStringRes = getArguments().getInt(ARG_CUSTOM_BUTTON_TEXT);
        if (this.dialogType == 0 && getArguments().getBoolean(ARG_ALLOW_PRESETS)) {
            i = this.presetsButtonStringRes;
            if (i == 0) {
                i = R.string.cpv_presets;
            }
        } else if (this.dialogType == 1 && getArguments().getBoolean(ARG_ALLOW_CUSTOM)) {
            i = this.customButtonStringRes;
            if (i == 0) {
                i = R.string.cpv_custom;
            }
        } else {
            i = 0;
        }
        if (i != 0) {
            positiveButton.setNeutralButton(i, (DialogInterface.OnClickListener) null);
        }
        return positiveButton.create();
    }

    @Override // android.app.DialogFragment, android.app.Fragment
    public void onStart() {
        super.onStart();
        AlertDialog alertDialog = (AlertDialog) getDialog();
        alertDialog.getWindow().clearFlags(131080);
        alertDialog.getWindow().setSoftInputMode(4);
        Button button = alertDialog.getButton(-3);
        if (button != null) {
            button.setOnClickListener(new View.OnClickListener() { 
                @Override // android.view.View.OnClickListener
                public void onClick(View view) {
                    ColorPickerDialog.this.rootView.removeAllViews();
                    int i = ColorPickerDialog.this.dialogType;
                    if (i == 0) {
                        ColorPickerDialog.this.dialogType = 1;
                        ((Button) view).setText(ColorPickerDialog.this.customButtonStringRes != 0 ? ColorPickerDialog.this.customButtonStringRes : R.string.cpv_custom);
                        ColorPickerDialog.this.rootView.addView(ColorPickerDialog.this.createPresetsView());
                    } else {
                        if (i != 1) {
                            return;
                        }
                        ColorPickerDialog.this.dialogType = 0;
                        ((Button) view).setText(ColorPickerDialog.this.presetsButtonStringRes != 0 ? ColorPickerDialog.this.presetsButtonStringRes : R.string.cpv_presets);
                        ColorPickerDialog.this.rootView.addView(ColorPickerDialog.this.createPickerView());
                    }
                }
            });
        }
    }

    @Override // android.app.DialogFragment, android.content.DialogInterface.OnDismissListener
    public void onDismiss(DialogInterface dialogInterface) {
        super.onDismiss(dialogInterface);
        this.colorPickerDialogListener.onDialogDismissed(this.dialogId);
    }

    @Override // android.app.DialogFragment, android.app.Fragment
    public void onSaveInstanceState(Bundle bundle) {
        bundle.putInt("color", this.color);
        bundle.putInt(ARG_TYPE, this.dialogType);
        super.onSaveInstanceState(bundle);
    }

    public void setColorPickerDialogListener(ColorPickerDialogListener colorPickerDialogListener) {
        this.colorPickerDialogListener = colorPickerDialogListener;
    }

    View createPickerView() {
        View viewInflate = View.inflate(getActivity(), R.layout.cpv_dialog_color_picker, null);
        this.colorPicker = (ColorPickerView) viewInflate.findViewById(R.id.cpv_color_picker_view);
        ColorPanelView colorPanelView = (ColorPanelView) viewInflate.findViewById(R.id.cpv_color_panel_old);
        this.newColorPanel = (ColorPanelView) viewInflate.findViewById(R.id.cpv_color_panel_new);
        ImageView imageView = (ImageView) viewInflate.findViewById(R.id.cpv_arrow_right);
        this.hexEditText = (EditText) viewInflate.findViewById(R.id.cpv_hex);
        try {
            TypedArray typedArrayObtainStyledAttributes = getActivity().obtainStyledAttributes(new TypedValue().data, new int[]{android.R.attr.textColorPrimary});
            int color = typedArrayObtainStyledAttributes.getColor(0, ViewCompat.MEASURED_STATE_MASK);
            typedArrayObtainStyledAttributes.recycle();
            imageView.setColorFilter(color);
        } catch (Exception unused) {
        }
        this.colorPicker.setAlphaSliderVisible(this.showAlphaSlider);
        colorPanelView.setColor(getArguments().getInt("color"));
        this.colorPicker.setColor(this.color, true);
        this.newColorPanel.setColor(this.color);
        setHex(this.color);
        if (!this.showAlphaSlider) {
            this.hexEditText.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
        }
        this.newColorPanel.setOnClickListener(new View.OnClickListener() { 
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                if (ColorPickerDialog.this.newColorPanel.getColor() == ColorPickerDialog.this.color) {
                    ColorPickerDialog.this.colorPickerDialogListener.onColorSelected(ColorPickerDialog.this.dialogId, ColorPickerDialog.this.color);
                    ColorPickerDialog.this.dismiss();
                }
            }
        });
        viewInflate.setOnTouchListener(this);
        this.colorPicker.setOnColorChangedListener(this);
        this.hexEditText.addTextChangedListener(this);
        this.hexEditText.setOnFocusChangeListener(new View.OnFocusChangeListener() { 
            @Override // android.view.View.OnFocusChangeListener
            public void onFocusChange(View view, boolean z) {
                if (z) {
                    ((InputMethodManager) ColorPickerDialog.this.getActivity().getSystemService("input_method")).showSoftInput(ColorPickerDialog.this.hexEditText, 1);
                }
            }
        });
        return viewInflate;
    }

    @Override // android.view.View.OnTouchListener
    public boolean onTouch(View view, MotionEvent motionEvent) {
        EditText editText = this.hexEditText;
        if (view == editText || !editText.hasFocus()) {
            return false;
        }
        this.hexEditText.clearFocus();
        ((InputMethodManager) getActivity().getSystemService("input_method")).hideSoftInputFromWindow(this.hexEditText.getWindowToken(), 0);
        this.hexEditText.clearFocus();
        return true;
    }

    @Override // com.jaredrummler.android.colorpicker.ColorPickerView.OnColorChangedListener
    public void onColorChanged(int i) {
        this.color = i;
        this.newColorPanel.setColor(i);
        if (!this.fromEditText) {
            setHex(i);
            if (this.hexEditText.hasFocus()) {
                ((InputMethodManager) getActivity().getSystemService("input_method")).hideSoftInputFromWindow(this.hexEditText.getWindowToken(), 0);
                this.hexEditText.clearFocus();
            }
        }
        this.fromEditText = false;
    }

    @Override // android.text.TextWatcher
    public void afterTextChanged(Editable editable) {
        int colorString;
        if (!this.hexEditText.isFocused() || (colorString = parseColorString(editable.toString())) == this.colorPicker.getColor()) {
            return;
        }
        this.fromEditText = true;
        this.colorPicker.setColor(colorString, true);
    }

    private void setHex(int i) {
        if (this.showAlphaSlider) {
            this.hexEditText.setText(String.format("%08X", Integer.valueOf(i)));
        } else {
            this.hexEditText.setText(String.format("%06X", Integer.valueOf(i & ViewCompat.MEASURED_SIZE_MASK)));
        }
    }

    private int parseColorString(String str) throws NumberFormatException {
        if (str.startsWith("#")) {
            str = str.substring(1);
        }
        int a = 255;
        int r = 0;
        int g = 0;
        int b = 0;
        int len = str.length();
        if (len == 0) {
            r = 0;
            g = 0;
            b = 0;
            a = 255;
        } else if (len <= 2) {
            b = Integer.parseInt(str, 16);
            r = 0;
            g = 0;
            a = 255;
        } else if (len == 3) {
            r = Integer.parseInt(str.substring(0, 1), 16);
            g = Integer.parseInt(str.substring(1, 2), 16);
            b = Integer.parseInt(str.substring(2, 3), 16);
            a = 255;
        } else if (len == 4) {
            g = Integer.parseInt(str.substring(0, 2), 16);
            b = Integer.parseInt(str.substring(2, 4), 16);
            r = 0;
            a = 255;
        } else if (len == 5) {
            r = Integer.parseInt(str.substring(0, 1), 16);
            g = Integer.parseInt(str.substring(1, 3), 16);
            b = Integer.parseInt(str.substring(3, 5), 16);
            a = 255;
        } else if (len == 6) {
            r = Integer.parseInt(str.substring(0, 2), 16);
            g = Integer.parseInt(str.substring(2, 4), 16);
            b = Integer.parseInt(str.substring(4, 6), 16);
            a = 255;
        } else if (len == 7) {
            a = Integer.parseInt(str.substring(0, 1), 16);
            r = Integer.parseInt(str.substring(1, 3), 16);
            g = Integer.parseInt(str.substring(3, 5), 16);
            b = Integer.parseInt(str.substring(5, 7), 16);
        } else if (len == 8) {
            a = Integer.parseInt(str.substring(0, 2), 16);
            r = Integer.parseInt(str.substring(2, 4), 16);
            g = Integer.parseInt(str.substring(4, 6), 16);
            b = Integer.parseInt(str.substring(6, 8), 16);
        } else {
            a = -1;
            r = -1;
            g = -1;
            b = -1;
        }
        return Color.argb(a, r, g, b);
    }

    View createPresetsView() {
        View viewInflate = View.inflate(getActivity(), R.layout.cpv_dialog_presets, null);
        this.shadesLayout = (LinearLayout) viewInflate.findViewById(R.id.shades_layout);
        this.transparencySeekBar = (SeekBar) viewInflate.findViewById(R.id.transparency_seekbar);
        this.transparencyPercText = (TextView) viewInflate.findViewById(R.id.transparency_text);
        GridView gridView = (GridView) viewInflate.findViewById(R.id.gridView);
        loadPresets();
        if (this.showColorShades) {
            createColorShades(this.color);
        } else {
            this.shadesLayout.setVisibility(8);
            viewInflate.findViewById(R.id.shades_divider).setVisibility(8);
        }
        ColorPaletteAdapter colorPaletteAdapter = new ColorPaletteAdapter(new ColorPaletteAdapter.OnColorSelectedListener() { 
            @Override // com.jaredrummler.android.colorpicker.ColorPaletteAdapter.OnColorSelectedListener
            public void onColorSelected(int i) {
                if (ColorPickerDialog.this.color == i) {
                    ColorPickerDialog.this.colorPickerDialogListener.onColorSelected(ColorPickerDialog.this.dialogId, ColorPickerDialog.this.color);
                    ColorPickerDialog.this.dismiss();
                    return;
                }
                ColorPickerDialog.this.color = i;
                if (ColorPickerDialog.this.showColorShades) {
                    ColorPickerDialog colorPickerDialog = ColorPickerDialog.this;
                    colorPickerDialog.createColorShades(colorPickerDialog.color);
                }
            }
        }, this.presets, getSelectedItemPosition(), this.colorShape);
        this.adapter = colorPaletteAdapter;
        gridView.setAdapter((ListAdapter) colorPaletteAdapter);
        if (this.showAlphaSlider) {
            setupTransparency();
        } else {
            viewInflate.findViewById(R.id.transparency_layout).setVisibility(8);
            viewInflate.findViewById(R.id.transparency_title).setVisibility(8);
        }
        return viewInflate;
    }

    private void loadPresets() {
        int iAlpha = Color.alpha(this.color);
        int[] intArray = getArguments().getIntArray(ARG_PRESETS);
        this.presets = intArray;
        if (intArray == null) {
            this.presets = MATERIAL_COLORS;
        }
        int[] iArr = this.presets;
        boolean z = iArr == MATERIAL_COLORS;
        this.presets = Arrays.copyOf(iArr, iArr.length);
        if (iAlpha != 255) {
            int i = 0;
            while (true) {
                int[] iArr2 = this.presets;
                if (i >= iArr2.length) {
                    break;
                }
                int i2 = iArr2[i];
                this.presets[i] = Color.argb(iAlpha, Color.red(i2), Color.green(i2), Color.blue(i2));
                i++;
            }
        }
        int[] iArrUnshiftIfNotExists = unshiftIfNotExists(this.presets, this.color);
        this.presets = iArrUnshiftIfNotExists;
        if (z && iArrUnshiftIfNotExists.length == 19) {
            this.presets = pushIfNotExists(iArrUnshiftIfNotExists, Color.argb(iAlpha, 0, 0, 0));
        }
    }

    void createColorShades(int i) {
        int i2;
        int[] colorShades = getColorShades(i);
        if (this.shadesLayout.getChildCount() != 0) {
            for (int i3 = 0; i3 < this.shadesLayout.getChildCount(); i3++) {
                FrameLayout frameLayout = (FrameLayout) this.shadesLayout.getChildAt(i3);
                ColorPanelView colorPanelView = (ColorPanelView) frameLayout.findViewById(R.id.cpv_color_panel_view);
                ImageView imageView = (ImageView) frameLayout.findViewById(R.id.cpv_color_image_view);
                colorPanelView.setColor(colorShades[i3]);
                colorPanelView.setTag(false);
                imageView.setImageDrawable(null);
            }
            return;
        }
        int dimensionPixelSize = getResources().getDimensionPixelSize(R.dimen.cpv_item_horizontal_padding);
        for (final int i4 : colorShades) {
            if (this.colorShape == 0) {
                i2 = R.layout.cpv_color_item_square;
            } else {
                i2 = R.layout.cpv_color_item_circle;
            }
            View viewInflate = View.inflate(getActivity(), i2, null);
            final ColorPanelView colorPanelView2 = (ColorPanelView) viewInflate.findViewById(R.id.cpv_color_panel_view);
            ViewGroup.MarginLayoutParams marginLayoutParams = (ViewGroup.MarginLayoutParams) colorPanelView2.getLayoutParams();
            marginLayoutParams.rightMargin = dimensionPixelSize;
            marginLayoutParams.leftMargin = dimensionPixelSize;
            colorPanelView2.setLayoutParams(marginLayoutParams);
            colorPanelView2.setColor(i4);
            this.shadesLayout.addView(viewInflate);
            colorPanelView2.post(new Runnable() { 
                @Override // java.lang.Runnable
                public void run() {
                    colorPanelView2.setColor(i4);
                }
            });
            colorPanelView2.setOnClickListener(new View.OnClickListener() { 
                @Override // android.view.View.OnClickListener
                public void onClick(View view) {
                    if ((view.getTag() instanceof Boolean) && ((Boolean) view.getTag()).booleanValue()) {
                        ColorPickerDialog.this.colorPickerDialogListener.onColorSelected(ColorPickerDialog.this.dialogId, ColorPickerDialog.this.color);
                        ColorPickerDialog.this.dismiss();
                        return;
                    }
                    ColorPickerDialog.this.color = colorPanelView2.getColor();
                    ColorPickerDialog.this.adapter.selectNone();
                    for (int i5 = 0; i5 < ColorPickerDialog.this.shadesLayout.getChildCount(); i5++) {
                        FrameLayout frameLayout2 = (FrameLayout) ColorPickerDialog.this.shadesLayout.getChildAt(i5);
                        ColorPanelView colorPanelView3 = (ColorPanelView) frameLayout2.findViewById(R.id.cpv_color_panel_view);
                        ImageView imageView2 = (ImageView) frameLayout2.findViewById(R.id.cpv_color_image_view);
                        imageView2.setImageResource(colorPanelView3 == view ? R.drawable.cpv_preset_checked : 0);
                        if ((colorPanelView3 == view && ColorUtils.calculateLuminance(colorPanelView3.getColor()) >= 0.65d) || Color.alpha(colorPanelView3.getColor()) <= ColorPickerDialog.ALPHA_THRESHOLD) {
                            imageView2.setColorFilter(ViewCompat.MEASURED_STATE_MASK, PorterDuff.Mode.SRC_IN);
                        } else {
                            imageView2.setColorFilter((ColorFilter) null);
                        }
                        colorPanelView3.setTag(Boolean.valueOf(colorPanelView3 == view));
                    }
                }
            });
            colorPanelView2.setOnLongClickListener(new View.OnLongClickListener() { 
                @Override // android.view.View.OnLongClickListener
                public boolean onLongClick(View view) {
                    colorPanelView2.showHint();
                    return true;
                }
            });
        }
    }

    private int shadeColor(int i, double d) {
        long j = Long.parseLong(String.format("#%06X", Integer.valueOf(16777215 & i)).substring(1), 16);
        double d2 = d < 0.0d ? 0.0d : 255.0d;
        if (d < 0.0d) {
            d *= -1.0d;
        }
        long j2 = j >> 16;
        long j3 = (j >> 8) & 255;
        long j4 = j & 255;
        int iAlpha = Color.alpha(i);
        double d3 = j2;
        Double.isNaN(d3);
        int iRound = (int) (Math.round((d2 - d3) * d) + j2);
        double d4 = j3;
        Double.isNaN(d4);
        int iRound2 = (int) (Math.round((d2 - d4) * d) + j3);
        double d5 = j4;
        Double.isNaN(d5);
        return Color.argb(iAlpha, iRound, iRound2, (int) (Math.round((d2 - d5) * d) + j4));
    }

    private int[] getColorShades(int i) {
        return new int[]{shadeColor(i, 0.9d), shadeColor(i, 0.7d), shadeColor(i, 0.5d), shadeColor(i, 0.333d), shadeColor(i, 0.166d), shadeColor(i, -0.125d), shadeColor(i, -0.25d), shadeColor(i, -0.375d), shadeColor(i, -0.5d), shadeColor(i, -0.675d), shadeColor(i, -0.7d), shadeColor(i, -0.775d)};
    }

    private void setupTransparency() {
        int iAlpha = 255 - Color.alpha(this.color);
        this.transparencySeekBar.setMax(255);
        this.transparencySeekBar.setProgress(iAlpha);
        double d = iAlpha;
        Double.isNaN(d);
        this.transparencyPercText.setText(String.format(Locale.ENGLISH, "%d%%", Integer.valueOf((int) ((d * 100.0d) / 255.0d))));
        this.transparencySeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { 
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar, int i, boolean z) {
                double d2 = i;
                Double.isNaN(d2);
                ColorPickerDialog.this.transparencyPercText.setText(String.format(Locale.ENGLISH, "%d%%", Integer.valueOf((int) ((d2 * 100.0d) / 255.0d))));
                int i2 = 255 - i;
                for (int i3 = 0; i3 < ColorPickerDialog.this.adapter.colors.length; i3++) {
                    int i4 = ColorPickerDialog.this.adapter.colors[i3];
                    ColorPickerDialog.this.adapter.colors[i3] = Color.argb(i2, Color.red(i4), Color.green(i4), Color.blue(i4));
                }
                ColorPickerDialog.this.adapter.notifyDataSetChanged();
                for (int i5 = 0; i5 < ColorPickerDialog.this.shadesLayout.getChildCount(); i5++) {
                    FrameLayout frameLayout = (FrameLayout) ColorPickerDialog.this.shadesLayout.getChildAt(i5);
                    ColorPanelView colorPanelView = (ColorPanelView) frameLayout.findViewById(R.id.cpv_color_panel_view);
                    ImageView imageView = (ImageView) frameLayout.findViewById(R.id.cpv_color_image_view);
                    if (frameLayout.getTag() == null) {
                        frameLayout.setTag(Integer.valueOf(colorPanelView.getBorderColor()));
                    }
                    int color = colorPanelView.getColor();
                    int iArgb = Color.argb(i2, Color.red(color), Color.green(color), Color.blue(color));
                    if (i2 <= ColorPickerDialog.ALPHA_THRESHOLD) {
                        colorPanelView.setBorderColor(iArgb | ViewCompat.MEASURED_STATE_MASK);
                    } else {
                        colorPanelView.setBorderColor(((Integer) frameLayout.getTag()).intValue());
                    }
                    if (colorPanelView.getTag() != null && ((Boolean) colorPanelView.getTag()).booleanValue()) {
                        if (i2 <= ColorPickerDialog.ALPHA_THRESHOLD) {
                            imageView.setColorFilter(ViewCompat.MEASURED_STATE_MASK, PorterDuff.Mode.SRC_IN);
                        } else if (ColorUtils.calculateLuminance(iArgb) >= 0.65d) {
                            imageView.setColorFilter(ViewCompat.MEASURED_STATE_MASK, PorterDuff.Mode.SRC_IN);
                        } else {
                            imageView.setColorFilter(-1, PorterDuff.Mode.SRC_IN);
                        }
                    }
                    colorPanelView.setColor(iArgb);
                }
                ColorPickerDialog.this.color = Color.argb(i2, Color.red(ColorPickerDialog.this.color), Color.green(ColorPickerDialog.this.color), Color.blue(ColorPickerDialog.this.color));
            }
        });
    }

    private int[] unshiftIfNotExists(int[] iArr, int i) {
        boolean z;
        int length = iArr.length;
        int i2 = 0;
        while (true) {
            if (i2 >= length) {
                z = false;
                break;
            }
            if (iArr[i2] == i) {
                z = true;
                break;
            }
            i2++;
        }
        if (z) {
            return iArr;
        }
        int length2 = iArr.length + 1;
        int[] iArr2 = new int[length2];
        iArr2[0] = i;
        System.arraycopy(iArr, 0, iArr2, 1, length2 - 1);
        return iArr2;
    }

    private int[] pushIfNotExists(int[] iArr, int i) {
        boolean z;
        int length = iArr.length;
        int i2 = 0;
        while (true) {
            if (i2 >= length) {
                z = false;
                break;
            }
            if (iArr[i2] == i) {
                z = true;
                break;
            }
            i2++;
        }
        if (z) {
            return iArr;
        }
        int length2 = iArr.length + 1;
        int[] iArr2 = new int[length2];
        int i3 = length2 - 1;
        iArr2[i3] = i;
        System.arraycopy(iArr, 0, iArr2, 0, i3);
        return iArr2;
    }

    private int getSelectedItemPosition() {
        int i = 0;
        while (true) {
            int[] iArr = this.presets;
            if (i >= iArr.length) {
                return -1;
            }
            if (iArr[i] == this.color) {
                return i;
            }
            i++;
        }
    }

    public static final class Builder {
        int dialogTitle = R.string.cpv_default_title;
        int presetsButtonText = R.string.cpv_presets;
        int customButtonText = R.string.cpv_custom;
        int selectedButtonText = R.string.cpv_select;
        int dialogType = 1;
        int[] presets = ColorPickerDialog.MATERIAL_COLORS;
        int color = ViewCompat.MEASURED_STATE_MASK;
        int dialogId = 0;
        boolean showAlphaSlider = false;
        boolean allowPresets = true;
        boolean allowCustom = true;
        boolean showColorShades = true;
        int colorShape = 1;

        Builder() {
        }

        public Builder setDialogTitle(int i) {
            this.dialogTitle = i;
            return this;
        }

        public Builder setSelectedButtonText(int i) {
            this.selectedButtonText = i;
            return this;
        }

        public Builder setPresetsButtonText(int i) {
            this.presetsButtonText = i;
            return this;
        }

        public Builder setCustomButtonText(int i) {
            this.customButtonText = i;
            return this;
        }

        public Builder setDialogType(int i) {
            this.dialogType = i;
            return this;
        }

        public Builder setPresets(int[] iArr) {
            this.presets = iArr;
            return this;
        }

        public Builder setColor(int i) {
            this.color = i;
            return this;
        }

        public Builder setDialogId(int i) {
            this.dialogId = i;
            return this;
        }

        public Builder setShowAlphaSlider(boolean z) {
            this.showAlphaSlider = z;
            return this;
        }

        public Builder setAllowPresets(boolean z) {
            this.allowPresets = z;
            return this;
        }

        public Builder setAllowCustom(boolean z) {
            this.allowCustom = z;
            return this;
        }

        public Builder setShowColorShades(boolean z) {
            this.showColorShades = z;
            return this;
        }

        public Builder setColorShape(int i) {
            this.colorShape = i;
            return this;
        }

        public ColorPickerDialog create() {
            ColorPickerDialog colorPickerDialog = new ColorPickerDialog();
            Bundle bundle = new Bundle();
            bundle.putInt(ColorPickerDialog.ARG_ID, this.dialogId);
            bundle.putInt(ColorPickerDialog.ARG_TYPE, this.dialogType);
            bundle.putInt("color", this.color);
            bundle.putIntArray(ColorPickerDialog.ARG_PRESETS, this.presets);
            bundle.putBoolean(ColorPickerDialog.ARG_ALPHA, this.showAlphaSlider);
            bundle.putBoolean(ColorPickerDialog.ARG_ALLOW_CUSTOM, this.allowCustom);
            bundle.putBoolean(ColorPickerDialog.ARG_ALLOW_PRESETS, this.allowPresets);
            bundle.putInt(ColorPickerDialog.ARG_DIALOG_TITLE, this.dialogTitle);
            bundle.putBoolean(ColorPickerDialog.ARG_SHOW_COLOR_SHADES, this.showColorShades);
            bundle.putInt(ColorPickerDialog.ARG_COLOR_SHAPE, this.colorShape);
            bundle.putInt(ColorPickerDialog.ARG_PRESETS_BUTTON_TEXT, this.presetsButtonText);
            bundle.putInt(ColorPickerDialog.ARG_CUSTOM_BUTTON_TEXT, this.customButtonText);
            bundle.putInt(ColorPickerDialog.ARG_SELECTED_BUTTON_TEXT, this.selectedButtonText);
            colorPickerDialog.setArguments(bundle);
            return colorPickerDialog;
        }

        public void show(FragmentActivity activity) {
            create().show(activity.getSupportFragmentManager(), "color-picker-dialog");
        }

        public void show(androidx.fragment.app.FragmentManager fragmentManager, String tag) {
            create().show(fragmentManager, tag);
        }
    }
}
