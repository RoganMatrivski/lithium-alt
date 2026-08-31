package id.my.rgmtrv.lithium_alt.library

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import java.util.ArrayDeque

object SafTreeScanner {
    private const val TAG = "SafTreeScanner"

    data class DocumentItem(
        @JvmField val uri: Uri,
        @JvmField val documentId: String,
        @JvmField val displayName: String,
        @JvmField val mimeType: String,
        @JvmField val lastModified: Long,
        @JvmField val size: Long
    )

    fun interface DocumentCallback {
        fun onDocumentFound(document: DocumentItem): Boolean
    }

    private val PROJECTION = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        DocumentsContract.Document.COLUMN_SIZE
    )

    @JvmStatic
    fun scanTree(context: Context, treeUri: Uri, callback: DocumentCallback) {
        val resolver = context.contentResolver
        val rootDocId: String = try {
            DocumentsContract.getTreeDocumentId(treeUri)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get root tree document ID for $treeUri", e)
            return
        }

        val dirQueue = ArrayDeque<String>()
        dirQueue.push(rootDocId)

        while (!dirQueue.isEmpty()) {
            val currentDocId = dirQueue.pop()
            val childrenUri: Uri = try {
                DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, currentDocId)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to build children URI for docId: $currentDocId", e)
                continue
            }

            var cursor: Cursor? = null
            try {
                cursor = resolver.query(childrenUri, PROJECTION, null, null, null)
                if (cursor != null) {
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val dateIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                    val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)

                    while (cursor.moveToNext()) {
                        val docId = if (idIdx >= 0) cursor.getString(idIdx) else null ?: continue
                        val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "" else ""
                        val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) ?: "" else ""
                        val lastMod = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L
                        val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L

                        if (DocumentsContract.Document.MIME_TYPE_DIR == mime) {
                            dirQueue.push(docId)
                        } else if (name.lowercase().endsWith(".epub")) {
                            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                            val item = DocumentItem(docUri, docId, name, mime, lastMod, size)
                            if (!callback.onDocumentFound(item)) {
                                return
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error querying SAF children for docId: $currentDocId", e)
            } finally {
                cursor?.close()
            }
        }
    }
}
