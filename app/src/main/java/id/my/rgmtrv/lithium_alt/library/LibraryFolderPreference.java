package id.my.rgmtrv.lithium_alt.library;

import android.content.Context;
import android.content.Intent;
import android.util.AttributeSet;
import androidx.preference.Preference;
import id.my.rgmtrv.lithium_alt.R;
import java.util.List;

public class LibraryFolderPreference extends Preference {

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
        setTitle(R.string.pref_library_folder_title);
        setOnPreferenceClickListener(new OnPreferenceClickListener() {
            @Override
            public boolean onPreferenceClick(Preference preference) {
                Context ctx = getContext();
                ctx.startActivity(new Intent(ctx, LibraryFoldersActivity.class));
                return true;
            }
        });
        updateSummary();
    }

    public void updateSummary() {
        List<LibraryFolder> folders = LibraryFolderRepository.getFolders(getContext());
        if (folders.isEmpty()) {
            setSummary(R.string.pref_library_folder_none);
        } else if (folders.size() == 1) {
            setSummary(folders.get(0).getDisplayName());
        } else {
            setSummary(folders.size() + " folders configured");
        }
    }

    @Override
    public void onAttached() {
        super.onAttached();
        updateSummary();
    }
}
