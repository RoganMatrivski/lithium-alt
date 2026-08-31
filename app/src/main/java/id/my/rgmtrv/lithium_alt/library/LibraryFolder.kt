package id.my.rgmtrv.lithium_alt.library

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.Serializable

data class LibraryFolder(
    val id: Long,
    val uriOrPath: String,
    val displayName: String,
    val isSaf: Boolean
) : Serializable {

    companion object {
        private const val serialVersionUID = 1L

        @JvmStatic
        fun fromDatabase(id: Long, uriOrPath: String?, context: Context): LibraryFolder? {
            if (uriOrPath == null) return null
            val isSaf = uriOrPath.startsWith("content://")
            val displayName: String = if (isSaf) {
                try {
                    val treeUri = Uri.parse(uriOrPath)
                    val df = DocumentFile.fromTreeUri(context, treeUri)
                    if (df?.name != null) {
                        df.name!!
                    } else {
                        val docId = DocumentsContract.getTreeDocumentId(treeUri)
                        val colon = docId.indexOf(':')
                        if (colon >= 0) docId.substring(colon + 1) else docId
                    }
                } catch (e: Exception) {
                    uriOrPath
                }
            } else {
                val f = File(uriOrPath)
                if (f.name.isEmpty()) uriOrPath else f.name
            }
            return LibraryFolder(id, uriOrPath, displayName, isSaf)
        }
    }
}
