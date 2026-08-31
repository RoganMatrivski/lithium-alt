package id.my.rgmtrv.lithium_alt.util

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import id.my.rgmtrv.lithium_alt.App
import id.my.rgmtrv.lithium_alt.storage.CloudBookCacheManager
import id.my.rgmtrv.lithium_alt.storage.StorageProviderFactory
import java.io.Closeable
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

class ZipFileCompat : Closeable {
    private var mRootPath = ""
    private var mZipFile: ZipFile? = null
    private var mPfd: ParcelFileDescriptor? = null
    private var mTempFile: File? = null
    private var mName: String? = null

    @Throws(IOException::class)
    constructor(str: String) {
        this.mName = str
        val isCloud = str.startsWith("s3://") || str.startsWith("webdav://")
        if (str.startsWith("content://") || isCloud) {
            val context = App.appContext
                ?: throw IOException("Context not initialized to open URI: $str")
            if (isCloud) {
                openFromCloud(context, str)
            } else {
                openFromUri(context, Uri.parse(str))
            }
        } else {
            init(ZipFile(str))
        }
    }

    @Throws(IOException::class)
    constructor(context: Context, uri: Uri) {
        this.mName = uri.toString()
        openFromUri(context, uri)
    }

    @Throws(IOException::class)
    constructor(file: File) {
        this.mName = file.absolutePath
        init(ZipFile(file))
    }

    @Throws(IOException::class)
    private fun openFromUri(context: Context, uri: Uri) {
        try {
            val pfd = context.contentResolver.openFileDescriptor(uri, "r")
            if (pfd != null) {
                val procFd = File("/proc/self/fd/" + pfd.fd)
                try {
                    val zf = ZipFile(procFd)
                    this.mPfd = pfd
                    init(zf)
                    return
                } catch (ignored: Exception) {
                    // Fallback to cache file below
                }
            }
        } catch (ignored: Exception) {
        }

        val tempFile = File.createTempFile("book_", ".epub", context.cacheDir)
        try {
            val `in` = context.contentResolver.openInputStream(uri)
                ?: throw FileNotFoundException("Unable to open stream for URI: $uri")
            `in`.use { inputStream ->
                FileOutputStream(tempFile).use { out ->
                    val buffer = ByteArray(65536)
                    var read: Int
                    while (inputStream.read(buffer).also { read = it } > 0) {
                        out.write(buffer, 0, read)
                    }
                }
            }
        } catch (e: Exception) {
            tempFile.delete()
            throw e
        }
        this.mTempFile = tempFile
        init(ZipFile(tempFile))
    }

    @Throws(IOException::class)
    private fun openFromCloud(context: Context, uriString: String) {
        val cachedFile = CloudBookCacheManager.getCachedFileForUri(context, uriString)
        if (cachedFile != null && cachedFile.exists() && cachedFile.length() > 0) {
            init(ZipFile(cachedFile))
            return
        }

        val tempFile = File.createTempFile("cloud_book_", ".epub", context.cacheDir)
        try {
            val provider = StorageProviderFactory.getProvider(context, uriString)
            val inStream = kotlinx.coroutines.runBlocking { provider.openInputStream(uriString) }
            inStream.use { inputStream ->
                FileOutputStream(tempFile).use { out ->
                    val buffer = ByteArray(65536)
                    var read: Int
                    while (inputStream.read(buffer).also { read = it } > 0) {
                        out.write(buffer, 0, read)
                    }
                }
            }
        } catch (e: Exception) {
            tempFile.delete()
            throw IOException("Failed to load cloud book: ${e.message}", e)
        }
        this.mTempFile = tempFile
        init(ZipFile(tempFile))
    }

    private fun init(zipFile: ZipFile) {
        this.mZipFile = zipFile
        this.mRootPath = ""
        val enumerationEntries = zipFile.entries()
        if (enumerationEntries.hasMoreElements()) {
            val zipEntryNextElement = enumerationEntries.nextElement()
            if (zipEntryNextElement.isDirectory) {
                var isCommonPrefix = true
                while (enumerationEntries.hasMoreElements()) {
                    if (!enumerationEntries.nextElement().name.startsWith(zipEntryNextElement.name)) {
                        isCommonPrefix = false
                        break
                    }
                }
                if (isCommonPrefix) {
                    this.mRootPath = zipEntryNextElement.name
                }
            }
        }
    }

    fun getEntryFromRoot(str: String): ZipEntry? {
        return mZipFile?.getEntry(mRootPath + str)
    }

    @Throws(IOException::class)
    fun getInputStream(zipEntry: ZipEntry?): InputStream? {
        return mZipFile?.getInputStream(zipEntry)
    }

    @Throws(IOException::class)
    override fun close() {
        try {
            mZipFile?.close()
        } finally {
            mPfd?.let {
                try {
                    it.close()
                } catch (ignored: IOException) {}
                mPfd = null
            }
            mTempFile?.let {
                if (it.exists()) {
                    it.delete()
                }
                mTempFile = null
            }
        }
    }

    fun getName(): String {
        return mName ?: mZipFile?.name ?: ""
    }
}
