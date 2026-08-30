package id.my.rgmtrv.lithium_alt.themes;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import id.my.rgmtrv.lithium_alt.BaseActivity;
import id.my.rgmtrv.lithium_alt.R;
import id.my.rgmtrv.lithium_alt.model.ProManager;
import id.my.rgmtrv.lithium_alt.util.HtmlCompat;
import id.my.rgmtrv.lithium_alt.util.Utils;
import java.util.Iterator;
import java.util.List;

public class ThemesActivity extends BaseActivity implements ThemeEditColorView.OnColorChangedListener, View.OnClickListener {
    public static final String EXTRA_THEME_ID = "theme_id";
    private static final String TAG = "ThemesActivity";
    private Button mActivateButton;
    private ThemeEditColorView mBackgroundColorView;
    private ThemeEditColorView mLinkColorView;
    private Adapter mListAdapter;
    private ThemeManager mManager;
    private ImageButton mMoreView;
    private TextView mNameView;
    private View mNoThemesView;
    private TextView mPreviewView;
    private ImageButton mRenameView;
    private ThemeEditColorView mTextColorView;
    private Theme mTheme;
    private View mThemeFrameView;
    private List<Theme> mThemeList;
    private CheckBox mUseDarkChromeView;

    @Override // id.my.rgmtrv.lithium_alt.BaseActivity, androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        long j;
        super.onCreate(bundle);
        setContentView(R.layout.activity_themes);
        setDisplayUpButton(true);
        if (!ProManager.isUnlocked(this)) {
            finish();
            return;
        }
        if (Build.VERSION.SDK_INT < 21) {
            findViewById(R.id.kk_divider).setVisibility(0);
        }
        ThemeManager themeManager = ThemeManager.getInstance(this);
        this.mManager = themeManager;
        this.mThemeList = themeManager.getThemes();
        RecyclerView recyclerView = (RecyclerView) findViewById(R.id.list);
        recyclerView.setLayoutManager(new LinearLayoutManager(this, 1, false));
        Adapter adapter = new Adapter(this);
        this.mListAdapter = adapter;
        recyclerView.setAdapter(adapter);
        this.mThemeFrameView = findViewById(R.id.theme_frame);
        this.mNoThemesView = findViewById(R.id.no_themes);
        this.mNameView = (TextView) findViewById(R.id.name);
        Button button = (Button) findViewById(R.id.activate_button);
        this.mActivateButton = button;
        button.setOnClickListener(this);
        ImageButton imageButton = (ImageButton) findViewById(R.id.rename_button);
        this.mRenameView = imageButton;
        imageButton.setOnClickListener(this);
        ImageButton imageButton2 = (ImageButton) findViewById(R.id.more_button);
        this.mMoreView = imageButton2;
        imageButton2.setOnClickListener(this);
        TextView textView = (TextView) findViewById(R.id.preview);
        this.mPreviewView = textView;
        textView.setText(HtmlCompat.fromHtml(getString(R.string.theme_preview_text)));
        ThemeEditColorView themeEditColorView = (ThemeEditColorView) findViewById(R.id.background_color);
        this.mBackgroundColorView = themeEditColorView;
        setupColorView(themeEditColorView);
        ThemeEditColorView themeEditColorView2 = (ThemeEditColorView) findViewById(R.id.text_color);
        this.mTextColorView = themeEditColorView2;
        setupColorView(themeEditColorView2);
        ThemeEditColorView themeEditColorView3 = (ThemeEditColorView) findViewById(R.id.link_color);
        this.mLinkColorView = themeEditColorView3;
        setupColorView(themeEditColorView3);
        CheckBox checkBox = (CheckBox) findViewById(R.id.use_dark_chrome);
        this.mUseDarkChromeView = checkBox;
        checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { 
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                lambda$onCreate$0$ThemesActivity(compoundButton, z);
            }
        });
        if (this.mThemeList.size() > 0) {
            Bundle extras = getIntent() != null ? getIntent().getExtras() : null;
            if (bundle != null && bundle.containsKey("id")) {
                j = bundle.getLong("id");
            } else if (extras != null && extras.containsKey(EXTRA_THEME_ID)) {
                j = extras.getLong(EXTRA_THEME_ID);
            } else {
                j = this.mThemeList.get(0).id;
            }
            if (!selectTheme(j)) {
                selectTheme(this.mThemeList.get(0).id);
            }
            hideNoThemes();
            return;
        }
        showNoThemes();
    }

    public  void lambda$onCreate$0$ThemesActivity(CompoundButton compoundButton, boolean z) {
        this.mTheme.darkChrome = z;
        this.mManager.updateThemeDarkChrome(this.mTheme.id, z);
    }

    private void showNoThemes() {
        this.mThemeFrameView.setVisibility(8);
        this.mNoThemesView.setVisibility(0);
    }

    private void hideNoThemes() {
        this.mThemeFrameView.setVisibility(0);
        this.mNoThemesView.setVisibility(8);
    }

    private void setupColorView(ThemeEditColorView themeEditColorView) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        String str = "color_" + themeEditColorView.getId();
        themeEditColorView.setFragmentManager(fragmentManager);
        themeEditColorView.setFragmentTag(str);
        themeEditColorView.setOnColorChangedListener(this);
        Fragment fragmentFindFragmentByTag = fragmentManager.findFragmentByTag(str);
        if (fragmentFindFragmentByTag != null) {
            themeEditColorView.onFragmentRestored(fragmentFindFragmentByTag);
        }
    }

    private boolean selectTheme(long j) {
        Theme themeFindThemeWithId = findThemeWithId(j);
        if (themeFindThemeWithId == null) {
            Log.e(TAG, "No such theme " + j);
            return false;
        }
        this.mTheme = themeFindThemeWithId;
        this.mNameView.setText(themeFindThemeWithId.name);
        this.mBackgroundColorView.setColor(this.mTheme.backgroundColor);
        this.mTextColorView.setColor(this.mTheme.textColor);
        this.mLinkColorView.setColor(this.mTheme.linkColor);
        this.mUseDarkChromeView.setChecked(this.mTheme.darkChrome);
        updatePreview();
        updateActivateButton();
        this.mListAdapter.notifyDataSetChanged();
        return true;
    }

    private void updatePreview() {
        this.mPreviewView.setBackgroundColor(this.mTheme.backgroundColor | ViewCompat.MEASURED_STATE_MASK);
        this.mPreviewView.setTextColor(this.mTheme.textColor | ViewCompat.MEASURED_STATE_MASK);
        this.mPreviewView.setLinkTextColor(this.mTheme.linkColor | ViewCompat.MEASURED_STATE_MASK);
    }

    private void updateActivateButton() {
        boolean z = this.mTheme.id == this.mManager.getThemeId();
        Drawable drawable = z ? ContextCompat.getDrawable(this, R.drawable.ic_theme_active) : null;
        if (drawable != null) {
            drawable = DrawableCompat.wrap(drawable);
            DrawableCompat.setTint(drawable, ContextCompat.getColor(this, R.color.app_secondary));
        }
        if (Build.VERSION.SDK_INT >= 17) {
            this.mActivateButton.setCompoundDrawablesRelativeWithIntrinsicBounds(drawable, (Drawable) null, (Drawable) null, (Drawable) null);
        } else {
            this.mActivateButton.setCompoundDrawablesWithIntrinsicBounds(drawable, (Drawable) null, (Drawable) null, (Drawable) null);
        }
        this.mActivateButton.setText(z ? R.string.theme_active : R.string.theme_activate);
        this.mActivateButton.setEnabled(!z);
    }

    private void refreshThemes() {
        this.mThemeList = this.mManager.getThemes();
        this.mListAdapter.notifyDataSetChanged();
    }

    private Theme findThemeWithId(long j) {
        for (Theme theme : this.mThemeList) {
            if (theme.id == j) {
                return theme;
            }
        }
        return null;
    }

    
    public void onThemeClick(long j) {
        selectTheme(j);
    }

    @Override // id.my.rgmtrv.lithium_alt.themes.ThemeEditColorView.OnColorChangedListener
    public void onColorChanged(View view, int i) {
        if (view == this.mBackgroundColorView) {
            this.mTheme.backgroundColor = i;
            this.mManager.updateThemeColor(this.mTheme.id, 0, i);
        } else if (view == this.mTextColorView) {
            this.mTheme.textColor = i;
            this.mManager.updateThemeColor(this.mTheme.id, 1, i);
        } else if (view == this.mLinkColorView) {
            this.mTheme.linkColor = i;
            this.mManager.updateThemeColor(this.mTheme.id, 2, i);
        }
        updatePreview();
        refreshThemes();
    }

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    protected void onSaveInstanceState(Bundle bundle) {
        super.onSaveInstanceState(bundle);
        Theme theme = this.mTheme;
        if (theme != null) {
            bundle.putLong("id", theme.id);
        }
    }

    @Override // android.view.View.OnClickListener
    public void onClick(View view) {
        if (view == this.mRenameView) {
            showRenameDialog();
            return;
        }
        if (view == this.mMoreView) {
            showMoreMenu();
        } else if (view == this.mActivateButton) {
            this.mManager.setTheme(this.mTheme.id);
            updateActivateButton();
        }
    }

    private void showMoreMenu() {
        PopupMenu popupMenu = new PopupMenu(this, this.mMoreView);
        popupMenu.inflate(R.menu.theme);
        popupMenu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() { 
            @Override // androidx.appcompat.widget.PopupMenu.OnMenuItemClickListener
            public final boolean onMenuItemClick(MenuItem menuItem) {
                return lambda$showMoreMenu$1$ThemesActivity(menuItem);
            }
        });
        popupMenu.show();
    }

    public  boolean lambda$showMoreMenu$1$ThemesActivity(MenuItem menuItem) {
        if (menuItem.getItemId() != R.id.delete) {
            return true;
        }
        showDeleteDialog();
        return true;
    }

    public void showRenameDialog() {
        View viewInflate = ((LayoutInflater) getSystemService("layout_inflater")).inflate(R.layout.dialog_theme_name, (ViewGroup) null, false);
        final EditText editText = (EditText) viewInflate.findViewById(R.id.name);
        editText.setText(this.mTheme.name);
        editText.selectAll();
        final AlertDialog alertDialogCreate = new AlertDialog.Builder(this).setTitle(R.string.theme_rename_dialog_title).setNegativeButton(R.string.theme_rename_dialog_cancel, (DialogInterface.OnClickListener) null).setPositiveButton(R.string.theme_rename_dialog_ok, new DialogInterface.OnClickListener() { 
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                lambda$showRenameDialog$2$ThemesActivity(editText, dialogInterface, i);
            }
        }).setView(viewInflate).create();
        alertDialogCreate.getWindow().setSoftInputMode(4);
        editText.addTextChangedListener(new TextWatcher() { 
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
                alertDialogCreate.getButton(-1).setEnabled(!editText.getText().toString().trim().isEmpty());
            }
        });
        editText.setOnEditorActionListener(new TextView.OnEditorActionListener() { 
            @Override // android.widget.TextView.OnEditorActionListener
            public final boolean onEditorAction(TextView textView, int i, KeyEvent keyEvent) {
                return ThemesActivity.lambda$showRenameDialog$3(alertDialogCreate, textView, i, keyEvent);
            }
        });
        alertDialogCreate.show();
    }

    public  void lambda$showRenameDialog$2$ThemesActivity(EditText editText, DialogInterface dialogInterface, int i) {
        String strTrim = editText.getText().toString().trim();
        if (TextUtils.isEmpty(strTrim)) {
            return;
        }
        this.mTheme.name = strTrim;
        this.mNameView.setText(strTrim);
        this.mManager.updateThemeName(this.mTheme.id, strTrim);
        refreshThemes();
    }

    static  boolean lambda$showRenameDialog$3(AlertDialog alertDialog, TextView textView, int i, KeyEvent keyEvent) {
        alertDialog.getButton(-1).callOnClick();
        return true;
    }

    public void showNewDialog() {
        View viewInflate = ((LayoutInflater) getSystemService("layout_inflater")).inflate(R.layout.dialog_theme_name, (ViewGroup) null, false);
        final EditText editText = (EditText) viewInflate.findViewById(R.id.name);
        final AlertDialog alertDialogCreate = new AlertDialog.Builder(this).setTitle(R.string.theme_new_dialog_title).setNegativeButton(R.string.theme_new_dialog_cancel, (DialogInterface.OnClickListener) null).setPositiveButton(R.string.theme_new_dialog_ok, new DialogInterface.OnClickListener() { 
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                lambda$showNewDialog$4$ThemesActivity(editText, dialogInterface, i);
            }
        }).setView(viewInflate).create();
        alertDialogCreate.getWindow().setSoftInputMode(4);
        editText.addTextChangedListener(new TextWatcher() { 
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
                alertDialogCreate.getButton(-1).setEnabled(!editText.getText().toString().trim().isEmpty());
            }
        });
        editText.setOnEditorActionListener(new TextView.OnEditorActionListener() { 
            @Override // android.widget.TextView.OnEditorActionListener
            public final boolean onEditorAction(TextView textView, int i, KeyEvent keyEvent) {
                return ThemesActivity.lambda$showNewDialog$5(alertDialogCreate, textView, i, keyEvent);
            }
        });
        alertDialogCreate.show();
        alertDialogCreate.getButton(-1).setEnabled(false);
    }

    public  void lambda$showNewDialog$4$ThemesActivity(EditText editText, DialogInterface dialogInterface, int i) {
        String strTrim = editText.getText().toString().trim();
        if (TextUtils.isEmpty(strTrim)) {
            return;
        }
        Theme theme = this.mTheme;
        long jNewThemeCloned = theme != null ? this.mManager.newThemeCloned(theme, strTrim) : this.mManager.newTheme(strTrim, 0, ViewCompat.MEASURED_SIZE_MASK, 15785577, true);
        if (jNewThemeCloned > 0) {
            refreshThemes();
            selectTheme(jNewThemeCloned);
            hideNoThemes();
            return;
        }
        Log.e(TAG, "Failed to create new theme.");
    }

    static  boolean lambda$showNewDialog$5(AlertDialog alertDialog, TextView textView, int i, KeyEvent keyEvent) {
        alertDialog.getButton(-1).callOnClick();
        return true;
    }

    private void showDeleteDialog() {
        new AlertDialog.Builder(this).setMessage(R.string.theme_delete_dialog_message).setNegativeButton(R.string.theme_delete_dialog_cancel, (DialogInterface.OnClickListener) null).setPositiveButton(R.string.theme_delete_dialog_ok, new DialogInterface.OnClickListener() { 
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                lambda$showDeleteDialog$6$ThemesActivity(dialogInterface, i);
            }
        }).show();
    }

    public  void lambda$showDeleteDialog$6$ThemesActivity(DialogInterface dialogInterface, int i) {
        deleteCurrentTheme();
    }

    private void deleteCurrentTheme() {
        Iterator<Theme> it = this.mThemeList.iterator();
        int i = 0;
        while (true) {
            if (!it.hasNext()) {
                i = -1;
                break;
            } else if (it.next().id == this.mTheme.id) {
                break;
            } else {
                i++;
            }
        }
        this.mManager.deleteTheme(this.mTheme.id);
        refreshThemes();
        if (this.mThemeList.size() <= 0) {
            this.mTheme = null;
            showNoThemes();
        } else if (i < 1) {
            selectTheme(this.mThemeList.get(0).id);
        } else if (i < this.mThemeList.size()) {
            selectTheme(this.mThemeList.get(i).id);
        } else {
            selectTheme(this.mThemeList.get(i - 1).id);
        }
    }

    @Override // android.app.Activity
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.themes, menu);
        return true;
    }

    @Override // id.my.rgmtrv.lithium_alt.BaseActivity, android.app.Activity
    public boolean onOptionsItemSelected(MenuItem menuItem) {
        if (super.onOptionsItemSelected(menuItem)) {
            return true;
        }
        if (menuItem.getItemId() != R.id.reset) {
            return false;
        }
        showResetDialog();
        return true;
    }

    private void showResetDialog() {
        new AlertDialog.Builder(this).setTitle(R.string.themes_reset_dialog_title).setMessage(R.string.themes_reset_dialog_message).setNegativeButton(R.string.themes_reset_dialog_cancel, (DialogInterface.OnClickListener) null).setPositiveButton(R.string.themes_reset_dialog_ok, new DialogInterface.OnClickListener() { 
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                lambda$showResetDialog$7$ThemesActivity(dialogInterface, i);
            }
        }).show();
    }

    public  void lambda$showResetDialog$7$ThemesActivity(DialogInterface dialogInterface, int i) {
        this.mManager.resetToDefaults(true);
        refreshThemes();
        selectTheme(this.mThemeList.get(0).id);
        hideNoThemes();
    }

    private class Adapter extends RecyclerView.Adapter<ViewHolder> {
        private Context mContext;

        public Adapter(Context context) {
            this.mContext = context;
            setHasStableIds(true);
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public ViewHolder onCreateViewHolder(ViewGroup viewGroup, int i) {
            return ThemesActivity.this.new ViewHolder(LayoutInflater.from(this.mContext).inflate(i, viewGroup, false));
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public void onBindViewHolder(ViewHolder viewHolder, int i) {
            if (i == ThemesActivity.this.mThemeList.size()) {
                return;
            }
            Theme theme = (Theme) ThemesActivity.this.mThemeList.get(i);
            viewHolder.compound.setText(theme.name);
            viewHolder.compound.setActivated(ThemesActivity.this.mTheme != null && ThemesActivity.this.mTheme.id == theme.id);
            int i2 = theme.backgroundColor | ViewCompat.MEASURED_STATE_MASK;
            GradientDrawable gradientDrawable = (GradientDrawable) ContextCompat.getDrawable(this.mContext, R.drawable.themes_theme_circle).mutate();
            gradientDrawable.setColor(i2);
            gradientDrawable.setStroke(Utils.dpToPx(this.mContext, 1), ColorUtils.compositeColors(ContextCompat.getColor(this.mContext, R.color.color_circle_stroke_overlay), i2));
            viewHolder.compound.setCompoundDrawablesWithIntrinsicBounds((Drawable) null, gradientDrawable, (Drawable) null, (Drawable) null);
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public int getItemCount() {
            return ThemesActivity.this.mThemeList.size() + 1;
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public int getItemViewType(int i) {
            return i < ThemesActivity.this.mThemeList.size() ? R.layout.themes_theme_item : R.layout.themes_theme_add_item;
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public long getItemId(int i) {
            if (i == ThemesActivity.this.mThemeList.size()) {
                return -1L;
            }
            return ((Theme) ThemesActivity.this.mThemeList.get(i)).id;
        }
    }

    
    class ViewHolder extends RecyclerView.ViewHolder {
        public TextView compound;

        public ViewHolder(View view) {
            super(view);
            if (view instanceof TextView) {
                this.compound = (TextView) view;
            }
            view.setOnClickListener(new View.OnClickListener() { 
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    lambda$new$0$ThemesActivity$ViewHolder(view2);
                }
            });
        }

        public  void lambda$new$0$ThemesActivity$ViewHolder(View view) {
            long itemId = getItemId();
            if (itemId != -1) {
                ThemesActivity.this.onThemeClick(itemId);
            } else {
                ThemesActivity.this.showNewDialog();
            }
        }
    }
}
