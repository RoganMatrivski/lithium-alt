package id.my.rgmtrv.lithium_alt.library;

import android.os.Bundle;
import android.os.Environment;
import android.text.TextUtils;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import androidx.preference.PreferenceDialogFragmentCompat;
import id.my.rgmtrv.lithium_alt.R;
import java.io.File;

public class LibraryFolderPreferenceDialog extends PreferenceDialogFragmentCompat implements CompoundButton.OnCheckedChangeListener {
    private static final String SAVED_PATH_KEY = "saved_path";
    private static final String TAG = "ExportDataDialog";
    private String mPath;
    private EditText mPathView;
    private RadioGroup mSelectionGroup;

    @Override // androidx.preference.PreferenceDialogFragmentCompat, androidx.fragment.app.DialogFragment, androidx.fragment.app.Fragment
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        if (bundle != null) {
            this.mPath = bundle.getString(SAVED_PATH_KEY);
        } else {
            this.mPath = getLibraryFolderPreference().getPath();
        }
    }

    @Override // androidx.preference.PreferenceDialogFragmentCompat
    protected void onBindDialogView(View view) {
        super.onBindDialogView(view);
        RadioGroup radioGroup = (RadioGroup) view.findViewById(R.id.selection);
        this.mSelectionGroup = radioGroup;
        radioGroup.check(this.mPath != null ? R.id.custom : R.id.none);
        ((RadioButton) view.findViewById(R.id.none)).setOnCheckedChangeListener(this);
        ((RadioButton) view.findViewById(R.id.custom)).setOnCheckedChangeListener(this);
        EditText editText = (EditText) view.findViewById(R.id.path);
        this.mPathView = editText;
        String samplePath = this.mPath;
        if (samplePath == null) {
            samplePath = getSamplePath();
        }
        editText.setText(samplePath);
        this.mPathView.setEnabled(this.mPath != null);
    }

    @Override // androidx.preference.PreferenceDialogFragmentCompat, androidx.fragment.app.DialogFragment, androidx.fragment.app.Fragment
    public void onSaveInstanceState(Bundle bundle) {
        super.onSaveInstanceState(bundle);
        bundle.putString(SAVED_PATH_KEY, this.mPath);
    }

    private String getSamplePath() {
        String externalStorageState = Environment.getExternalStorageState();
        if ("mounted".equals(externalStorageState) || "mounted_ro".equals(externalStorageState)) {
            return new File(Environment.getExternalStorageDirectory(), "Books").getAbsolutePath();
        }
        return null;
    }

    @Override // androidx.preference.PreferenceDialogFragmentCompat
    public void onDialogClosed(boolean z) {
        if (z) {
            int checkedRadioButtonId = this.mSelectionGroup.getCheckedRadioButtonId();
            String string = this.mPathView.getText().toString();
            if (checkedRadioButtonId == R.id.none || TextUtils.isEmpty(string)) {
                string = null;
            }
            LibraryFolderPreference libraryFolderPreference = getLibraryFolderPreference();
            if (libraryFolderPreference.callChangeListener(string)) {
                libraryFolderPreference.setPath(string);
            }
        }
    }

    private LibraryFolderPreference getLibraryFolderPreference() {
        return (LibraryFolderPreference) getPreference();
    }

    public static LibraryFolderPreferenceDialog newInstance(String str) {
        LibraryFolderPreferenceDialog libraryFolderPreferenceDialog = new LibraryFolderPreferenceDialog();
        Bundle bundle = new Bundle();
        bundle.putString("key", str);
        libraryFolderPreferenceDialog.setArguments(bundle);
        return libraryFolderPreferenceDialog;
    }

    @Override // android.widget.CompoundButton.OnCheckedChangeListener
    public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
        if (z) {
            if (compoundButton.getId() == R.id.none) {
                this.mPath = null;
                this.mPathView.setEnabled(false);
            } else {
                this.mPath = this.mPathView.getText().toString();
                this.mPathView.setEnabled(true);
            }
        }
    }
}
