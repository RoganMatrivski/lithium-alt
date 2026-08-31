package id.my.rgmtrv.lithium_alt.library

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import id.my.rgmtrv.lithium_alt.storage.CloudStorageRepository
import id.my.rgmtrv.lithium_alt.storage.StorageSourceType
import java.io.File
import java.io.Serializable

data class LibraryFolder(
    val id: Long,
    val uriOrPath: String,
    val displayName: String,
    val isSaf: Boolean,
    val isCloud: Boolean = false,
    val cloudType: StorageSourceType? = null
) : Serializable {

    companion object {
        private const val serialVersionUID = 1L

        @JvmStatic
        fun fromDatabase(id: Long, uriOrPath: String?, context: Context): LibraryFolder? {
            if (uriOrPath == null) return null
            val isSaf = uriOrPath.startsWith("content://")
            val isCloud = uriOrPath.startsWith("s3://") || uriOrPath.startsWith("webdav://")

            val cloudType = if (isCloud) {
                if (uriOrPath.startsWith("s3://")) StorageSourceType.S3 else StorageSourceType.WEBDAV
            } else null

            val displayName: String = when {
                isCloud -> {
                    try {
                        val afterScheme = uriOrPath.substring(uriOrPath.indexOf("://") + 3)
                        val slash = afterScheme.indexOf('/')
                        val configId = (if (slash >= 0) afterScheme.substring(0, slash) else afterScheme).toLongOrNull() ?: -1L
                        val config = CloudStorageRepository.getConfigById(context, configId)
                        if (config != null) {
                            val prefix = if (slash >= 0) afterScheme.substring(slash + 1).removePrefix("/").removeSuffix("/") else ""
                            if (prefix.isNotEmpty()) "${config.name} ($prefix)" else config.name
                        } else {
                            uriOrPath
                        }
                    } catch (e: Exception) {
                        uriOrPath
                    }
                }
                isSaf -> {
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
                }
                else -> {
                    val f = File(uriOrPath)
                    if (f.name.isEmpty()) uriOrPath else f.name
                }
            }
            return LibraryFolder(id, uriOrPath, displayName, isSaf, isCloud, cloudType)
        }
    }
}
