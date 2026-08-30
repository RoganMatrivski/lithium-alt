package id.my.rgmtrv.lithium_alt;

import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import id.my.rgmtrv.lithium_alt.util.AppExecutors;
import android.os.Bundle;
import androidx.preference.PreferenceManager;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.CursorAdapter;
import android.widget.EditText;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import id.my.rgmtrv.lithium_alt.db.CategoriesTable;
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider;
import id.my.rgmtrv.lithium_alt.db.SyncBaseColumns;
import id.my.rgmtrv.lithium_alt.model.ProManager;
import id.my.rgmtrv.lithium_alt.sync.SyncUtils;
import id.my.rgmtrv.lithium_alt.util.DrawerAdapterHelper;
import id.my.rgmtrv.lithium_alt.util.adapters.DrawerFooterAdapter;
import id.my.rgmtrv.lithium_alt.util.adapters.MultiAdapter;
import id.my.rgmtrv.lithium_alt.util.adapters.SingleActionAdapter;
import id.my.rgmtrv.lithium_alt.util.adapters.SingleViewAdapter;

public class MainDrawerFragment extends Fragment implements AdapterView.OnItemClickListener {
    private MultiAdapter mAdapter;
    private CategoriesAdapter mCategoriesAdapter;
    private SQLiteDatabase mDatabase;
    private MultiAdapter mFolderSection;
    private FoldersAdapter mFoldersAdapter;
    private Fragment mFragment;
    private int mInset;
    private ListView mListView;
    private Listener mListener;
    private MainAdapter mMainAdapter;
    private SingleActionAdapter mNewCategoryAction;
    private SingleActionAdapter mUpgradeAction;

    public interface Listener {
        void onDrawerItemClicked();

        void switchToFragment(Fragment fragment);
    }

    public interface OnNewCategoryAddedListener {
        void onNewCategoryAdded(long j);
    }

    @Override // androidx.fragment.app.Fragment
    public View onCreateView(LayoutInflater layoutInflater, ViewGroup viewGroup, Bundle bundle) {
        View viewInflate = layoutInflater.inflate(R.layout.fragment_main_drawer, viewGroup, false);
        ListView listView = (ListView) viewInflate.findViewById(R.id.list);
        this.mListView = listView;
        listView.setOnItemClickListener(this);
        Context contextRequireContext = requireContext();
        this.mDatabase = DatabaseProvider.getDatabase(contextRequireContext);
        this.mMainAdapter = new MainAdapter();
        this.mCategoriesAdapter = new CategoriesAdapter(contextRequireContext);
        this.mFoldersAdapter = new FoldersAdapter(contextRequireContext);
        MultiAdapter multiAdapter = new MultiAdapter();
        this.mAdapter = multiAdapter;
        multiAdapter.addAdapter(new SingleViewAdapter(contextRequireContext, R.layout.drawer_header) { 
            @Override // id.my.rgmtrv.lithium_alt.util.adapters.SingleViewAdapter
            public void bindView(View view) {
                super.bindView(view);
                view.setPadding(0, MainDrawerFragment.this.mInset, 0, 0);
                ((TextView) view.findViewById(R.id.title)).setText(ProManager.isUnlocked(MainDrawerFragment.this.getActivity()) ? R.string.app_name_pro : R.string.app_name);
            }
        });
        this.mAdapter.addAdapter(new SingleViewAdapter(contextRequireContext, R.layout.drawer_content_spacing));
        this.mAdapter.addAdapter(this.mMainAdapter);
        this.mAdapter.addAdapter(new SingleViewAdapter(contextRequireContext, R.layout.categories_list_header));
        this.mAdapter.addAdapter(this.mCategoriesAdapter);
        SingleActionAdapter singleActionAdapter = new SingleActionAdapter(contextRequireContext, R.drawable.ic_create_category, R.string.categories_new);
        this.mNewCategoryAction = singleActionAdapter;
        this.mAdapter.addAdapter(singleActionAdapter);
        MultiAdapter multiAdapter2 = new MultiAdapter();
        this.mFolderSection = multiAdapter2;
        multiAdapter2.addAdapter(new SingleViewAdapter(contextRequireContext, R.layout.folders_list_header));
        this.mFolderSection.addAdapter(this.mFoldersAdapter);
        this.mAdapter.addAdapter(this.mFolderSection);
        this.mAdapter.addAdapter(new SingleViewAdapter(contextRequireContext, R.layout.drawer_divider));
        SingleActionAdapter singleActionAdapter2 = new SingleActionAdapter(contextRequireContext, R.drawable.ic_drawer_upgrade, R.string.drawer_upgrade_title);
        this.mUpgradeAction = singleActionAdapter2;
        this.mAdapter.addAdapter(singleActionAdapter2);
        this.mAdapter.addAdapter(new DrawerFooterAdapter(contextRequireContext));
        this.mListView.setAdapter((ListAdapter) this.mAdapter);
        return viewInflate;
    }

