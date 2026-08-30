package id.my.rgmtrv.lithium_alt.backup;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import androidx.preference.PreferenceManager;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;
import id.my.rgmtrv.lithium_alt.App;
import id.my.rgmtrv.lithium_alt.BaseActivity;
import id.my.rgmtrv.lithium_alt.R;
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider;
import id.my.rgmtrv.lithium_alt.model.ProManager;
import id.my.rgmtrv.lithium_alt.util.AsyncHelper;
import id.my.rgmtrv.lithium_alt.util.adapters.MultiAdapter;
import id.my.rgmtrv.lithium_alt.util.adapters.SingleViewAdapter;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileFilter;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class BackupsActivity extends BaseActivity implements AdapterView.OnItemClickListener {
    private static final int REQUEST_CREATE_BACKUP = 1;
    private static final int REQUEST_RESTORE_BACKUP = 2;
    private static final boolean SHOW_BACKUP_LIST;
    private static final String TAG = "BackupsActivity";
    private static final boolean USE_SAF;
    private MultiAdapter mAdapter;
    private File mBackupFolder;
    private BackupsAdapter mBackupsAdapter;
    private SingleViewAdapter mCreateItem;
    private ListView mListView;
    private SingleViewAdapter mRestoreItem;
    private AsyncHelper mAsync = new AsyncHelper();
    private List<BackupDetail> mBackups = Collections.emptyList();

    private int getErrorMsgFromResult(int i) {
        if (i != 1) {
            return i != 2 ? R.string.backups_restore_err_generic : R.string.backups_restore_err_invalid;
        }
        return R.string.backups_restore_err_too_new;
    }

    static  void lambda$onActivityResult$2(Boolean bool) {
    }

    static {
        USE_SAF = Build.VERSION.SDK_INT >= 30;
        SHOW_BACKUP_LIST = Build.VERSION.SDK_INT < 30;
    }

    @Override // id.my.rgmtrv.lithium_alt.BaseActivity, androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        Uri data;
        super.onCreate(bundle);
        setContentView(R.layout.activity_backups);
        setDisplayUpButton(true);
        MultiAdapter multiAdapter = new MultiAdapter();
        this.mAdapter = multiAdapter;
        multiAdapter.addAdapter(new SingleViewAdapter(this, R.layout.drawer_content_spacing));
        MultiAdapter multiAdapter2 = this.mAdapter;
        SingleViewAdapter singleViewAdapter = new SingleViewAdapter(this, R.layout.backups_create_item) { 
            @Override // id.my.rgmtrv.lithium_alt.util.adapters.SingleViewAdapter, android.widget.BaseAdapter, android.widget.ListAdapter
            public boolean isEnabled(int i) {
                return true;
            }
        };
        this.mCreateItem = singleViewAdapter;
        multiAdapter2.addAdapter(singleViewAdapter);
        if (USE_SAF) {
            MultiAdapter multiAdapter3 = this.mAdapter;
            SingleViewAdapter singleViewAdapter2 = new SingleViewAdapter(this, R.layout.backups_restore_item) { 
                @Override // id.my.rgmtrv.lithium_alt.util.adapters.SingleViewAdapter, android.widget.BaseAdapter, android.widget.ListAdapter
                public boolean isEnabled(int i) {
                    return true;
                }
            };
            this.mRestoreItem = singleViewAdapter2;
            multiAdapter3.addAdapter(singleViewAdapter2);
        }
        if (SHOW_BACKUP_LIST) {
            this.mBackupFolder = new File(Environment.getExternalStorageDirectory(), "LithiumBackups");
            refreshBackups();
            this.mBackupsAdapter = new BackupsAdapter();
            this.mAdapter.addAdapter(new SingleViewAdapter(this, R.layout.backups_local_backups_header));
            this.mAdapter.addAdapter(this.mBackupsAdapter);
        }
        this.mAdapter.addAdapter(new SingleViewAdapter(this, R.layout.backups_notice));
        this.mAdapter.notifyDataSetChanged();
        ListView listView = (ListView) findViewById(R.id.list);
        this.mListView = listView;
        listView.setAdapter((ListAdapter) this.mAdapter);
        this.mListView.setOnItemClickListener(this);
        Intent intent = getIntent();
        if (intent == null || bundle != null || (data = intent.getData()) == null) {
            return;
        }
        showRestoreFromUriDialog(data);
    }

    private void refreshBackups() {
        if (SHOW_BACKUP_LIST) {
            this.mAsync.run(new GetBackupsTask(this.mBackupFolder.getAbsolutePath()), new AsyncHelper.OnDone() { 
                @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.OnDone
                public final void onTaskDone(Object obj) {
                    lambda$refreshBackups$0$BackupsActivity((List) obj);
                }
            });
        }
    }

    public  void lambda$refreshBackups$0$BackupsActivity(List list) {
        if (list == null) {
            return;
        }
        this.mBackups = list;
        this.mAdapter.notifyDataSetChanged();
    }

    @Override // android.widget.AdapterView.OnItemClickListener
    public void onItemClick(AdapterView<?> adapterView, View view, int i, long j) {
        MultiAdapter.Projection projection = this.mAdapter.getProjection(i);
        if (projection.adapter == this.mCreateItem) {
            if (USE_SAF) {
                startActivityForResult(new Intent("android.intent.action.CREATE_DOCUMENT").addCategory("android.intent.category.OPENABLE").setType("application/octet-stream").putExtra("android.intent.extra.TITLE", genBackupName()), 1);
                return;
            } else {
                this.mAsync.run(new BackupTask(this, DatabaseProvider.getDatabase(this), new File(this.mBackupFolder, genBackupName()).getAbsolutePath()), new AsyncHelper.OnDone() { 
                    @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.OnDone
                    public final void onTaskDone(Object obj) {
                        lambda$onItemClick$1$BackupsActivity((Boolean) obj);
                    }
                });
                return;
            }
        }
        if (projection.adapter == this.mRestoreItem && USE_SAF) {
            startActivityForResult(new Intent("android.intent.action.OPEN_DOCUMENT").addCategory("android.intent.category.OPENABLE").setType("application/octet-stream"), 2);
        }
    }

    public  void lambda$onItemClick$1$BackupsActivity(Boolean bool) {
        refreshBackups();
        this.mAdapter.notifyDataSetChanged();
    }

    @Override // androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        if (i == 1 && i2 == -1 && intent != null) {
            Uri data = intent.getData();
            if (data == null) {
                return;
            }
            this.mAsync.run(new BackupTask(this, DatabaseProvider.getDatabase(this), data), new AsyncHelper.OnDone() { 
                @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.OnDone
                public final void onTaskDone(Object obj) {
                    BackupsActivity.lambda$onActivityResult$2((Boolean) obj);
                }
            });
            return;
        }
        if (i == 2 && i2 == -1 && intent != null) {
            Uri data2 = intent.getData();
            if (data2 == null) {
                return;
            }
            showRestoreFromUriDialog(data2);
            return;
        }
        super.onActivityResult(i, i2, intent);
    }

    
    public void onBackupClicked(BackupDetail backupDetail) {
        showRestoreDialog(backupDetail);
    }

    
    public void onBackupLongClicked(BackupDetail backupDetail) {
        showDeleteDialog(backupDetail);
    }

    
    public void onBackupShare(BackupDetail backupDetail) {
        Intent intent = new Intent("android.intent.action.SEND");
        intent.putExtra("android.intent.extra.STREAM", FileProvider.getUriForFile(this, App.FILE_PROVIDER, new File(backupDetail.path)));
        intent.setType("application/octet-stream");
        if (intent.resolveActivity(getPackageManager()) != null) {
            startActivity(Intent.createChooser(intent, getString(R.string.backups_share_title)));
        }
    }

    private void showRestoreDialog(final BackupDetail backupDetail) {
        new AlertDialog.Builder(this).setTitle(getString(R.string.backups_restore_dialog_title, new Object[]{backupDetail.name})).setMessage(R.string.backups_restore_dialog_message).setPositiveButton(R.string.backups_restore_dialog_ok, new DialogInterface.OnClickListener() { 
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                lambda$showRestoreDialog$3$BackupsActivity(backupDetail, dialogInterface, i);
            }
        }).setNegativeButton(R.string.backups_restore_dialog_cancel, (DialogInterface.OnClickListener) null).show();
    }

    public  void lambda$showRestoreDialog$3$BackupsActivity(BackupDetail backupDetail, DialogInterface dialogInterface, int i) {
        doRestore(backupDetail);
    }

    private void showDeleteDialog(final BackupDetail backupDetail) {
        new AlertDialog.Builder(this).setMessage(getString(R.string.backups_delete_dialog_message, new Object[]{backupDetail.name})).setPositiveButton(R.string.backups_delete_dialog_ok, new DialogInterface.OnClickListener() { 
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                lambda$showDeleteDialog$4$BackupsActivity(backupDetail, dialogInterface, i);
            }
        }).setNegativeButton(R.string.backups_delete_dialog_cancel, (DialogInterface.OnClickListener) null).show();
    }

    public  void lambda$showDeleteDialog$4$BackupsActivity(BackupDetail backupDetail, DialogInterface dialogInterface, int i) {
        doDelete(backupDetail);
    }

    private void doRestore(BackupDetail backupDetail) {
        this.mAsync.run(new RestoreTask(DatabaseProvider.getDatabase(this), backupDetail.path, ProManager.isUnlocked(this)), obj -> handleRestoreResult(((Integer) obj).intValue()));
    }

    private void resetSettingsAfterRestore() {
        PreferenceManager.getDefaultSharedPreferences(this).edit().putInt("filter", 0).putLong("current_theme", 0L).apply();
    }

    private void doDelete(BackupDetail backupDetail) {
        this.mAsync.run(new DeleteTask(backupDetail.path), new AsyncHelper.OnDone() { 
            @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.OnDone
            public final void onTaskDone(Object obj) {
                lambda$doDelete$5$BackupsActivity((Boolean) obj);
            }
        });
    }

    public  void lambda$doDelete$5$BackupsActivity(Boolean bool) {
        if (bool.booleanValue()) {
            refreshBackups();
        }
    }

    private String genBackupName() {
        return new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(new Date()) + ".libak";
    }

    private void showRestoreFromUriDialog(final Uri uri) {
        new AlertDialog.Builder(this).setTitle(getString(R.string.backups_restore_unknown_dialog_title)).setMessage(R.string.backups_restore_dialog_message).setPositiveButton(R.string.backups_restore_dialog_ok, new DialogInterface.OnClickListener() { 
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                lambda$showRestoreFromUriDialog$6$BackupsActivity(uri, dialogInterface, i);
            }
        }).setNegativeButton(R.string.backups_restore_dialog_cancel, (DialogInterface.OnClickListener) null).show();
    }

    public  void lambda$showRestoreFromUriDialog$6$BackupsActivity(Uri uri, DialogInterface dialogInterface, int i) {
        doRestoreFromUri(uri);
    }

    private void doRestoreFromUri(Uri uri) {
        this.mAsync.run(new RestoreFromUriTask(DatabaseProvider.getDatabase(this), uri, getApplicationContext(), ProManager.isUnlocked(this)), obj -> handleRestoreResult(((Integer) obj).intValue()));
    }

    
    public void handleRestoreResult(int i) {
        if (i == 0) {
            resetSettingsAfterRestore();
            BackupEvents.notifyBackupRestored();
            Toast.makeText(this, R.string.backups_restore_done, 0).show();
        } else {
            if (isFinishing()) {
                return;
            }
            new AlertDialog.Builder(this).setMessage(getErrorMsgFromResult(i)).setPositiveButton(R.string.backups_restore_err_dialog_ok, (DialogInterface.OnClickListener) null).show();
        }
    }

    private static class BackupTask extends AsyncHelper.Task<Boolean> {
        private final Context mContext;
        private final SQLiteDatabase mDatabase;
        private final String mPath;
        private final Uri mUri;

        public BackupTask(Context context, SQLiteDatabase sQLiteDatabase, String str) {
            this.mContext = context.getApplicationContext();
            this.mDatabase = sQLiteDatabase;
            this.mPath = str;
            this.mUri = null;
        }

        public BackupTask(Context context, SQLiteDatabase sQLiteDatabase, Uri uri) {
            this.mContext = context.getApplicationContext();
            this.mDatabase = sQLiteDatabase;
            this.mPath = null;
            this.mUri = uri;
        }

        
        @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.Task
        public Boolean run() {
            if (this.mPath != null) {
                try (FileOutputStream fileOutputStream = new FileOutputStream(this.mPath)) {
                    return Boolean.valueOf(Backups.createBackup(this.mDatabase, fileOutputStream));
                } catch (IOException e) {
                    e.printStackTrace();
                    return false;
                }
            }
            try (OutputStream outputStreamOpenOutputStream = this.mContext.getContentResolver().openOutputStream(this.mUri, "w")) {
                if (outputStreamOpenOutputStream == null) {
                    return false;
                }
                return Boolean.valueOf(Backups.createBackup(this.mDatabase, outputStreamOpenOutputStream));
            } catch (IOException e2) {
                e2.printStackTrace();
                return false;
            }
        }
    }

    private static class RestoreTask extends AsyncHelper.Task<Integer> {
        private final SQLiteDatabase mDatabase;
        private final boolean mIsPro;
        private final String mPath;

        public RestoreTask(SQLiteDatabase sQLiteDatabase, String str, boolean z) {
            this.mDatabase = sQLiteDatabase;
            this.mPath = str;
            this.mIsPro = z;
        }

        
        @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.Task
        public Integer run() {
            return Integer.valueOf(Backups.restoreBackup(this.mPath, this.mDatabase, this.mIsPro));
        }
    }

    private static class RestoreFromUriTask extends AsyncHelper.Task<Integer> {
        private final Context mContext;
        private final SQLiteDatabase mDatabase;
        private final boolean mIsPro;
        private final Uri mUri;

        public RestoreFromUriTask(SQLiteDatabase sQLiteDatabase, Uri uri, Context context, boolean z) {
            this.mDatabase = sQLiteDatabase;
            this.mUri = uri;
            this.mContext = context;
            this.mIsPro = z;
        }

        
        @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.Task
        public Integer run() {
            String strSaveUriToFile = saveUriToFile(this.mUri);
            if (strSaveUriToFile == null) {
                Log.e(BackupsActivity.TAG, "saveUriToFile failed.");
                return 3;
            }
            try {
                return Integer.valueOf(Backups.restoreBackup(strSaveUriToFile, this.mDatabase, this.mIsPro));
            } catch (Exception e) {
                Log.e(BackupsActivity.TAG, "Exception restoring backup", e);
                return 3;
            } finally {
                new File(strSaveUriToFile).delete();
            }
        }

        private String saveUriToFile(Uri uri) {
            try {
                File tempFile = File.createTempFile("temp_backup_", null, this.mContext.getCacheDir());
                try (InputStream in = this.mContext.getContentResolver().openInputStream(uri);
                     OutputStream out = new FileOutputStream(tempFile)) {
                    if (in == null) {
                        Log.e(BackupsActivity.TAG, "Null input stream");
                        tempFile.delete();
                        return null;
                    }
                    byte[] buffer = new byte[4096];
                    int len;
                    while ((len = in.read(buffer)) != -1) {
                        out.write(buffer, 0, len);
                    }
                    return tempFile.getAbsolutePath();
                }
            } catch (Exception e) {
                Log.e(BackupsActivity.TAG, "Failed to save uri to file", e);
                return null;
            }
        }
    }

    
    static class GetBackupsTask extends AsyncHelper.Task<List<BackupDetail>> {
        private static final FileFilter FILENAME_FILTER = new FileFilter() { 
            @Override // java.io.FileFilter
            public final boolean accept(File file) {
                return file.getName().endsWith(".libak");
            }
        };
        private final String mFolderPath;

        public GetBackupsTask(String str) {
            this.mFolderPath = str;
        }

        @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.Task
        public List<BackupDetail> run() {
            File file = new File(this.mFolderPath);
            if (!file.exists() && !file.mkdirs()) {
                Log.e(BackupsActivity.TAG, "Failed to make folder");
                return Collections.emptyList();
            }
            ArrayList arrayList = new ArrayList();
            collectBackupsFromFolder(file, arrayList);
            String externalStorageState = Environment.getExternalStorageState();
            if ("mounted".equals(externalStorageState) || "mounted_ro".equals(externalStorageState)) {
                collectBackupsFromFolder(Environment.getExternalStorageDirectory(), arrayList);
                collectBackupsFromFolder(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), arrayList);
            }
            Collections.sort(arrayList, new Comparator() { 
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    return BackupsActivity.GetBackupsTask.lambda$run$1((BackupsActivity.BackupDetail) obj, (BackupsActivity.BackupDetail) obj2);
                }
            });
            return arrayList;
        }

        static  int lambda$run$1(BackupDetail backupDetail, BackupDetail backupDetail2) {
            return -backupDetail.name.compareToIgnoreCase(backupDetail2.name);
        }

        private void collectBackupsFromFolder(File file, List<BackupDetail> list) {
            if (!file.isDirectory()) {
                Log.e(BackupsActivity.TAG, this.mFolderPath + " is not a folder");
                return;
            }
            File[] fileArrListFiles = file.listFiles(FILENAME_FILTER);
            if (fileArrListFiles == null) {
                return;
            }
            for (File file2 : fileArrListFiles) {
                BackupDetail backupDetail = new BackupDetail();
                backupDetail.path = file2.getAbsolutePath();
                backupDetail.name = file2.getName();
                list.add(backupDetail);
            }
        }
    }

    private static class DeleteTask extends AsyncHelper.Task<Boolean> {
        private final String mPath;

        public DeleteTask(String str) {
            this.mPath = str;
        }

        
        @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.Task
        public Boolean run() {
            return Boolean.valueOf(new File(this.mPath).delete());
        }
    }

    
    static class BackupDetail {
        String name;
        String path;

        private BackupDetail() {
        }
    }

    
    class BackupsAdapter extends BaseAdapter {
        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return null;
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return 0L;
        }

        private BackupsAdapter() {
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return BackupsActivity.this.mBackups.size();
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            if (view == null) {
                view = LayoutInflater.from(BackupsActivity.this).inflate(R.layout.backups_list_item, viewGroup, false);
            }
            View viewFindViewById = view.findViewById(R.id.name_container);
            TextView textView = (TextView) view.findViewById(R.id.name);
            final BackupDetail backupDetail = (BackupDetail) BackupsActivity.this.mBackups.get(i);
            textView.setText(backupDetail.name);
            viewFindViewById.setOnClickListener(new View.OnClickListener() { 
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    lambda$getView$0$BackupsActivity$BackupsAdapter(backupDetail, view2);
                }
            });
            viewFindViewById.setOnLongClickListener(new View.OnLongClickListener() { 
                @Override // android.view.View.OnLongClickListener
                public final boolean onLongClick(View view2) {
                    return lambda$getView$1$BackupsActivity$BackupsAdapter(backupDetail, view2);
                }
            });
            view.findViewById(R.id.share).setOnClickListener(new View.OnClickListener() { 
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    lambda$getView$2$BackupsActivity$BackupsAdapter(backupDetail, view2);
                }
            });
            return view;
        }

        public  void lambda$getView$0$BackupsActivity$BackupsAdapter(BackupDetail backupDetail, View view) {
            BackupsActivity.this.onBackupClicked(backupDetail);
        }

        public  boolean lambda$getView$1$BackupsActivity$BackupsAdapter(BackupDetail backupDetail, View view) {
            BackupsActivity.this.onBackupLongClicked(backupDetail);
            return true;
        }

        public  void lambda$getView$2$BackupsActivity$BackupsAdapter(BackupDetail backupDetail, View view) {
            BackupsActivity.this.onBackupShare(backupDetail);
        }
    }
}
