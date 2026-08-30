package id.my.rgmtrv.lithium_alt;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.TimeInterpolator;
import android.database.Cursor;
import android.graphics.Color;
import android.text.Spannable;
import android.text.TextUtils;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.view.ActionMode;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.interpolator.view.animation.FastOutLinearInInterpolator;
import androidx.interpolator.view.animation.LinearOutSlowInInterpolator;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestManager;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import id.my.rgmtrv.lithium_alt.db.BooksTable;
import id.my.rgmtrv.lithium_alt.util.ActionModeMultiCallback;
import id.my.rgmtrv.lithium_alt.util.ThemeUtils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BooksAdapter extends RecyclerView.Adapter<BooksAdapter.ViewHolder> {
    public static final int LAYOUT_GRID = 0;
    public static final int LAYOUT_LIST = 1;
    private AppCompatActivity mActivity;
    private Cursor mCursor;
    private boolean mDarkMode;
    private boolean mFreeformMultiSelect;
    private RequestManager mGlide;
    private int mLayoutMode;
    private ActionMode mMultiChoiceActionMode;
    private ActionModeMultiCallback mMultiChoiceModeListener;
    private boolean mMultiSelect;
    private OnItemClickListener mOnItemClickListener;
    private Pattern mSearchPattern;
    private String mSearchQuery;
    private CursorIndexContainer mIndexes = new CursorIndexContainer();
    private List<Long> mCheckedItemIds = new ArrayList();
    private List<Long> mMultiSelectCancelledIds = new ArrayList();

    public interface OnItemClickListener {
        void onItemClick(View view, long j);
    }

    public BooksAdapter(AppCompatActivity appCompatActivity, OnItemClickListener onItemClickListener, ActionModeMultiCallback actionModeMultiCallback) {
        this.mActivity = appCompatActivity;
        this.mOnItemClickListener = onItemClickListener;
        this.mMultiChoiceModeListener = actionModeMultiCallback;
        this.mDarkMode = ThemeUtils.isInDarkMode(appCompatActivity);
        this.mGlide = Glide.with((FragmentActivity) this.mActivity);
        setHasStableIds(true);
    }

    public void swapCursor(Cursor cursor) {
        Cursor cursor2 = this.mCursor;
        if (cursor2 != null) {
            cursor2.close();
        }
        this.mCursor = cursor;
        if (cursor != null) {
            this.mIndexes.id = cursor.getColumnIndexOrThrow("_id");
            this.mIndexes.title = cursor.getColumnIndexOrThrow(BooksTable.COLUMN_TITLE);
            this.mIndexes.creator = cursor.getColumnIndexOrThrow(BooksTable.COLUMN_CREATOR);
            this.mIndexes.cover = cursor.getColumnIndexOrThrow(BooksTable.COLUMN_COVER);
            this.mIndexes.coverBackground = cursor.getColumnIndexOrThrow(BooksTable.COLUMN_COVER_BACKGROUND);
        }
        if (this.mMultiChoiceActionMode != null) {
            if (cursor == null) {
                endMultiSelect();
                return;
            }
            ArrayList arrayList = new ArrayList();
            while (this.mCursor.moveToNext()) {
                arrayList.add(Long.valueOf(this.mCursor.getLong(this.mIndexes.id)));
            }
            Iterator<Long> it = this.mCheckedItemIds.iterator();
            while (it.hasNext()) {
                if (!arrayList.contains(it.next())) {
                    it.remove();
                }
            }
            if (this.mCheckedItemIds.size() == 0) {
                endMultiSelect();
            }
        }
    }

    public void setLayoutMode(int i) {
        this.mLayoutMode = i;
        notifyDataSetChanged();
    }

    private Spannable highlightSearchQuery(String str) {
        Spannable spannableNewSpannable = Spannable.Factory.getInstance().newSpannable(str);
        Matcher matcher = this.mSearchPattern.matcher(str);
        while (matcher.find()) {
            spannableNewSpannable.setSpan(new StyleSpan(1), matcher.start(), matcher.end(), 0);
        }
        return spannableNewSpannable;
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public ViewHolder onCreateViewHolder(ViewGroup viewGroup, int i) {
        return new ViewHolder(LayoutInflater.from(this.mActivity).inflate(this.mLayoutMode == 0 ? R.layout.books_grid_item : R.layout.books_list_item, viewGroup, false));
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemViewType(int i) {
        return this.mLayoutMode == 0 ? 0 : 1;
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public void onBindViewHolder(ViewHolder viewHolder, int i) {
        if (!this.mCursor.moveToPosition(i)) {
            throw new IllegalStateException("Couldn't move cursor to position " + i + "(cursor size=" + this.mCursor.getCount() + ")");
        }
        String string = this.mCursor.getString(this.mIndexes.title);
        String string2 = this.mCursor.getString(this.mIndexes.creator);
        if (string2 == null) {
            string2 = this.mActivity.getString(R.string.book_no_creator);
        }
        String str = this.mSearchQuery;
        if (str != null && !TextUtils.isEmpty(str.trim())) {
            viewHolder.titleView.setText(highlightSearchQuery(string));
            viewHolder.creatorView.setText(highlightSearchQuery(string2));
        } else {
            viewHolder.titleView.setText(string);
            viewHolder.creatorView.setText(string2);
        }
        String string3 = this.mCursor.getString(this.mIndexes.cover);
        int color = this.mCursor.getInt(this.mIndexes.coverBackground);
        int color2 = -1;
        if (this.mDarkMode) {
            color = ContextCompat.getColor(this.mActivity, R.color.book_item_background_color);
        } else if (color == 0) {
            color2 = ContextCompat.getColor(this.mActivity, R.color.black_high);
            color = -986896;
        }
        int iRgb = Color.rgb((int) (Color.red(color) * 0.8f), (int) (Color.green(color) * 0.8f), (int) (Color.blue(color) * 0.8f));
        if (string3 != null) {
            this.mGlide.load(string3).transition(DrawableTransitionOptions.withCrossFade(100)).into(viewHolder.coverView);
        } else {
            this.mGlide.clear(viewHolder.coverView);
            viewHolder.coverView.setImageBitmap(null);
        }
        if (this.mLayoutMode == 0) {
            viewHolder.titleView.setTextColor(color2);
            viewHolder.creatorView.setTextColor(color2);
            viewHolder.footerView.setBackgroundColor(color);
        } else if (this.mDarkMode) {
            viewHolder.footerView.setBackgroundColor(color);
        }
        viewHolder.coverContainerView.setBackgroundColor(iRgb);
        viewHolder.noCoverView.setVisibility(string3 != null ? 8 : 0);
        boolean zContains = this.mCheckedItemIds.contains(Long.valueOf(this.mCursor.getLong(this.mIndexes.id)));
        if (zContains != viewHolder.itemView.isActivated()) {
            if (viewHolder.itemView.getWindowVisibility() == 0) {
                viewHolder.setChecked(zContains);
            } else {
                viewHolder.setCheckedInstant(zContains);
            }
        }
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemCount() {
        Cursor cursor = this.mCursor;
        if (cursor != null) {
            return cursor.getCount();
        }
        return 0;
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public long getItemId(int i) {
        if (!this.mCursor.moveToPosition(i)) {
            throw new IllegalStateException("Couldn't move cursor to position " + i + "(cursor size=" + this.mCursor.getCount() + ")");
        }
        return this.mCursor.getLong(this.mIndexes.id);
    }

    public ArrayList<Long> getCheckedItemIds() {
        return new ArrayList<>(this.mCheckedItemIds);
    }

    public void setFreeformMultiSelect(boolean z) {
        if (z) {
            if (this.mMultiSelect) {
                if (this.mFreeformMultiSelect) {
                    return;
                } else {
                    endMultiSelect();
                }
            }
            this.mMultiSelectCancelledIds = new ArrayList();
            this.mMultiSelect = true;
            this.mFreeformMultiSelect = true;
            return;
        }
        endMultiSelect();
    }

    public void endMultiSelect() {
        if (this.mMultiSelect) {
            ActionMode actionMode = this.mMultiChoiceActionMode;
            if (actionMode != null) {
                actionMode.finish();
                this.mMultiChoiceActionMode = null;
            }
            if (this.mCheckedItemIds.size() > 0) {
                this.mMultiSelectCancelledIds = new ArrayList(this.mCheckedItemIds);
                this.mCheckedItemIds.clear();
                notifyDataSetChanged();
            }
            this.mMultiSelect = false;
            this.mFreeformMultiSelect = false;
        }
    }

    public void restoreSelectionState(List<Long> list) {
        this.mMultiSelect = true;
        this.mCheckedItemIds = list;
        ActionMode actionModeStartSupportActionMode = this.mActivity.startSupportActionMode(this.mMultiChoiceModeListener);
        this.mMultiChoiceActionMode = actionModeStartSupportActionMode;
        ActionModeMultiCallback actionModeMultiCallback = this.mMultiChoiceModeListener;
        if (actionModeMultiCallback != null) {
            actionModeMultiCallback.onCheckedItemsChanged(actionModeStartSupportActionMode);
        }
    }

    public void selectAll() {
        if (this.mCursor.getCount() == 0) {
            return;
        }
        this.mCheckedItemIds.clear();
        this.mCursor.moveToPosition(-1);
        while (this.mCursor.moveToNext()) {
            this.mCheckedItemIds.add(Long.valueOf(this.mCursor.getLong(this.mIndexes.id)));
        }
        if (!this.mMultiSelect) {
            this.mMultiSelect = true;
            this.mMultiChoiceActionMode = this.mActivity.startSupportActionMode(this.mMultiChoiceModeListener);
        }
        ActionModeMultiCallback actionModeMultiCallback = this.mMultiChoiceModeListener;
        if (actionModeMultiCallback != null) {
            actionModeMultiCallback.onCheckedItemsChanged(this.mMultiChoiceActionMode);
        }
        notifyDataSetChanged();
    }

    public void setSearchQuery(String str) {
        this.mSearchQuery = str;
        if (str != null) {
            this.mSearchPattern = Pattern.compile(Pattern.quote(str), 66);
        }
    }

    public class ViewHolder extends RecyclerView.ViewHolder implements View.OnClickListener, View.OnLongClickListener {
        public View coverContainerView;
        public ImageView coverView;
        public TextView creatorView;
        public View footerView;
        public View noCoverView;
        public View selectedCheck;
        public View selectedView;
        public TextView titleView;

        public ViewHolder(View view) {
            super(view);
            this.titleView = (TextView) view.findViewById(R.id.title);
            this.creatorView = (TextView) view.findViewById(R.id.creator);
            this.coverContainerView = view.findViewById(R.id.cover_container);
            this.coverView = (ImageView) view.findViewById(R.id.cover);
            this.noCoverView = view.findViewById(R.id.noCover);
            this.footerView = view.findViewById(R.id.footer);
            this.selectedView = view.findViewById(R.id.selected_scrim);
            this.selectedCheck = view.findViewById(R.id.selected_check);
            view.setOnClickListener(this);
            view.setOnLongClickListener(this);
        }

        @Override // android.view.View.OnClickListener
        public void onClick(View view) {
            if (BooksAdapter.this.mMultiSelect) {
                setCheckedAndChangeState(!BooksAdapter.this.mCheckedItemIds.contains(Long.valueOf(getItemId())));
                if (BooksAdapter.this.mCheckedItemIds.size() != 0 || BooksAdapter.this.mFreeformMultiSelect) {
                    return;
                }
                BooksAdapter.this.endMultiSelect();
                return;
            }
            BooksAdapter.this.mOnItemClickListener.onItemClick(view, getItemId());
        }

        @Override // android.view.View.OnLongClickListener
        public boolean onLongClick(View view) {
            if (BooksAdapter.this.mMultiSelect) {
                return false;
            }
            BooksAdapter booksAdapter = BooksAdapter.this;
            booksAdapter.mMultiChoiceActionMode = booksAdapter.mActivity.startSupportActionMode(BooksAdapter.this.mMultiChoiceModeListener);
            BooksAdapter.this.mMultiSelectCancelledIds = new ArrayList();
            BooksAdapter.this.mMultiSelect = true;
            setCheckedAndChangeState(true);
            return true;
        }

        public void setChecked(boolean z) {
            this.itemView.setActivated(z);
            animateCheckedState(z);
        }

        public void setCheckedAndChangeState(boolean z) {
            if (z) {
                BooksAdapter.this.mCheckedItemIds.add(Long.valueOf(getItemId()));
            } else {
                BooksAdapter.this.mCheckedItemIds.remove(Long.valueOf(getItemId()));
            }
            setChecked(z);
            if (BooksAdapter.this.mMultiChoiceModeListener != null) {
                BooksAdapter.this.mMultiChoiceModeListener.onCheckedItemsChanged(BooksAdapter.this.mMultiChoiceActionMode);
            }
        }

        public void animateCheckedState(boolean z) {
            TimeInterpolator fastOutLinearInInterpolator;
            if (z) {
                fastOutLinearInInterpolator = new LinearOutSlowInInterpolator();
            } else {
                fastOutLinearInInterpolator = new FastOutLinearInInterpolator();
            }
            if (z) {
                this.selectedView.animate().cancel();
                this.selectedView.setVisibility(0);
                this.selectedView.setAlpha(0.0f);
                this.selectedView.animate().alpha(1.0f).setDuration(150L).setInterpolator(fastOutLinearInInterpolator).setListener(null);
                this.selectedCheck.animate().cancel();
                this.selectedCheck.setVisibility(0);
                this.selectedCheck.setScaleX(0.0f);
                this.selectedCheck.setScaleY(0.0f);
                this.selectedCheck.setAlpha(0.0f);
                this.selectedCheck.animate().scaleX(1.0f).scaleY(1.0f).alpha(1.0f).setDuration(150L).setInterpolator(fastOutLinearInInterpolator).setListener(null);
                return;
            }
            this.selectedView.animate().cancel();
            this.selectedView.animate().alpha(0.0f).setDuration(80L).setInterpolator(fastOutLinearInInterpolator).setListener(new AnimatorListenerAdapter() { 
                @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
                public void onAnimationEnd(Animator animator) {
                    ViewHolder.this.selectedView.setVisibility(8);
                }
            });
            this.selectedCheck.animate().cancel();
            this.selectedCheck.animate().scaleX(0.0f).scaleY(0.0f).alpha(1.0f).setDuration(80L).setInterpolator(fastOutLinearInInterpolator).setListener(new AnimatorListenerAdapter() { 
                @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
                public void onAnimationEnd(Animator animator) {
                    ViewHolder.this.selectedCheck.setVisibility(8);
                }
            });
        }

        public void resetCheckedProperties() {
            this.selectedView.animate().cancel();
            this.selectedView.setAlpha(1.0f);
            this.selectedCheck.animate().cancel();
            this.selectedCheck.setScaleX(1.0f);
            this.selectedCheck.setScaleY(1.0f);
        }

        public void setCheckedInstant(boolean z) {
            this.itemView.setActivated(z);
            resetCheckedProperties();
            this.selectedView.setVisibility(z ? 0 : 8);
            this.selectedCheck.setVisibility(z ? 0 : 8);
        }
    }

    private static class CursorIndexContainer {
        int cover;
        int coverBackground;
        int creator;
        int id;
        int title;

        private CursorIndexContainer() {
        }
    }
}
