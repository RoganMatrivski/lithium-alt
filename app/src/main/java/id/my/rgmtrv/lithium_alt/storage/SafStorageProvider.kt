package id.my.rgmtrv.lithium_alt.storage

import android.content.Context
import android.net.Uri
import id.my.rgmtrv.lithium_alt.library.SafTreeScanner
import id.my.rgmtrv.lithium_alt.util.Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.InputStream

class SafStorageProvider(private val context: Context) : StorageProvider {

    override val sourceType: StorageSourceType = StorageSourceType.SAF

    override suspend fun listBooks(folderUriOrPath: String): List<RemoteBookItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<RemoteBookItem>()
        val treeUri = Uri.parse(folderUriOrPath)
        SafTreeScanner.scanTree(context, treeUri) { doc ->
            items.add(
                RemoteBookItem(
                    uriOrPath = doc.uri.toString(),
                    relativePath = doc.displayName,
                    name = doc.displayName,
                    size = doc.size,
                    lastModified = doc.lastModified
                )
            )
            true
        }
        items
    }

    override suspend fun openInputStream(pathOrUri: String): InputStream = withContext(Dispatchers.IO) {
        val uri = Uri.parse(pathOrUri)
        context.contentResolver.openInputStream(uri)
            ?: throw FileNotFoundException("Could not open input stream for $pathOrUri")
    }

    override suspend fun downloadBook(
        pathOrUri: String,
        destinationFile: File,
        onProgress: ((bytesRead: Long, totalBytes: Long) -> Unit)?
    ): Boolean = withContext(Dispatchers.IO) {
        val uri = Uri.parse(pathOrUri)
        val inStream = context.contentResolver.openInputStream(uri) ?: return@withContext false
        destinationFile.parentFile?.mkdirs()

        inStream.use { input ->
            FileOutputStream(destinationFile).use { output ->
                val buffer = ByteArray(65536)
                var bytesRead: Long = 0
                var read: Int
                while (input.read(buffer).also { read = it } != -1) {
                    output.write(buffer, 0, read)
                    bytesRead += read
                    onProgress?.invoke(bytesRead, -1L)
                }
            }
        }
        true
    }

    override suspend fun getBookHash(pathOrUri: String): String? = withContext(Dispatchers.IO) {
        try {
            openInputStream(pathOrUri).use { inStream ->
                Utils.md5Hex(BufferedInputStream(inStream))
            }
        } catch (e: Exception) {
            null
        }
    }

    override suspend fun exists(pathOrUri: String): Boolean = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openFileDescriptor(Uri.parse(pathOrUri), "r")?.use {
                true
            } ?: false
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun testConnection(): Result<Unit> {
        return Result.success(Unit)
    }
}
