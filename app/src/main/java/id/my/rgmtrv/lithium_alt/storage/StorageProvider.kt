package id.my.rgmtrv.lithium_alt.storage

import java.io.File
import java.io.InputStream

interface StorageProvider {
    val sourceType: StorageSourceType

    @Throws(Exception::class)
    suspend fun listBooks(folderUriOrPath: String): List<RemoteBookItem>

    @Throws(Exception::class)
    suspend fun openInputStream(pathOrUri: String): InputStream

    @Throws(Exception::class)
    suspend fun downloadBook(
        pathOrUri: String,
        destinationFile: File,
        onProgress: ((bytesRead: Long, totalBytes: Long) -> Unit)? = null
    ): Boolean

    @Throws(Exception::class)
    suspend fun getBookHash(pathOrUri: String): String?

    @Throws(Exception::class)
    suspend fun exists(pathOrUri: String): Boolean

    suspend fun testConnection(): Result<Unit>
}