    @Override // androidx.fragment.app.Fragment
    public void onResume() {
        super.onResume();
        refresh();
    }

    public void refresh() {
        this.mCategoriesAdapter.changeCursor(this.mDatabase.query(CategoriesTable.TABLE_NAME, new String[]{"_id", "name"}, null, null, null, null, null));
        if (isAdded()) {
            boolean z = PreferenceManager.getDefaultSharedPreferences(getActivity()).getBoolean("folders_in_drawer", false);
            this.mAdapter.setEnabled(this.mFolderSection, z);
            if (z) {
                this.mFoldersAdapter.changeCursor(this.mDatabase.rawQuery("SELECT _id, folder FROM books WHERE hidden=0 GROUP BY folder", null));
            }
            this.mAdapter.setEnabled(this.mUpgradeAction, !ProManager.isUnlocked(getActivity()));
        }
        this.mAdapter.notifyDataSetChanged();
    }

    @Override // androidx.fragment.app.Fragment
    public void onDestroy() {
        super.onDestroy();
        this.mCategoriesAdapter.changeCursor(null);
    }

    public void setListener(Listener listener) {
        this.mListener = listener;
    }

    @Override // android.widget.AdapterView.OnItemClickListener
    public void onItemClick(AdapterView<?> adapterView, View view, int i, long j) {
        MultiAdapter.Projection projection = this.mAdapter.getProjection(i);
        if (projection.adapter == this.mMainAdapter) {
            this.mListener.switchToFragment(new BooksFragment());
        } else if (projection.adapter == this.mCategoriesAdapter) {
            this.mListener.switchToFragment(BooksFragment.newCategoryInstance(j));
        } else if (projection.adapter == this.mNewCategoryAction) {
            showNewCategoryDialog(new OnNewCategoryAddedListener() { 
                @Override // id.my.rgmtrv.lithium_alt.MainDrawerFragment.OnNewCategoryAddedListener
                public final void onNewCategoryAdded(long j2) {
                    lambda$onItemClick$0$MainDrawerFragment(j2);
                }
            });
        } else {
            BaseAdapter baseAdapter = projection.adapter;
            MultiAdapter multiAdapter = this.mFolderSection;
            if (baseAdapter == multiAdapter) {
                MultiAdapter.Projection projection2 = multiAdapter.getProjection(projection.index);
                BaseAdapter baseAdapter2 = projection2.adapter;
                FoldersAdapter foldersAdapter = this.mFoldersAdapter;
                if (baseAdapter2 == foldersAdapter) {
                    this.mListener.switchToFragment(BooksFragment.newFolderInstance(foldersAdapter.getFolderAtIndex(projection2.index)));
                }
            } else if (projection.adapter instanceof DrawerFooterAdapter) {
                BaseActivity baseActivity = (BaseActivity) getActivity();
                int i2 = projection.index;
                if (i2 == 0) {
                    startActivity(new Intent(baseActivity, (Class<?>) SettingsActivity.class));
                } else if (i2 == 1) {
                    baseActivity.showFeedbackDialog();
                }
            } else if (projection.adapter == this.mUpgradeAction) {
                startActivity(ProManager.getUpgradeIntent("drawer"));
            }
        }
        this.mListener.onDrawerItemClicked();
    }

    public  void lambda$onItemClick$0$MainDrawerFragment(long j) {
        if (isAdded()) {
            this.mListener.switchToFragment(BooksFragment.newCategoryInstance(j));
        }
    }

    public void setCurrentFragment(Fragment fragment) {
        this.mFragment = fragment;
        this.mAdapter.notifyDataSetChanged();
    }

    public void setInset(int i) {
        this.mInset = i;
    }

