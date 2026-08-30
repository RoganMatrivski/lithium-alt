package id.my.rgmtrv.lithium_alt.export;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.util.Log;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;
import id.my.rgmtrv.lithium_alt.App;
import id.my.rgmtrv.lithium_alt.R;
import id.my.rgmtrv.lithium_alt.db.AnnotationsTable;
import id.my.rgmtrv.lithium_alt.db.BookmarksTable;
import id.my.rgmtrv.lithium_alt.util.AppExecutors;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.lang.ref.WeakReference;

public class ExportDataTask {
    public static final int RES_ERR_ANNOTATIONS_NEED_UPGRADE = 1;
    public static final int RES_ERR_OTHER = 2;
    public static final int RES_OK = 0;
    private static final String TAG = "ExportDataTask";
    private long mBookId;
    private String mBookTitle;
    private boolean mBookmarks;
    private Context mContext;
    private WeakReference<Context> mContextToLaunch;
    private SQLiteDatabase mDb;
    private ExportDataFormatter mFormatter;
    private boolean mHighlights;

    public ExportDataTask(Context context, ExportDataFormatter exportDataFormatter, long j, String str, SQLiteDatabase sQLiteDatabase, boolean z, boolean z2) {
        this.mContext = context.getApplicationContext();
        this.mContextToLaunch = new WeakReference<>(context);
        this.mFormatter = exportDataFormatter;
        this.mBookId = j;
        this.mBookTitle = str;
        this.mDb = sQLiteDatabase;
        this.mHighlights = z;
        this.mBookmarks = z2;
    }

    public void execute() {
        AppExecutors.getInstance().diskIO().execute(() -> {
            Result result = doInBackground();
            AppExecutors.getInstance().mainThread().execute(() -> onPostExecute(result));
        });
    }

    public Result doInBackground() {
        Cursor cursor = null;
        Cursor cursorQuery2 = null;
        SQLiteDatabase sQLiteDatabase = this.mDb;
        try {
            if (this.mHighlights) {
                cursor = sQLiteDatabase.query(AnnotationsTable.TABLE_NAME, null, "book_id=?", new String[]{String.valueOf(this.mBookId)}, null, null, null);
                int columnIndexOrThrow = cursor.getColumnIndexOrThrow(AnnotationsTable.COLUMN_TEXT);
                while (cursor.moveToNext()) {
                    if (cursor.getString(columnIndexOrThrow) == null) {
                        return new Result(1);
                    }
                }
                cursor.moveToPosition(-1);
            }
            if (this.mBookmarks) {
                cursorQuery2 = sQLiteDatabase.query(BookmarksTable.TABLE_NAME, null, "book_id=?", new String[]{String.valueOf(this.mBookId)}, null, null, null);
            }
            File exportDir = new File(this.mContext.getFilesDir(), "export");
            if (!exportDir.exists() && !exportDir.mkdirs()) {
                Log.e(TAG, "Failed to make export folder");
                return new Result(2);
            }
            File file2 = new File(exportDir, this.mBookTitle + "." + this.mFormatter.getFileExtension());
            try (FileOutputStream fos = new FileOutputStream(file2.getAbsolutePath());
                 OutputStreamWriter writer = new OutputStreamWriter(fos)) {
                this.mFormatter.format(this.mContext, this.mBookTitle, cursor, cursorQuery2, writer);
                return new Result(FileProvider.getUriForFile(this.mContext, App.FILE_PROVIDER, file2));
            } catch (IOException e) {
                Log.e(TAG, "Error formatting/writing export file", e);
                return new Result(2);
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
            if (cursorQuery2 != null) {
                cursorQuery2.close();
            }
        }
    }

    public void onPostExecute(Result result) {
        Context context = this.mContextToLaunch.get();
        if (context == null) {
            return;
        }
        if (result.uri == null) {
            if (result.error == 1) {
                new AlertDialog.Builder(context).setMessage(R.string.export_failed_annotations_need_upgrade).setPositiveButton(R.string.export_failed_ok, (DialogInterface.OnClickListener) null).show();
                return;
            } else {
                new AlertDialog.Builder(context).setMessage(R.string.export_failed_unknown).setPositiveButton(R.string.export_failed_ok, (DialogInterface.OnClickListener) null).show();
                return;
            }
        }
        Intent intent = new Intent("android.intent.action.SEND");
        intent.setType(this.mFormatter.getMimeType());
        intent.putExtra("android.intent.extra.STREAM", result.uri);
        context.startActivity(intent);
    }

    public static class Result {
        public int error;
        public Uri uri;

        public Result(Uri uri) {
            this.uri = uri;
        }

        public Result(int i) {
            this.error = i;
        }
    }
}
