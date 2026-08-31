package id.my.rgmtrv.lithium_alt.storage

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

object CloudBookCacheManager {
    private const val CACHE_DIR_NAME = "cloud_books"

    @JvmStatic
    fun getCacheDir(context: Context): File {
        val dir = File(context.filesDir, CACHE_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    @JvmStatic
    fun getCachedFile(context: Context, hash: String): File {
        return File(getCacheDir(context), "${hash}.epub")
    }

    @JvmStatic
    fun isCached(context: Context, hash: String): Boolean {
        val file = getCachedFile(context, hash)
        return file.exists() && file.length() > 0
    }

    @JvmStatic
    fun getCachedFileForUri(context: Context, pathOrUri: String): File? {
        try {
            val db = id.my.rgmtrv.lithium_alt.db.DatabaseProvider.getDatabase(context)
            db.query(
                id.my.rgmtrv.lithium_alt.db.BooksTable.TABLE_NAME,
                arrayOf(id.my.rgmtrv.lithium_alt.db.BooksTable.COLUMN_HASH),
                "file_path=?",
                arrayOf(pathOrUri),
                null, null, null
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    val hash = cursor.getString(0)
                    if (!hash.isNullOrEmpty() && isCached(context, hash)) {
                        return getCachedFile(context, hash)
                    }
                }
            }
        } catch (e: Exception) {
            // ignore
        }
        return null
    }

    @Throws(IOException::class)
    suspend fun ensureCached(
        context: Context,
        pathOrUri: String,
        hash: String,
        onProgress: ((bytesRead: Long, totalBytes: Long) -> Unit)? = null
    ): File = withContext(Dispatchers.IO) {
        val targetFile = getCachedFile(context, hash)
        if (targetFile.exists() && targetFile.length() > 0) {
            return@withContext targetFile
        }

        val provider = StorageProviderFactory.getProvider(context, pathOrUri)
        val success = provider.downloadBook(pathOrUri, targetFile, onProgress)
        if (!success || !targetFile.exists() || targetFile.length() == 0L) {
            if (targetFile.exists()) targetFile.delete()
            throw IOException("Failed to download cloud book from $pathOrUri")
        }

        targetFile
    }

    @JvmStatic
    fun evict(context: Context, hash: String): Boolean {
        val file = getCachedFile(context, hash)
        return if (file.exists()) file.delete() else true
    }

    @JvmStatic
    fun clearAll(context: Context) {
        val dir = getCacheDir(context)
        dir.listFiles()?.forEach { it.delete() }
    }
}