    public void showNewCategoryDialog(final OnNewCategoryAddedListener onNewCategoryAddedListener) {
        View viewInflate = ((LayoutInflater) getActivity().getSystemService("layout_inflater")).inflate(R.layout.dialog_category_name, (ViewGroup) null);
        final EditText editText = (EditText) viewInflate.findViewById(R.id.name);
        final AlertDialog alertDialogCreate = new AlertDialog.Builder(getActivity()).setTitle(R.string.new_category_dialog_title).setNegativeButton(R.string.new_category_dialog_cancel, (DialogInterface.OnClickListener) null).setPositiveButton(R.string.new_category_dialog_ok, new DialogInterface.OnClickListener() { 
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                lambda$showNewCategoryDialog$1$MainDrawerFragment(editText, onNewCategoryAddedListener, dialogInterface, i);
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
                return MainDrawerFragment.lambda$showNewCategoryDialog$2(alertDialogCreate, textView, i, keyEvent);
            }
        });
        alertDialogCreate.show();
        alertDialogCreate.getButton(-1).setEnabled(false);
    }

    public  void lambda$showNewCategoryDialog$1$MainDrawerFragment(EditText editText, OnNewCategoryAddedListener onNewCategoryAddedListener, DialogInterface dialogInterface, int i) {
        String strTrim = editText.getText().toString().trim();
        if (TextUtils.isEmpty(strTrim)) {
            return;
        }
        insertNewCategory(strTrim, onNewCategoryAddedListener);
    }

    static  boolean lambda$showNewCategoryDialog$2(AlertDialog alertDialog, TextView textView, int i, KeyEvent keyEvent) {
        alertDialog.getButton(-1).callOnClick();
        return true;
    }

    
    private void insertNewCategory(final String str, final OnNewCategoryAddedListener onNewCategoryAddedListener) {
        final Context applicationContext = requireContext().getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            ContentValues contentValues = new ContentValues();
            contentValues.put("name", str);
            contentValues.put("created_date", Long.valueOf(System.currentTimeMillis()));
            contentValues.put(SyncBaseColumns._SYNC_ID, SyncUtils.newSyncId());
            final long newId = MainDrawerFragment.this.mDatabase.insert(CategoriesTable.TABLE_NAME, null, contentValues);
            AppExecutors.getInstance().mainThread().execute(() -> {
                SyncUtils.notifyDataTouched(applicationContext);
                MainDrawerFragment.this.refresh();
                if (onNewCategoryAddedListener != null) {
                    onNewCategoryAddedListener.onNewCategoryAdded(newId);
                }
            });
        });
    }

    private class CategoriesAdapter extends CursorAdapter {
        public CategoriesAdapter(Context context) {
            super(context, (Cursor) null, 0);
        }

        @Override // android.widget.CursorAdapter
        public View newView(Context context, Cursor cursor, ViewGroup viewGroup) {
            return DrawerAdapterHelper.inflateView(context, viewGroup);
        }

        @Override // android.widget.CursorAdapter
        public void bindView(View view, Context context, Cursor cursor) {
            boolean z = false;
            long j = cursor.getLong(0);
            String string = cursor.getString(1);
            BooksFragment booksFragment = MainDrawerFragment.this.mFragment instanceof BooksFragment ? (BooksFragment) MainDrawerFragment.this.mFragment : null;
            if (booksFragment != null && booksFragment.getFilter() == 1 && booksFragment.getArguments().getLong(BooksFragment.EXTRA_CATEGORY_ID) == j) {
                z = true;
            }
            DrawerAdapterHelper.bindView(context, view, R.drawable.ic_drawer_label, string, z);
        }
    }

    private class MainAdapter extends BaseAdapter {
        @Override // android.widget.Adapter
        public int getCount() {
            return 1;
        }

        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return null;
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return 0L;
        }

        private MainAdapter() {
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            FragmentActivity activity = MainDrawerFragment.this.getActivity();
            if (view == null) {
                view = DrawerAdapterHelper.inflateView(activity, viewGroup);
            }
            BooksFragment booksFragment = MainDrawerFragment.this.mFragment instanceof BooksFragment ? (BooksFragment) MainDrawerFragment.this.mFragment : null;
            DrawerAdapterHelper.bindView(activity, view, R.drawable.ic_drawer_book, MainDrawerFragment.this.getString(R.string.my_books), booksFragment != null && booksFragment.getFilter() == 0);
            return view;
        }
    }

    private class FoldersAdapter extends CursorAdapter {
        public FoldersAdapter(Context context) {
            super(context, (Cursor) null, 0);
        }

        @Override // android.widget.CursorAdapter
        public View newView(Context context, Cursor cursor, ViewGroup viewGroup) {
            return DrawerAdapterHelper.inflateView(context, viewGroup);
        }

        @Override // android.widget.CursorAdapter
        public void bindView(View view, Context context, Cursor cursor) {
            String string = cursor.getString(1);
            String displayName;
            if (string != null && string.startsWith("content://")) {
                try {
                    android.net.Uri treeUri = android.net.Uri.parse(string);
                    String docId = android.provider.DocumentsContract.getTreeDocumentId(treeUri);
                    int colon = docId.indexOf(':');
                    displayName = colon >= 0 ? docId.substring(colon + 1) : docId;
                } catch (Exception e) {
                    displayName = string;
                }
            } else if (string != null) {
                int lastSlash = string.lastIndexOf("/");
                displayName = lastSlash >= 0 ? string.substring(lastSlash + 1) : string;
            } else {
                displayName = "";
            }
            BooksFragment booksFragment = MainDrawerFragment.this.mFragment instanceof BooksFragment ? (BooksFragment) MainDrawerFragment.this.mFragment : null;
            DrawerAdapterHelper.bindView(context, view, R.drawable.ic_drawer_folder, displayName, booksFragment != null && booksFragment.getFilter() == 2 && string != null && string.equals(booksFragment.getArguments().getString("folder")));
        }

        public String getFolderAtIndex(int i) {
            Cursor cursor = getCursor();
            if (cursor.moveToPosition(i)) {
                return cursor.getString(1);
            }
            return null;
        }
    }
}
