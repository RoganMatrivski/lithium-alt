package id.my.rgmtrv.lithium_alt.library;

import android.content.Context;
import android.net.Uri;
import android.provider.DocumentsContract;
import androidx.documentfile.provider.DocumentFile;
import java.io.File;
import java.io.Serializable;

public class LibraryFolder implements Serializable {
    private final long mId;
    private final String mUriOrPath;
    private final String mDisplayName;
    private final boolean mIsSaf;

    public LibraryFolder(long id, String uriOrPath, String displayName, boolean isSaf) {
        this.mId = id;
        this.mUriOrPath = uriOrPath;
        this.mDisplayName = displayName;
        this.mIsSaf = isSaf;
    }

    public long getId() {
        return this.mId;
    }

    public String getUriOrPath() {
        return this.mUriOrPath;
    }

    public String getDisplayName() {
        return this.mDisplayName;
    }

    public boolean isSaf() {
        return this.mIsSaf;
    }

    public static LibraryFolder fromDatabase(long id, String uriOrPath, Context context) {
        if (uriOrPath == null) {
            return null;
        }
        boolean isSaf = uriOrPath.startsWith("content://");
        String displayName;
        if (isSaf) {
            try {
                Uri treeUri = Uri.parse(uriOrPath);
                DocumentFile df = DocumentFile.fromTreeUri(context, treeUri);
                if (df != null && df.getName() != null) {
                    displayName = df.getName();
                } else {
                    String docId = DocumentsContract.getTreeDocumentId(treeUri);
                    int colon = docId.indexOf(':');
                    displayName = colon >= 0 ? docId.substring(colon + 1) : docId;
                }
            } catch (Exception e) {
                displayName = uriOrPath;
            }
        } else {
            File f = new File(uriOrPath);
            displayName = f.getName().isEmpty() ? uriOrPath : f.getName();
        }
        return new LibraryFolder(id, uriOrPath, displayName, isSaf);
    }
}
