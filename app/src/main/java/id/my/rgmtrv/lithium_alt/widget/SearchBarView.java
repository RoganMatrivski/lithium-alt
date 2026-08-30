package id.my.rgmtrv.lithium_alt.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import id.my.rgmtrv.lithium_alt.R;
import id.my.rgmtrv.lithium_alt.util.Utils;

public class SearchBarView extends NavigationTintedToolbar implements TextWatcher, TextView.OnEditorActionListener, Toolbar.OnMenuItemClickListener, View.OnClickListener {
    private MenuItem mClearItem;
    private Context mContext;
    private Toolbar.OnMenuItemClickListener mExtraMenuListener;
    private SearchBarListener mListener;
    private EditText mQueryView;
    private MenuItem mVoiceItem;

    public interface SearchBarListener {
        void onSearchBack();

        void onSearchClearHistoryClicked();

        void onSearchQueryChanged(String str);

        void onSearchSubmitted(String str);

        void onSearchVoiceClicked();
    }

    @Override // android.text.TextWatcher
    public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
    }

    @Override // android.text.TextWatcher
    public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
    }

    public SearchBarView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        init(context, attributeSet);
    }

    private void init(Context context, AttributeSet attributeSet) {
        this.mContext = context;
        setNavigationIcon(R.drawable.ic_arrow_up);
        setNavigationContentDescription(R.string.action_search_up);
        int iDpToPx = Utils.dpToPx(this.mContext, 16);
        EditText editText = new EditText(this.mContext);
        this.mQueryView = editText;
        editText.setId(R.id.search_query);
        this.mQueryView.setBackground(null);
        this.mQueryView.setImeOptions(268435459);
        this.mQueryView.setInputType(1);
        this.mQueryView.setTextSize(18.0f);
        this.mQueryView.setPadding(iDpToPx, 0, iDpToPx, 0);
        this.mQueryView.setHintTextColor(ContextCompat.getColor(this.mContext, R.color.text_hint));
        this.mQueryView.addTextChangedListener(this);
        this.mQueryView.setOnEditorActionListener(this);
        addView(this.mQueryView, new Toolbar.LayoutParams(-1, -1));
        setContentInsetStartWithNavigation(0);
        if (attributeSet != null) {
            TypedArray typedArrayObtainStyledAttributes = context.obtainStyledAttributes(attributeSet, R.styleable.SearchBarView, 0, 0);
            this.mQueryView.setHint(typedArrayObtainStyledAttributes.getString(0));
            typedArrayObtainStyledAttributes.recycle();
        }
        setOnMenuItemClickListener(this);
        setNavigationOnClickListener(this);
        inflateMenu(R.menu.search_bar);
        this.mClearItem = getMenu().findItem(R.id.clear);
        this.mVoiceItem = getMenu().findItem(R.id.voice);
    }

    public void setListener(SearchBarListener searchBarListener) {
        this.mListener = searchBarListener;
    }

    public void addExtraMenuResource(int i, Toolbar.OnMenuItemClickListener onMenuItemClickListener) {
        this.mExtraMenuListener = onMenuItemClickListener;
        inflateMenu(i);
    }

    public void activate() {
        this.mQueryView.setText("");
        this.mQueryView.requestFocus();
        ((InputMethodManager) this.mContext.getSystemService("input_method")).showSoftInput(this.mQueryView, 1);
    }

    public void deactivate() {
        ((InputMethodManager) this.mContext.getSystemService("input_method")).hideSoftInputFromWindow(this.mQueryView.getWindowToken(), 2);
    }

    public void setQueryAndSubmit(String str) {
        this.mQueryView.setText(str);
        this.mQueryView.setSelection(str.length());
        submit();
    }

    @Override // android.view.View.OnClickListener
    public void onClick(View view) {
        SearchBarListener searchBarListener = this.mListener;
        if (searchBarListener != null) {
            searchBarListener.onSearchBack();
        }
    }

    @Override // android.text.TextWatcher
    public void afterTextChanged(Editable editable) {
        this.mClearItem.setVisible(editable.length() != 0);
        this.mVoiceItem.setVisible(editable.length() == 0);
        SearchBarListener searchBarListener = this.mListener;
        if (searchBarListener != null) {
            searchBarListener.onSearchQueryChanged(editable.toString().trim());
        }
    }

    @Override // android.widget.TextView.OnEditorActionListener
    public boolean onEditorAction(TextView textView, int i, KeyEvent keyEvent) {
        submit();
        return true;
    }

    private void submit() {
        String strTrim = this.mQueryView.getText().toString().trim();
        if (strTrim.isEmpty()) {
            return;
        }
        SearchBarListener searchBarListener = this.mListener;
        if (searchBarListener != null) {
            searchBarListener.onSearchSubmitted(strTrim);
        }
        ((InputMethodManager) this.mContext.getSystemService("input_method")).hideSoftInputFromWindow(this.mQueryView.getWindowToken(), 2);
    }

    @Override // androidx.appcompat.widget.Toolbar.OnMenuItemClickListener
    public boolean onMenuItemClick(MenuItem menuItem) {
        int itemId = menuItem.getItemId();
        if (itemId == R.id.clear) {
            activate();
        } else if (itemId == R.id.clear_history) {
            SearchBarListener searchBarListener = this.mListener;
            if (searchBarListener != null) {
                searchBarListener.onSearchClearHistoryClicked();
            }
        } else if (itemId == R.id.voice) {
            SearchBarListener searchBarListener2 = this.mListener;
            if (searchBarListener2 != null) {
                searchBarListener2.onSearchVoiceClicked();
            }
        }
        Toolbar.OnMenuItemClickListener onMenuItemClickListener = this.mExtraMenuListener;
        if (onMenuItemClickListener == null) {
            return true;
        }
        onMenuItemClickListener.onMenuItemClick(menuItem);
        return true;
    }
}
