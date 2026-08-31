package id.my.rgmtrv.lithium_alt.storage.s3

import okhttp3.HttpUrl
import okhttp3.Request
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.TreeMap
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object AwsSigV4Signer {
    private const val ALGORITHM = "AWS4-HMAC-SHA256"
    private const val SERVICE = "s3"
    private const val EMPTY_PAYLOAD_SHA256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"

    fun sign(
        builder: Request.Builder,
        httpUrl: HttpUrl,
        method: String,
        region: String,
        accessKey: String,
        secretKey: String,
        payloadHash: String = EMPTY_PAYLOAD_SHA256
    ) {
        val now = Date()
        val amzDate = getAmzDate(now)
        val dateStamp = getDateStamp(now)

        val host = if (httpUrl.port == 80 || httpUrl.port == 443) {
            httpUrl.host
        } else {
            "${httpUrl.host}:${httpUrl.port}"
        }

        builder.header("Host", host)
        builder.header("x-amz-date", amzDate)
        builder.header("x-amz-content-sha256", payloadHash)

        val headersToSign = TreeMap<String, String>(String.CASE_INSENSITIVE_ORDER).apply {
            put("host", host)
            put("x-amz-date", amzDate)
            put("x-amz-content-sha256", payloadHash)
        }

        val canonicalHeaders = buildString {
            for ((key, value) in headersToSign) {
                append(key.lowercase(Locale.US)).append(':').append(value.trim()).append('\n')
            }
        }

        val signedHeaders = headersToSign.keys.joinToString(";") { it.lowercase(Locale.US) }

        // Canonical URI
        val canonicalUri = buildCanonicalUri(httpUrl.encodedPath)

        // Canonical Query String
        val canonicalQuery = buildCanonicalQuery(httpUrl)

        val canonicalRequest = "$method\n$canonicalUri\n$canonicalQuery\n$canonicalHeaders\n$signedHeaders\n$payloadHash"
        val canonicalRequestHash = sha256Hex(canonicalRequest)

        val credentialScope = "$dateStamp/$region/$SERVICE/aws4_request"
        val stringToSign = "$ALGORITHM\n$amzDate\n$credentialScope\n$canonicalRequestHash"

        val signingKey = getSignatureKey(secretKey, dateStamp, region, SERVICE)
        val signature = bytesToHex(hmacSha256(signingKey, stringToSign))

        val authHeader = "$ALGORITHM Credential=$accessKey/$credentialScope, SignedHeaders=$signedHeaders, Signature=$signature"
        builder.header("Authorization", authHeader)
    }

    private fun buildCanonicalUri(encodedPath: String): String {
        if (encodedPath.isEmpty()) return "/"
        // Ensure path segments are properly encoded
        val segments = encodedPath.split("/")
        return segments.joinToString("/") { segment ->
            urlEncode(urlDecode(segment))
        }
    }

    private fun buildCanonicalQuery(url: HttpUrl): String {
        if (url.querySize == 0) return ""
        val sortedParams = TreeMap<String, String>()
        for (i in 0 until url.querySize) {
            val name = url.queryParameterName(i)
            val value = url.queryParameterValue(i) ?: ""
            sortedParams[urlEncode(name)] = urlEncode(value)
        }
        return sortedParams.entries.joinToString("&") { "${it.key}=${it.value}" }
    }

    private fun getAmzDate(date: Date): String {
        val sdf = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(date)
    }

    private fun getDateStamp(date: Date): String {
        val sdf = SimpleDateFormat("yyyyMMdd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(date)
    }

    private fun sha256Hex(text: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(text.toByteArray(StandardCharsets.UTF_8))
        return bytesToHex(digest)
    }

    private fun hmacSha256(key: ByteArray, data: String): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data.toByteArray(StandardCharsets.UTF_8))
    }

    private fun getSignatureKey(key: String, dateStamp: String, regionName: String, serviceName: String): ByteArray {
        val kSecret = ("AWS4$key").toByteArray(StandardCharsets.UTF_8)
        val kDate = hmacSha256(kSecret, dateStamp)
        val kRegion = hmacSha256(kDate, regionName)
        val kService = hmacSha256(kRegion, serviceName)
        return hmacSha256(kService, "aws4_request")
    }

    private fun bytesToHex(bytes: ByteArray): String {
        val hexChars = "0123456789abcdef".toCharArray()
        val result = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            result[i * 2] = hexChars[v ushr 4]
            result[i * 2 + 1] = hexChars[v and 0x0F]
        }
        return String(result)
    }

    private fun urlEncode(value: String): String {
        return URLEncoder.encode(value, "UTF-8")
            .replace("+", "%20")
            .replace("*", "%2A")
            .replace("%7E", "~")
    }

    private fun urlDecode(value: String): String {
        return try {
            java.net.URLDecoder.decode(value, "UTF-8")
        } catch (e: Exception) {
            value
        }
    }
}
