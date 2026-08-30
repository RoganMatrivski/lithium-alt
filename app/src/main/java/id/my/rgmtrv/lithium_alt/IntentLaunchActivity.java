package id.my.rgmtrv.lithium_alt;

import android.app.ProgressDialog;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;
import id.my.rgmtrv.lithium_alt.db.BooksTable;
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider;
import id.my.rgmtrv.lithium_alt.library.LibraryManager;
import id.my.rgmtrv.lithium_alt.sync.SyncManager;
import id.my.rgmtrv.lithium_alt.sync.SyncRunner;
import id.my.rgmtrv.lithium_alt.util.AsyncHelper;
import id.my.rgmtrv.lithium_alt.util.Utils;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class IntentLaunchActivity extends BaseActivity {
    private static final String TAG = "IntentLaunchActivity";
    private AsyncHelper mAsync = new AsyncHelper();

    @Override // id.my.rgmtrv.lithium_alt.BaseActivity, androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        if (bundle != null) {
            finish();
            return;
        }
        Intent intent = getIntent();
        if (intent == null || !"android.intent.action.VIEW".equals(intent.getAction())) {
            finish();
            return;
        }
        Uri data = intent.getData();
        if (data == null) {
            finish();
            return;
        }
        String filePathFromUri = getFilePathFromUri(data);
        if (filePathFromUri != null && startWithFilePath(filePathFromUri)) {
            finish();
            return;
        }
        try (InputStream inputStream = getContentResolver().openInputStream(data)) {
            if (inputStream == null) {
                finish();
                Toast.makeText(this, R.string.intent_launch_cant_open_book_invalid_stream, Toast.LENGTH_SHORT).show();
                return;
            }
            String strMd5Hex = Utils.md5Hex(new BufferedInputStream(inputStream));
            if (startWithHash(strMd5Hex)) {
                finish();
            } else {
                scanAndStart(filePathFromUri, data, strMd5Hex);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error handling intent uri", e);
            finish();
            Toast.makeText(this, R.string.intent_launch_cant_open_book_invalid_stream, Toast.LENGTH_SHORT).show();
        }
    }

    private void scanAndStart(String str, Uri uri, String str2) {
        final ProgressDialog progressDialog = new ProgressDialog(this);
        progressDialog.setMessage(getString(R.string.intent_launch_scanning));
        progressDialog.show();
        this.mAsync.run(new AddToLibraryTask(this, str, uri, str2), new AsyncHelper.OnDone() { 
            @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.OnDone
            public final void onTaskDone(Object obj) {
                lambda$scanAndStart$0$IntentLaunchActivity(progressDialog, (LibraryManager.ScanResult) obj);
            }
        });
    }

    public  void lambda$scanAndStart$0$IntentLaunchActivity(ProgressDialog progressDialog, LibraryManager.ScanResult scanResult) {
        try {
            progressDialog.dismiss();
        } catch (IllegalArgumentException unused) {
        }
        if (scanResult != null && scanResult.exception == null) {
            startWithId(scanResult.id, false);
        } else {
            Toast.makeText(this, R.string.intent_launch_cant_open_book_load_failed, 0).show();
        }
        finish();
    }

    private boolean startWithFilePath(String str) {
        Cursor cursorQuery = DatabaseProvider.getDatabase(this).query(BooksTable.TABLE_NAME, new String[]{"_id"}, "file_path=?", new String[]{str}, null, null, null);
        boolean zStartWithId = cursorQuery.moveToFirst() ? startWithId(cursorQuery.getLong(0), true) : false;
        cursorQuery.close();
        return zStartWithId;
    }

    private boolean startWithHash(String str) {
        Cursor cursorQuery = DatabaseProvider.getDatabase(this).query(BooksTable.TABLE_NAME, new String[]{"_id"}, "hash=?", new String[]{str}, null, null, null);
        boolean zStartWithId = cursorQuery.moveToFirst() ? startWithId(cursorQuery.getLong(0), true) : false;
        cursorQuery.close();
        return zStartWithId;
    }

    private boolean startWithId(long j, boolean z) {
        if (z) {
            SQLiteDatabase database = DatabaseProvider.getDatabase(this);
            Cursor cursorQuery = database.query(BooksTable.TABLE_NAME, new String[]{"hidden"}, "_id=?", new String[]{String.valueOf(j)}, null, null, null);
            if (cursorQuery.moveToFirst()) {
                if (cursorQuery.getInt(0) == 1) {
                    cursorQuery.close();
                    if (database.delete(BooksTable.TABLE_NAME, "_id=?", new String[]{String.valueOf(j)}) == 1) {
                        return false;
                    }
                    Log.e(TAG, "Failed to delete book entry to re-add.");
                    return true;
                }
            }
            cursorQuery.close();
        }
        startActivity(new Intent(this, (Class<?>) ReaderActivity.class).setFlags(67108864).putExtra("book_id", j).putExtra(ReaderActivity.EXTRA_LAUNCH_SOURCE, ReaderActivity.LAUNCH_SOURCE_INTENT));
        return true;
    }

    private String getFilePathFromUri(Uri uri) {
        if (SettingsHtmlActivity.EXTRA_FILE.equals(uri.getScheme())) {
            return uri.getPath();
        }
        String string = null;
        if (!"media".equals(uri.getAuthority())) {
            return null;
        }
        try {
            Cursor cursorQuery = getContentResolver().query(uri, new String[]{"_data"}, null, null, null);
            if (cursorQuery != null) {
                if (cursorQuery.moveToFirst() && cursorQuery.getColumnCount() > 0) {
                    string = cursorQuery.getString(0);
                }
                cursorQuery.close();
            }
        } catch (SecurityException unused) {
        }
        return string;
    }

    private static class AddToLibraryTask extends AsyncHelper.Task<LibraryManager.ScanResult> {
        private Context mContext;
        private String mFilePath;
        private String mHash;
        private Uri mUri;

        public AddToLibraryTask(Context context, String str, Uri uri, String str2) {
            this.mContext = context.getApplicationContext();
            this.mFilePath = str;
            this.mUri = uri;
            this.mHash = str2;
        }

        
        @Override // id.my.rgmtrv.lithium_alt.util.AsyncHelper.Task
        public LibraryManager.ScanResult run() {
            SQLiteDatabase database = DatabaseProvider.getDatabase(this.mContext);
            LibraryManager libraryManager = new LibraryManager(this.mContext, database);
            String str = this.mFilePath;
            if (str != null) {
                return libraryManager.scanBook(str, 0, this.mHash, System.currentTimeMillis());
            }
            Uri uri = this.mUri;
            if (uri == null) {
                return null;
            }
            String strSaveUriToFile = saveUriToFile(uri);
            if (strSaveUriToFile == null) {
                Log.e(IntentLaunchActivity.TAG, "Copy failed.");
                return null;
            }
            LibraryManager.ScanResult scanResultScanBook = libraryManager.scanBook(strSaveUriToFile, 1, this.mHash, System.currentTimeMillis());
            if (scanResultScanBook.exception == null && SyncManager.getInstance(this.mContext).isEnabled()) {
                SyncRunner.softSync(this.mContext, database);
            }
            return scanResultScanBook;
        }

        private String saveUriToFile(Uri uri) {
            try {
                File tempFile = File.createTempFile("copied_", ".epub", this.mContext.getFilesDir());
                try (InputStream in = this.mContext.getContentResolver().openInputStream(uri);
                     OutputStream out = new FileOutputStream(tempFile)) {
                    if (in == null) {
                        Log.e(IntentLaunchActivity.TAG, "Null input stream");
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
                Log.e(IntentLaunchActivity.TAG, "Failed to save uri to file", e);
                return null;
            }
        }
    }
}
