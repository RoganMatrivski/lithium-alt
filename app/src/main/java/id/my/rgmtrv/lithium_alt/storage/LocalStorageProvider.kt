package id.my.rgmtrv.lithium_alt.storage

import id.my.rgmtrv.lithium_alt.util.Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale

class LocalStorageProvider : StorageProvider {

    override val sourceType: StorageSourceType = StorageSourceType.LOCAL

    override suspend fun listBooks(folderUriOrPath: String): List<RemoteBookItem> = withContext(Dispatchers.IO) {
        val rootFile = File(folderUriOrPath)
        val items = mutableListOf<RemoteBookItem>()
        if (!rootFile.exists() || !rootFile.isDirectory) return@withContext items

        fun scanDir(dir: File) {
            val files = dir.listFiles() ?: return
            for (f in files) {
                if (f.isDirectory) {
                    scanDir(f)
                } else if (f.name.lowercase(Locale.US).endsWith(".epub") && f.canRead()) {
                    val rel = f.relativeTo(rootFile).path
                    items.add(
                        RemoteBookItem(
                            uriOrPath = f.absolutePath,
                            relativePath = rel,
                            name = f.name,
                            size = f.length(),
                            lastModified = f.lastModified()
                        )
                    )
                }
            }
        }

        scanDir(rootFile)
        items
    }

    override suspend fun openInputStream(pathOrUri: String): InputStream = withContext(Dispatchers.IO) {
        val path = if (pathOrUri.startsWith("file://")) pathOrUri.removePrefix("file://") else pathOrUri
        FileInputStream(path)
    }

    override suspend fun downloadBook(
        pathOrUri: String,
        destinationFile: File,
        onProgress: ((bytesRead: Long, totalBytes: Long) -> Unit)?
    ): Boolean = withContext(Dispatchers.IO) {
        val src = File(if (pathOrUri.startsWith("file://")) pathOrUri.removePrefix("file://") else pathOrUri)
        if (!src.exists()) return@withContext false
        if (src.absolutePath == destinationFile.absolutePath) return@withContext true

        destinationFile.parentFile?.mkdirs()
        FileInputStream(src).use { input ->
            FileOutputStream(destinationFile).use { output ->
                val buffer = ByteArray(65536)
                var bytesRead: Long = 0
                val totalBytes = src.length()
                var read: Int
                while (input.read(buffer).also { read = it } != -1) {
                    output.write(buffer, 0, read)
                    bytesRead += read
                    onProgress?.invoke(bytesRead, totalBytes)
                }
            }
        }
        true
    }

    override suspend fun getBookHash(pathOrUri: String): String? = withContext(Dispatchers.IO) {
        val path = if (pathOrUri.startsWith("file://")) pathOrUri.removePrefix("file://") else pathOrUri
        val f = File(path)
        if (!f.exists()) return@withContext null
        try {
            FileInputStream(f).use { inStream ->
                Utils.md5Hex(BufferedInputStream(inStream))
            }
        } catch (e: Exception) {
            null
        }
    }

    override suspend fun exists(pathOrUri: String): Boolean = withContext(Dispatchers.IO) {
        val path = if (pathOrUri.startsWith("file://")) pathOrUri.removePrefix("file://") else pathOrUri
        File(path).exists()
    }

    override suspend fun testConnection(): Result<Unit> {
        return Result.success(Unit)
    }
}
