package id.my.rgmtrv.lithium_alt.library;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.AttributeSet;
import androidx.preference.DialogPreference;
import id.my.rgmtrv.lithium_alt.R;
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider;
import id.my.rgmtrv.lithium_alt.db.LibraryFoldersTable;

public class LibraryFolderPreference extends DialogPreference {
    private SQLiteDatabase mDb;
    private String mPath;

    public LibraryFolderPreference(Context context, AttributeSet attributeSet, int i, int i2) {
        super(context, attributeSet, i, i2);
        init();
    }

    public LibraryFolderPreference(Context context, AttributeSet attributeSet, int i) {
        super(context, attributeSet, i);
        init();
    }

    public LibraryFolderPreference(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        init();
    }

    public LibraryFolderPreference(Context context) {
        super(context);
        init();
    }

    private void init() {
        setPersistent(false);
        setDialogLayoutResource(R.layout.dialog_library_folder);
        setDialogTitle(R.string.pref_library_folder_title);
        setPositiveButtonText(R.string.pref_library_folder_save);
        setNegativeButtonText(R.string.pref_library_folder_cancel);
        SQLiteDatabase database = DatabaseProvider.getDatabase(getContext());
        this.mDb = database;
        Cursor cursorRawQuery = database.rawQuery("SELECT folder FROM library_folders", null);
        if (cursorRawQuery.moveToFirst()) {
            this.mPath = cursorRawQuery.getString(0);
        } else {
            this.mPath = null;
        }
        cursorRawQuery.close();
        updateSummary();
    }

    public void setPath(String str) {
        if (str != null) {
            ContentValues contentValues = new ContentValues();
            contentValues.put("folder", str);
            String str2 = this.mPath;
            if (str2 != null && !str.equals(str2)) {
                this.mDb.update(LibraryFoldersTable.TABLE_NAME, contentValues, null, null);
            } else {
                this.mDb.insert(LibraryFoldersTable.TABLE_NAME, null, contentValues);
            }
        } else if (this.mPath != null) {
            this.mDb.delete(LibraryFoldersTable.TABLE_NAME, null, null);
        }
        this.mPath = str;
        updateSummary();
        LibraryUpdate.cancelCurrentUpdate();
    }

    private void updateSummary() {
        String string = this.mPath;
        if (string == null) {
            string = getContext().getString(R.string.pref_library_folder_none);
        }
        setSummary(string);
    }

    public String getPath() {
        return this.mPath;
    }
}
