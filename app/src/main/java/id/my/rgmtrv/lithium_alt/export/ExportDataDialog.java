package id.my.rgmtrv.lithium_alt.export;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.database.Cursor;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import id.my.rgmtrv.lithium_alt.R;
import id.my.rgmtrv.lithium_alt.db.BooksTable;
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider;

public class ExportDataDialog extends DialogFragment implements DialogInterface.OnClickListener, CompoundButton.OnCheckedChangeListener {
    private static final String EXTRA_BOOK_ID = "book_id";
    private static final String TAG = "ExportDataDialog";
    private long mBookId;
    private String mBookTitle;
    private CheckBox mExportBookmarksCheck;
    private RadioGroup mExportFormatGroup;
    private CheckBox mExportHighlightsCheck;

    @Override // androidx.fragment.app.DialogFragment, androidx.fragment.app.Fragment
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.mBookId = getArguments().getLong("book_id");
        Cursor cursorQuery = DatabaseProvider.getDatabase(requireContext()).query(BooksTable.TABLE_NAME, new String[]{BooksTable.COLUMN_TITLE}, "_id=?", new String[]{Long.toString(this.mBookId)}, null, null, null);
        if (cursorQuery.moveToNext()) {
            this.mBookTitle = cursorQuery.getString(0);
        } else {
            dismiss();
        }
        cursorQuery.close();
    }

    @Override // androidx.fragment.app.DialogFragment
    public Dialog onCreateDialog(Bundle bundle) {
        View viewInflate = LayoutInflater.from(getActivity()).inflate(R.layout.dialog_export, (ViewGroup) null, false);
        ((TextView) viewInflate.findViewById(R.id.book_title)).setText(this.mBookTitle);
        CheckBox checkBox = (CheckBox) viewInflate.findViewById(R.id.data_highlights);
        this.mExportHighlightsCheck = checkBox;
        checkBox.setOnCheckedChangeListener(this);
        CheckBox checkBox2 = (CheckBox) viewInflate.findViewById(R.id.data_bookmarks);
        this.mExportBookmarksCheck = checkBox2;
        checkBox2.setOnCheckedChangeListener(this);
        this.mExportHighlightsCheck.setChecked(true);
        this.mExportBookmarksCheck.setChecked(true);
        RadioGroup radioGroup = (RadioGroup) viewInflate.findViewById(R.id.format_group);
        this.mExportFormatGroup = radioGroup;
        radioGroup.check(R.id.format_html);
        return new AlertDialog.Builder(getActivity()).setTitle(R.string.export_dialog_title).setView(viewInflate).setPositiveButton(R.string.export_dialog_ok, this).setNegativeButton(R.string.export_dialog_cancel, (DialogInterface.OnClickListener) null).create();
    }

    @Override // android.content.DialogInterface.OnClickListener
    public void onClick(DialogInterface dialogInterface, int i) {
        ExportDataFormatter htmlExportDataFormatter;
        Context context = getContext();
        if (context == null) {
            return;
        }
        if (this.mExportFormatGroup.getCheckedRadioButtonId() == R.id.format_txt) {
            htmlExportDataFormatter = new PlainTextExportDataFormatter();
        } else {
            htmlExportDataFormatter = new HtmlExportDataFormatter();
        }
        new ExportDataTask(context, htmlExportDataFormatter, this.mBookId, this.mBookTitle, DatabaseProvider.getDatabase(context), this.mExportHighlightsCheck.isChecked(), this.mExportBookmarksCheck.isChecked()).executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR, new Void[0]);
    }

    public static ExportDataDialog newInstance(long j) {
        ExportDataDialog exportDataDialog = new ExportDataDialog();
        Bundle bundle = new Bundle();
        bundle.putLong("book_id", j);
        exportDataDialog.setArguments(bundle);
        return exportDataDialog;
    }

    @Override // android.widget.CompoundButton.OnCheckedChangeListener
    public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
        AlertDialog alertDialog = (AlertDialog) getDialog();
        if (alertDialog == null) {
            return;
        }
        alertDialog.getButton(-1).setEnabled(this.mExportHighlightsCheck.isChecked() || this.mExportBookmarksCheck.isChecked());
    }
}
