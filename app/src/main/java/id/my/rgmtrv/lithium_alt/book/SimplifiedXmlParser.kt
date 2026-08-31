package id.my.rgmtrv.lithium_alt.book

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import java.io.IOException

class SimplifiedXmlParser(private val mParser: XmlPullParser) {
    private val mTagHierarchy: MutableList<String> = ArrayList()

    private val tagName: String
        get() {
            val name = mParser.name ?: ""
            val idx = name.indexOf(":")
            return if (idx > -1) name.substring(idx + 1) else name
        }

    @Throws(XmlPullParserException::class, IOException::class)
    fun nextPath(): String? {
        if (mParser.eventType == XmlPullParser.END_TAG) {
            if (mTagHierarchy.isNotEmpty()) {
                mTagHierarchy.removeAt(mTagHierarchy.size - 1)
            }
        }
        while (mParser.next() != XmlPullParser.START_TAG) {
            if (mParser.eventType == XmlPullParser.END_DOCUMENT) {
                return null
            }
            if (mParser.eventType == XmlPullParser.END_TAG) {
                if (mTagHierarchy.isNotEmpty()) {
                    mTagHierarchy.removeAt(mTagHierarchy.size - 1)
                }
            }
        }
        mTagHierarchy.add(tagName)
        return mTagHierarchy.joinToString("/")
    }

    @Throws(XmlPullParserException::class, IOException::class)
    fun nextPath(depthLimit: Int): String? {
        if (mParser.eventType == XmlPullParser.END_TAG) {
            if (mTagHierarchy.isNotEmpty()) {
                mTagHierarchy.removeAt(mTagHierarchy.size - 1)
            }
        }
        while (mParser.next() != XmlPullParser.START_TAG) {
            if (mParser.eventType == XmlPullParser.END_DOCUMENT) {
                return null
            }
            if (mParser.eventType == XmlPullParser.END_TAG) {
                if (mTagHierarchy.size == depthLimit) {
                    return null
                }
                if (mTagHierarchy.isNotEmpty()) {
                    mTagHierarchy.removeAt(mTagHierarchy.size - 1)
                }
            }
        }
        mTagHierarchy.add(tagName)
        if (mTagHierarchy.size <= depthLimit) {
            return null
        }
        return mTagHierarchy.subList(depthLimit, mTagHierarchy.size).joinToString("/")
    }

    val depth: Int
        get() = mTagHierarchy.size
}
