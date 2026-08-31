package id.my.rgmtrv.lithium_alt.util

import java.io.UnsupportedEncodingException
import java.net.URLDecoder

object UrlUtils {
    @JvmStatic
    @Throws(UnsupportedEncodingException::class)
    fun safeDecode(str: String, enc: String): String {
        return URLDecoder.decode(str.replace(Regex("%(?![0-9a-fA-F]{2})"), "%25"), enc)
    }
}
