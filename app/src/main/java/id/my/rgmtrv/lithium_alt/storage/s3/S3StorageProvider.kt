package id.my.rgmtrv.lithium_alt.storage.s3

import android.util.Log
import android.util.Xml
import id.my.rgmtrv.lithium_alt.storage.CloudStorageConfig
import id.my.rgmtrv.lithium_alt.storage.RemoteBookItem
import id.my.rgmtrv.lithium_alt.storage.StorageProvider
import id.my.rgmtrv.lithium_alt.storage.StorageSourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class S3StorageProvider(val config: CloudStorageConfig) : StorageProvider {

    override val sourceType: StorageSourceType = StorageSourceType.S3

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private fun getBaseUrl(): HttpUrl {
        val endpoint = config.endpoint?.trim()
        val region = config.region.ifBlank { "us-east-1" }
        val bucket = config.bucket.trim()

        if (!endpoint.isNullOrBlank()) {
            val epUrl = endpoint.toHttpUrlOrNull()
                ?: throw IllegalArgumentException("Invalid S3 endpoint URL: $endpoint")
            return if (config.pathStyle) {
                epUrl.newBuilder().addPathSegment(bucket).build()
            } else {
                val newHost = "$bucket.${epUrl.host}"
                epUrl.newBuilder().host(newHost).build()
            }
        }

        // AWS Default
        return if (config.pathStyle) {
            val host = if (region == "us-east-1") "s3.amazonaws.com" else "s3.$region.amazonaws.com"
            "https://$host/$bucket".toHttpUrlOrNull()!!
        } else {
            val host = if (region == "us-east-1") "$bucket.s3.amazonaws.com" else "$bucket.s3.$region.amazonaws.com"
            "https://$host".toHttpUrlOrNull()!!
        }
    }

    private fun buildObjectUrl(key: String): HttpUrl {
        val base = getBaseUrl()
        val cleanKey = key.removePrefix("/")
        val builder = base.newBuilder()
        for (segment in cleanKey.split("/")) {
            if (segment.isNotEmpty()) {
                builder.addPathSegment(segment)
            }
        }
        return builder.build()
    }

    private fun extractKeyFromUri(pathOrUri: String): String {
        val prefix = "s3://${config.id}/"
        return if (pathOrUri.startsWith(prefix)) {
            pathOrUri.removePrefix(prefix)
        } else if (pathOrUri.startsWith("s3://")) {
            val afterScheme = pathOrUri.removePrefix("s3://")
            val firstSlash = afterScheme.indexOf('/')
            if (firstSlash >= 0) afterScheme.substring(firstSlash + 1) else ""
        } else {
            pathOrUri
        }
    }

    override suspend fun listBooks(folderUriOrPath: String): List<RemoteBookItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<RemoteBookItem>()
        var continuationToken: String? = null
        val prefixKey = extractKeyFromUri(folderUriOrPath).removePrefix("/")

        do {
            val baseUrl = getBaseUrl()
            val urlBuilder = baseUrl.newBuilder()
                .addQueryParameter("list-type", "2")
            if (prefixKey.isNotEmpty()) {
                urlBuilder.addQueryParameter("prefix", prefixKey)
            }
            if (continuationToken != null) {
                urlBuilder.addQueryParameter("continuation-token", continuationToken)
            }
            val requestUrl = urlBuilder.build()

            val reqBuilder = Request.Builder().url(requestUrl).get()
            AwsSigV4Signer.sign(
                reqBuilder,
                requestUrl,
                "GET",
                config.region.ifBlank { "us-east-1" },
                config.accessKey,
                config.secretKey
            )

            client.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string() ?: ""
                    throw IOException("S3 ListObjects failed (${response.code}): $errBody")
                }
                val bodyXml = response.body?.string() ?: ""
                val parseResult = parseListObjectsXml(bodyXml)
                for (item in parseResult.items) {
                    if (item.name.lowercase(Locale.US).endsWith(".epub")) {
                        items.add(item)
                    }
                }
                continuationToken = parseResult.nextContinuationToken
            }
        } while (!continuationToken.isNullOrEmpty())

        items
    }

    private fun parseListObjectsXml(xml: String): ListObjectsResult {
        val items = mutableListOf<RemoteBookItem>()
        var nextToken: String? = null
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(xml))

        var eventType = parser.eventType
        var currentKey: String? = null
        var currentSize: Long = 0
        var currentLastModified: Long = 0
        var currentETag: String? = null
        var isTruncated = false

        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        while (eventType != XmlPullParser.END_DOCUMENT) {
            val tagName = parser.name
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (tagName) {
                        "Key" -> currentKey = parser.nextText()
                        "Size" -> currentSize = parser.nextText().toLongOrNull() ?: 0L
                        "LastModified" -> {
                            val raw = parser.nextText()
                            currentLastModified = try {
                                val cleanRaw = if (raw.length >= 19) raw.substring(0, 19) else raw
                                sdf.parse(cleanRaw)?.time ?: 0L
                            } catch (e: Exception) {
                                0L
                            }
                        }
                        "ETag" -> currentETag = parser.nextText().replace("\"", "").trim()
                        "IsTruncated" -> isTruncated = parser.nextText().equals("true", ignoreCase = true)
                        "NextContinuationToken" -> nextToken = parser.nextText()
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (tagName == "Contents") {
                        if (currentKey != null && !currentKey.endsWith("/")) {
                            val name = if (currentKey.contains("/")) currentKey.substring(currentKey.lastIndexOf('/') + 1) else currentKey
                            val uri = "s3://${config.id}/$currentKey"
                            items.add(
                                RemoteBookItem(
                                    uriOrPath = uri,
                                    relativePath = currentKey,
                                    name = name,
                                    size = currentSize,
                                    lastModified = currentLastModified,
                                    eTagOrHash = currentETag
                                )
                            )
                        }
                        currentKey = null
                        currentSize = 0L
                        currentLastModified = 0L
                        currentETag = null
                    }
                }
            }
            eventType = parser.next()
        }

        return ListObjectsResult(items, if (isTruncated) nextToken else null)
    }

    private data class ListObjectsResult(
        val items: List<RemoteBookItem>,
        val nextContinuationToken: String?
    )

    override suspend fun openInputStream(pathOrUri: String): InputStream = withContext(Dispatchers.IO) {
        val key = extractKeyFromUri(pathOrUri)
        val url = buildObjectUrl(key)
        val reqBuilder = Request.Builder().url(url).get()
        AwsSigV4Signer.sign(
            reqBuilder,
            url,
            "GET",
            config.region.ifBlank { "us-east-1" },
            config.accessKey,
            config.secretKey
        )

        val response = client.newCall(reqBuilder.build()).execute()
        if (!response.isSuccessful) {
            val err = response.body?.string() ?: ""
            response.close()
            throw IOException("S3 GetObject failed (${response.code}): $err")
        }
        val body = response.body ?: throw IOException("Empty response body from S3 for $key")
        body.byteStream()
    }

    override suspend fun downloadBook(
        pathOrUri: String,
        destinationFile: File,
        onProgress: ((bytesRead: Long, totalBytes: Long) -> Unit)?
    ): Boolean = withContext(Dispatchers.IO) {
        val key = extractKeyFromUri(pathOrUri)
        val url = buildObjectUrl(key)
        val reqBuilder = Request.Builder().url(url).get()
        AwsSigV4Signer.sign(
            reqBuilder,
            url,
            "GET",
            config.region.ifBlank { "us-east-1" },
            config.accessKey,
            config.secretKey
        )

        destinationFile.parentFile?.mkdirs()
        val tempFile = File(destinationFile.parentFile, "${destinationFile.name}.download")

        try {
            client.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    val err = response.body?.string() ?: ""
                    throw IOException("S3 Download failed (${response.code}): $err")
                }
                val body = response.body ?: throw IOException("Empty response body from S3")
                val contentLength = body.contentLength()

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(65536)
                        var bytesRead: Long = 0
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            bytesRead += read
                            onProgress?.invoke(bytesRead, contentLength)
                        }
                    }
                }
            }
            if (destinationFile.exists()) {
                destinationFile.delete()
            }
            tempFile.renameTo(destinationFile)
        } catch (e: Exception) {
            if (tempFile.exists()) tempFile.delete()
            throw e
        }
    }

    override suspend fun getBookHash(pathOrUri: String): String? = withContext(Dispatchers.IO) {
        val key = extractKeyFromUri(pathOrUri)
        val url = buildObjectUrl(key)
        val reqBuilder = Request.Builder().url(url).head()
        AwsSigV4Signer.sign(
            reqBuilder,
            url,
            "HEAD",
            config.region.ifBlank { "us-east-1" },
            config.accessKey,
            config.secretKey
        )

        try {
            client.newCall(reqBuilder.build()).execute().use { response ->
                if (response.isSuccessful) {
                    val etag = response.header("ETag")?.replace("\"", "")?.trim()
                    return@withContext etag
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to get ETag for S3 object: $key", e)
        }
        null
    }

    override suspend fun exists(pathOrUri: String): Boolean = withContext(Dispatchers.IO) {
        val key = extractKeyFromUri(pathOrUri)
        val url = buildObjectUrl(key)
        val reqBuilder = Request.Builder().url(url).head()
        AwsSigV4Signer.sign(
            reqBuilder,
            url,
            "HEAD",
            config.region.ifBlank { "us-east-1" },
            config.accessKey,
            config.secretKey
        )

        try {
            client.newCall(reqBuilder.build()).execute().use { response ->
                return@withContext response.isSuccessful
            }
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun testConnection(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val baseUrl = getBaseUrl()
            val urlBuilder = baseUrl.newBuilder()
                .addQueryParameter("list-type", "2")
                .addQueryParameter("max-keys", "1")
            val requestUrl = urlBuilder.build()

            val reqBuilder = Request.Builder().url(requestUrl).get()
            AwsSigV4Signer.sign(
                reqBuilder,
                requestUrl,
                "GET",
                config.region.ifBlank { "us-east-1" },
                config.accessKey,
                config.secretKey
            )

            client.newCall(reqBuilder.build()).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(Unit)
                } else {
                    val errBody = response.body?.string() ?: ""
                    Result.failure(IOException("HTTP ${response.code}: $errBody"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "S3StorageProvider"
    }
}
