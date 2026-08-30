package id.my.rgmtrv.lithium_alt.library;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import id.my.rgmtrv.lithium_alt.R;
import id.my.rgmtrv.lithium_alt.exceptions.EncryptedBookException;
import id.my.rgmtrv.lithium_alt.exceptions.MalformedBookException;
import id.my.rgmtrv.lithium_alt.util.HtmlCompat;
import id.my.rgmtrv.lithium_alt.util.Utils;

public class LibraryUpdateReportDialog extends DialogFragment {
    private LibraryUpdate.Result mResult;

    @Override // androidx.fragment.app.DialogFragment, androidx.fragment.app.Fragment
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.mResult = (LibraryUpdate.Result) getArguments().getSerializable("result");
    }

    @Override // androidx.fragment.app.DialogFragment
    public Dialog onCreateDialog(Bundle bundle) {
        View viewInflate = LayoutInflater.from(getActivity()).inflate(R.layout.dialog_library_update_report, (ViewGroup) null, false);
        ((ListView) viewInflate.findViewById(R.id.files)).setAdapter((ListAdapter) new Adapter());
        return new AlertDialog.Builder(getActivity()).setTitle(getResources().getQuantityString(R.plurals.library_update_failed_details_title, this.mResult.failedCount, Integer.valueOf(this.mResult.failedCount))).setView(viewInflate).setPositiveButton(R.string.library_update_failed_details_close, (DialogInterface.OnClickListener) null).create();
    }

    
    public String getReasonString(LibraryUpdate.FailedBook failedBook) {
        String strSubstring = failedBook.filename;
        int iLastIndexOf = strSubstring.lastIndexOf(47);
        if (iLastIndexOf > -1) {
            strSubstring = strSubstring.substring(iLastIndexOf + 1);
        }
        String str = "<b>" + strSubstring + "</b>";
        if (failedBook.exception instanceof MalformedBookException) {
            return getString(R.string.library_update_failed_details_malformed, str);
        }
        if (failedBook.exception instanceof EncryptedBookException) {
            return getString(R.string.library_update_failed_details_encrypted, str);
        }
        return getString(R.string.library_update_failed_details_other, str);
    }

    private String trimToPath(String str) {
        return str.substring(0, str.lastIndexOf("/") + 1);
    }

    public static LibraryUpdateReportDialog newInstance(LibraryUpdate.Result result) {
        LibraryUpdateReportDialog libraryUpdateReportDialog = new LibraryUpdateReportDialog();
        Bundle bundle = new Bundle();
        bundle.putSerializable("result", result);
        libraryUpdateReportDialog.setArguments(bundle);
        return libraryUpdateReportDialog;
    }

    private class Adapter extends BaseAdapter {
        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return 0L;
        }

        private Adapter() {
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return LibraryUpdateReportDialog.this.mResult.failedBooks.size();
        }

        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return LibraryUpdateReportDialog.this.mResult.failedBooks.get(i);
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            if (view == null) {
                view = LayoutInflater.from(LibraryUpdateReportDialog.this.getActivity()).inflate(R.layout.dialog_library_update_report_item, viewGroup, false);
            }
            TextView textView = (TextView) view.findViewById(R.id.text);
            TextView textView2 = (TextView) view.findViewById(R.id.location);
            LibraryUpdate.FailedBook failedBook = LibraryUpdateReportDialog.this.mResult.failedBooks.get(i);
            textView.setText(HtmlCompat.fromHtml(LibraryUpdateReportDialog.this.getReasonString(failedBook)));
            textView2.setText(Utils.getPathFromUrl(failedBook.filename));
            return view;
        }
    }
}
