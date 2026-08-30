package id.my.rgmtrv.lithium_alt.library;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.util.Log;
import java.util.ArrayDeque;
import java.util.Deque;

public class SafTreeScanner {
    private static final String TAG = "SafTreeScanner";

    public static class DocumentItem {
        public final Uri uri;
        public final String documentId;
        public final String displayName;
        public final String mimeType;
        public final long lastModified;
        public final long size;

        public DocumentItem(Uri uri, String documentId, String displayName, String mimeType, long lastModified, long size) {
            this.uri = uri;
            this.documentId = documentId;
            this.displayName = displayName;
            this.mimeType = mimeType;
            this.lastModified = lastModified;
            this.size = size;
        }
    }

    public interface DocumentCallback {
        boolean onDocumentFound(DocumentItem document);
    }

    private static final String[] PROJECTION = new String[]{
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            DocumentsContract.Document.COLUMN_SIZE
    };

    public static void scanTree(Context context, Uri treeUri, DocumentCallback callback) {
        ContentResolver resolver = context.getContentResolver();
        String rootDocId;
        try {
            rootDocId = DocumentsContract.getTreeDocumentId(treeUri);
        } catch (Exception e) {
            Log.e(TAG, "Failed to get root tree document ID for " + treeUri, e);
            return;
        }

        Deque<String> dirQueue = new ArrayDeque<>();
        dirQueue.push(rootDocId);

        while (!dirQueue.isEmpty()) {
            String currentDocId = dirQueue.pop();
            Uri childrenUri;
            try {
                childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, currentDocId);
            } catch (Exception e) {
                Log.e(TAG, "Failed to build children URI for docId: " + currentDocId, e);
                continue;
            }

            Cursor cursor = null;
            try {
                cursor = resolver.query(childrenUri, PROJECTION, null, null, null);
                if (cursor == null) {
                    continue;
                }
                int idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID);
                int nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME);
                int mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE);
                int dateIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED);
                int sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE);

                while (cursor.moveToNext()) {
                    String docId = idIdx >= 0 ? cursor.getString(idIdx) : null;
                    if (docId == null) continue;
                    String name = nameIdx >= 0 ? cursor.getString(nameIdx) : "";
                    String mime = mimeIdx >= 0 ? cursor.getString(mimeIdx) : "";
                    long lastMod = dateIdx >= 0 ? cursor.getLong(dateIdx) : 0L;
                    long size = sizeIdx >= 0 ? cursor.getLong(sizeIdx) : 0L;

                    if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                        dirQueue.push(docId);
                    } else if (name != null && name.toLowerCase().endsWith(".epub")) {
                        Uri docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId);
                        DocumentItem item = new DocumentItem(docUri, docId, name, mime, lastMod, size);
                        if (!callback.onDocumentFound(item)) {
                            return;
                        }
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Error querying SAF children for docId: " + currentDocId, e);
            } finally {
                if (cursor != null) {
                    cursor.close();
                }
            }
        }
    }
}
