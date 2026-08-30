package id.my.rgmtrv.lithium_alt;

import android.content.Context;
import android.content.DialogInterface;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.core.view.ViewCompat;
import androidx.cursoradapter.widget.CursorAdapter;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;
import id.my.rgmtrv.lithium_alt.book.Book;
import id.my.rgmtrv.lithium_alt.book.TocEntry;
import id.my.rgmtrv.lithium_alt.db.AnnotationsTable;
import id.my.rgmtrv.lithium_alt.db.BookmarksTable;
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider;
import id.my.rgmtrv.lithium_alt.model.BookmarkManager;
import id.my.rgmtrv.lithium_alt.ui.TocListAdapter;
import id.my.rgmtrv.lithium_alt.util.Utils;
import com.google.android.material.tabs.TabLayout;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class ReaderDrawerFragment extends Fragment implements AdapterView.OnItemClickListener, TabLayout.OnTabSelectedListener, TocListAdapter.OnClickListener {
    private AnnotationsListAdapter mAnnotationsListAdapter;
    private ListView mAnnotationsListView;
    private View mAnnotationsTabContainer;
    private Book mBook;
    private long mBookId;
    private BookmarksListAdapter mBookmarksListAdapter;
    private ListView mBookmarksListView;
    private View mBookmarksTabContainer;
    private TocEntry mCurrentEntry;
    private SQLiteDatabase mDatabase;
    private Listener mListener;
    private ViewPager mPager;
    private View mTocEmptyView;
    private TocListAdapter mTocListAdapter;
    private RecyclerView mTocListView;
    private View mTocTabContainer;

    public interface Listener {
        void onDrawerDeleteAnnotation(long j);

        void onDrawerInvalidatedBookmark();

        void onDrawerSelectedAnnotation(long j, String str, String str2);

        void onDrawerSelectedBookmark(String str);

        void onDrawerSelectedChapter(TocEntry tocEntry);
    }

    @Override // com.google.android.material.tabs.TabLayout.BaseOnTabSelectedListener
    public void onTabReselected(TabLayout.Tab tab) {
    }

    @Override // com.google.android.material.tabs.TabLayout.BaseOnTabSelectedListener
    public void onTabUnselected(TabLayout.Tab tab) {
    }

    @Override // androidx.fragment.app.Fragment
    public View onCreateView(LayoutInflater layoutInflater, ViewGroup viewGroup, Bundle bundle) {
        View viewInflate = layoutInflater.inflate(R.layout.fragment_reader_drawer, viewGroup, false);
        Context context = layoutInflater.getContext();
        this.mDatabase = DatabaseProvider.getDatabase(context);
        ViewCompat.setElevation(viewInflate.findViewById(R.id.tabs_container), Utils.dpToPx(context, 1));
        TabLayout tabLayout = (TabLayout) viewInflate.findViewById(R.id.tabs);
        tabLayout.addOnTabSelectedListener((TabLayout.OnTabSelectedListener) this);
        ViewPager viewPager = (ViewPager) viewInflate.findViewById(R.id.pager);
        this.mPager = viewPager;
        viewPager.setAdapter(new TabsAdapter());
        tabLayout.setupWithViewPager(this.mPager);
        tabLayout.removeAllTabs();
        tabLayout.addTab(tabLayout.newTab().setIcon(getTabIcon(context, R.drawable.ic_tab_contents)));
        tabLayout.addTab(tabLayout.newTab().setIcon(getTabIcon(context, R.drawable.ic_tab_annotations)));
        tabLayout.addTab(tabLayout.newTab().setIcon(getTabIcon(context, R.drawable.ic_tab_bookmarks)));
        View viewInflate2 = layoutInflater.inflate(R.layout.fragment_reader_drawer_contents, (ViewGroup) null, false);
        this.mTocTabContainer = viewInflate2;
        RecyclerView recyclerView = (RecyclerView) viewInflate2.findViewById(R.id.contents_list);
        this.mTocListView = recyclerView;
        recyclerView.setHasFixedSize(true);
        this.mTocListView.setLayoutManager(new LinearLayoutManager(context, 1, false));
        this.mTocEmptyView = this.mTocTabContainer.findViewById(R.id.empty);
        TocListAdapter tocListAdapter = new TocListAdapter(context, this);
        this.mTocListAdapter = tocListAdapter;
        this.mTocListView.setAdapter(tocListAdapter);
        View viewInflate3 = layoutInflater.inflate(R.layout.fragment_reader_drawer_annotations, (ViewGroup) null, false);
        this.mAnnotationsTabContainer = viewInflate3;
        ListView listView = (ListView) viewInflate3.findViewById(R.id.annotations_list);
        this.mAnnotationsListView = listView;
        listView.setEmptyView(this.mAnnotationsTabContainer.findViewById(R.id.empty));
        AnnotationsListAdapter annotationsListAdapter = new AnnotationsListAdapter(layoutInflater.getContext(), null);
        this.mAnnotationsListAdapter = annotationsListAdapter;
        this.mAnnotationsListView.setAdapter((ListAdapter) annotationsListAdapter);
        View viewInflate4 = layoutInflater.inflate(R.layout.fragment_reader_drawer_bookmarks, (ViewGroup) null, false);
        this.mBookmarksTabContainer = viewInflate4;
        ListView listView2 = (ListView) viewInflate4.findViewById(R.id.bookmarks_list);
        this.mBookmarksListView = listView2;
        listView2.setEmptyView(this.mBookmarksTabContainer.findViewById(R.id.empty));
        BookmarksListAdapter bookmarksListAdapter = new BookmarksListAdapter(layoutInflater.getContext(), null);
        this.mBookmarksListAdapter = bookmarksListAdapter;
        this.mBookmarksListView.setAdapter((ListAdapter) bookmarksListAdapter);
        return viewInflate;
    }

    private Drawable getTabIcon(Context context, int i) {
        Drawable drawable = ContextCompat.getDrawable(context, i);
        if (drawable == null) {
            return null;
        }
        return DrawableCompat.wrap(drawable);
    }

    @Override // androidx.fragment.app.Fragment
    public void onDestroy() {
        super.onDestroy();
        this.mAnnotationsListAdapter.changeCursor(null);
        this.mBookmarksListAdapter.changeCursor(null);
    }

    public void setBook(Book book, long j) {
        this.mBook = book;
        this.mBookId = j;
        List<TocEntry> tocEntries = book.getTocEntries();
        this.mTocListAdapter.setEntries(tocEntries);
        this.mTocEmptyView.setVisibility(tocEntries.size() == 0 ? 0 : 8);
        updateAnnotations();
        updateBookmarks();
    }

    public void setListener(Listener listener) {
        this.mListener = listener;
    }

    public void updateAnnotations() {
        this.mAnnotationsListAdapter.changeCursor(this.mDatabase.query(AnnotationsTable.TABLE_NAME, new String[]{"_id", "created_date", AnnotationsTable.COLUMN_TEXT, "section_title", AnnotationsTable.COLUMN_COLOR, "url", AnnotationsTable.COLUMN_RANGE, AnnotationsTable.COLUMN_NOTE}, "book_id=?", new String[]{String.valueOf(this.mBookId)}, null, null, null));
    }

    public void updateBookmarks() {
        this.mBookmarksListAdapter.changeCursor(this.mDatabase.query(BookmarksTable.TABLE_NAME, new String[]{"_id", "section_title", "timestamp", BookmarksTable.COLUMN_PAGE, "position"}, "book_id=?", new String[]{String.valueOf(this.mBookId)}, null, null, null));
        this.mBookmarksListAdapter.notifyDataSetChanged();
    }

    public void setSelectedChapter(final TocEntry tocEntry) {
        if (tocEntry != this.mCurrentEntry) {
            this.mCurrentEntry = tocEntry;
            this.mTocListAdapter.setCurrentEntry(tocEntry);
            this.mTocListView.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$setSelectedChapter$0$ReaderDrawerFragment(tocEntry);
                }
            });
        }
    }

    public  void lambda$setSelectedChapter$0$ReaderDrawerFragment(TocEntry tocEntry) {
        LinearLayoutManager linearLayoutManager = (LinearLayoutManager) this.mTocListView.getLayoutManager();
        int finalPosition = this.mTocListAdapter.getFinalPosition(tocEntry);
        if (finalPosition < linearLayoutManager.findFirstCompletelyVisibleItemPosition() || finalPosition > linearLayoutManager.findLastCompletelyVisibleItemPosition()) {
            linearLayoutManager.scrollToPositionWithOffset(finalPosition, 0);
        }
    }

    @Override // android.widget.AdapterView.OnItemClickListener
    public void onItemClick(AdapterView<?> adapterView, View view, int i, long j) {
        if (adapterView == this.mAnnotationsListView) {
            Cursor cursor = this.mAnnotationsListAdapter.getCursor();
            if (cursor.moveToPosition(i)) {
                this.mListener.onDrawerSelectedAnnotation(j, cursor.getString(5), cursor.getString(6));
                return;
            }
            return;
        }
        if (adapterView == this.mBookmarksListView) {
            Cursor cursor2 = this.mBookmarksListAdapter.getCursor();
            if (cursor2.moveToPosition(i)) {
                this.mListener.onDrawerSelectedBookmark(cursor2.getString(4));
            }
        }
    }

    @Override // id.my.rgmtrv.lithium_alt.ui.TocListAdapter.OnClickListener
    public void onTocEntryClick(TocEntry tocEntry) {
        this.mListener.onDrawerSelectedChapter(tocEntry);
    }

    public void setInset(int i, int i2) {
        View view = getView();
        if (view != null) {
            view.findViewById(R.id.tabs_container).setPadding(0, i, 0, 0);
            this.mTocListView.setPadding(0, 0, 0, i2);
            this.mAnnotationsListView.setPadding(0, 0, 0, i2);
            this.mBookmarksListView.setPadding(0, 0, 0, i2);
        }
    }

    @Override // com.google.android.material.tabs.TabLayout.BaseOnTabSelectedListener
    public void onTabSelected(TabLayout.Tab tab) {
        ViewPager viewPager = this.mPager;
        if (viewPager != null) {
            viewPager.setCurrentItem(tab.getPosition());
        }
    }

    
    public void showBookmarkMenu(final long j, View view) {
        PopupMenu popupMenu = new PopupMenu(getActivity(), view);
        popupMenu.inflate(R.menu.reader_drawer_bookmark_more);
        popupMenu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() { 
            @Override // androidx.appcompat.widget.PopupMenu.OnMenuItemClickListener
            public final boolean onMenuItemClick(MenuItem menuItem) {
                return lambda$showBookmarkMenu$1$ReaderDrawerFragment(j, menuItem);
            }
        });
        popupMenu.show();
    }

    public  boolean lambda$showBookmarkMenu$1$ReaderDrawerFragment(long j, MenuItem menuItem) {
        if (menuItem.getItemId() != R.id.remove) {
            return true;
        }
        new BookmarkManager(this.mDatabase).deleteBookmark(j);
        updateBookmarks();
        this.mListener.onDrawerInvalidatedBookmark();
        return true;
    }

    
    public void showAnnotationMenu(final long j, View view, final String str) {
        PopupMenu popupMenu = new PopupMenu(getActivity(), view);
        popupMenu.inflate(R.menu.reader_drawer_annotation_more);
        MenuItem menuItemFindItem = popupMenu.getMenu().findItem(R.id.notes);
        if (menuItemFindItem != null && str == null) {
            menuItemFindItem.setVisible(false);
        }
        popupMenu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() { 
            @Override // androidx.appcompat.widget.PopupMenu.OnMenuItemClickListener
            public final boolean onMenuItemClick(MenuItem menuItem) {
                return lambda$showAnnotationMenu$2$ReaderDrawerFragment(j, str, menuItem);
            }
        });
        popupMenu.show();
    }

    public  boolean lambda$showAnnotationMenu$2$ReaderDrawerFragment(long j, String str, MenuItem menuItem) {
        int itemId = menuItem.getItemId();
        if (itemId == R.id.notes) {
            showAnnotationNotes(getActivity(), str);
            return true;
        }
        if (itemId != R.id.remove) {
            return true;
        }
        this.mListener.onDrawerDeleteAnnotation(j);
        return true;
    }

    private void showAnnotationNotes(Context context, String str) {
        View viewInflate = LayoutInflater.from(context).inflate(R.layout.dialog_notes_view, (ViewGroup) null);
        ((TextView) viewInflate.findViewById(R.id.notes)).setText(str);
        new AlertDialog.Builder(context).setView(viewInflate).setPositiveButton(R.string.annotations_notes_dialog_ok, (DialogInterface.OnClickListener) null).show();
    }

    
    class AnnotationsListAdapter extends CursorAdapter {
        public AnnotationsListAdapter(Context context, Cursor cursor) {
            super(context, cursor, 0);
        }

        @Override // androidx.cursoradapter.widget.CursorAdapter
        public View newView(Context context, Cursor cursor, ViewGroup viewGroup) {
            return LayoutInflater.from(context).inflate(R.layout.annotations_list_item, viewGroup, false);
        }

        @Override // androidx.cursoradapter.widget.CursorAdapter
        public void bindView(View view, Context context, Cursor cursor) {
            TextView textView = (TextView) view.findViewById(R.id.title);
            TextView textView2 = (TextView) view.findViewById(R.id.desc);
            ImageButton imageButton = (ImageButton) view.findViewById(R.id.menu);
            View viewFindViewById = view.findViewById(R.id.notes_container);
            TextView textView3 = (TextView) view.findViewById(R.id.notes);
            final int position = cursor.getPosition();
            final long j = cursor.getLong(0);
            String string = cursor.getString(2);
            String string2 = cursor.getString(3);
            int i = cursor.getInt(4);
            final String string3 = cursor.getString(7);
            if (string2 == null) {
                string2 = ReaderDrawerFragment.this.mBook.getTitle();
            }
            textView.setText(string2);
            if (string == null) {
                string = ReaderDrawerFragment.this.getString(R.string.annotations_text_unavailable);
            }
            textView2.setText(string);
            ImageView imageView = (ImageView) view.findViewById(R.id.color_block);
            int i2 = (-16777216) | i;
            GradientDrawable gradientDrawable = (GradientDrawable) ContextCompat.getDrawable(context, R.drawable.annotation_color).mutate();
            gradientDrawable.setColor(i2);
            gradientDrawable.setStroke(Utils.dpToPx(context, 1), ColorUtils.compositeColors(ContextCompat.getColor(context, R.color.color_circle_stroke_overlay), i2));
            imageView.setImageDrawable(gradientDrawable);
            viewFindViewById.setVisibility(string3 != null ? 0 : 8);
            textView3.setText(string3);
            imageButton.setOnClickListener(new View.OnClickListener() { 
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    lambda$bindView$0$ReaderDrawerFragment$AnnotationsListAdapter(j, string3, view2);
                }
            });
            view.setOnClickListener(new View.OnClickListener() { 
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    lambda$bindView$1$ReaderDrawerFragment$AnnotationsListAdapter(position, j, view2);
                }
            });
        }

        public  void lambda$bindView$0$ReaderDrawerFragment$AnnotationsListAdapter(long j, String str, View view) {
            ReaderDrawerFragment.this.showAnnotationMenu(j, view, str);
        }

        public  void lambda$bindView$1$ReaderDrawerFragment$AnnotationsListAdapter(int i, long j, View view) {
            ReaderDrawerFragment readerDrawerFragment = ReaderDrawerFragment.this;
            readerDrawerFragment.onItemClick(readerDrawerFragment.mAnnotationsListView, view, i, j);
        }
    }

    
    class BookmarksListAdapter extends CursorAdapter {
        public BookmarksListAdapter(Context context, Cursor cursor) {
            super(context, cursor, 0);
        }

        @Override // androidx.cursoradapter.widget.CursorAdapter
        public View newView(Context context, Cursor cursor, ViewGroup viewGroup) {
            return LayoutInflater.from(context).inflate(R.layout.bookmarks_list_item, viewGroup, false);
        }

        @Override // androidx.cursoradapter.widget.CursorAdapter
        public void bindView(View view, Context context, Cursor cursor) {
            TextView textView = (TextView) view.findViewById(R.id.title);
            TextView textView2 = (TextView) view.findViewById(R.id.desc);
            ImageButton imageButton = (ImageButton) view.findViewById(R.id.menu);
            final int position = cursor.getPosition();
            final long j = cursor.getLong(0);
            String string = cursor.getString(1);
            String str = SimpleDateFormat.getDateInstance(1).format(new Date(cursor.getLong(2)));
            int i = cursor.getInt(3) + 1;
            textView.setText(string);
            if (i != -1) {
                textView2.setText(context.getString(R.string.bookmark_detail_line, Integer.valueOf(i), str));
            } else {
                textView2.setText(str);
            }
            imageButton.setOnClickListener(new View.OnClickListener() { 
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    lambda$bindView$0$ReaderDrawerFragment$BookmarksListAdapter(j, view2);
                }
            });
            view.setOnClickListener(new View.OnClickListener() { 
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    lambda$bindView$1$ReaderDrawerFragment$BookmarksListAdapter(position, j, view2);
                }
            });
        }

        public  void lambda$bindView$0$ReaderDrawerFragment$BookmarksListAdapter(long j, View view) {
            ReaderDrawerFragment.this.showBookmarkMenu(j, view);
        }

        public  void lambda$bindView$1$ReaderDrawerFragment$BookmarksListAdapter(int i, long j, View view) {
            ReaderDrawerFragment readerDrawerFragment = ReaderDrawerFragment.this;
            readerDrawerFragment.onItemClick(readerDrawerFragment.mBookmarksListView, view, i, j);
        }
    }

    private class TabsAdapter extends PagerAdapter {
        @Override // androidx.viewpager.widget.PagerAdapter
        public int getCount() {
            return 3;
        }

        @Override // androidx.viewpager.widget.PagerAdapter
        public boolean isViewFromObject(View view, Object obj) {
            return view == obj;
        }

        private TabsAdapter() {
        }

        @Override // androidx.viewpager.widget.PagerAdapter
        public Object instantiateItem(ViewGroup viewGroup, int i) {
            BaseAdapter baseAdapter;
            View view = null;
            if (i == 0) {
                view = ReaderDrawerFragment.this.mTocTabContainer;
                baseAdapter = null;
            } else if (i == 1) {
                view = ReaderDrawerFragment.this.mAnnotationsTabContainer;
                baseAdapter = ReaderDrawerFragment.this.mAnnotationsListAdapter;
            } else if (i != 2) {
                baseAdapter = null;
            } else {
                view = ReaderDrawerFragment.this.mBookmarksTabContainer;
                baseAdapter = ReaderDrawerFragment.this.mBookmarksListAdapter;
            }
            if (view != null) {
                viewGroup.addView(view);
            }
            if (baseAdapter != null) {
                baseAdapter.notifyDataSetChanged();
            }
            return view;
        }

        @Override // androidx.viewpager.widget.PagerAdapter
        public void destroyItem(ViewGroup viewGroup, int i, Object obj) {
            viewGroup.removeView((View) obj);
        }
    }
}
