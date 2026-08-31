package id.my.rgmtrv.lithium_alt.book

import android.util.Xml
import id.my.rgmtrv.lithium_alt.util.UrlUtils
import id.my.rgmtrv.lithium_alt.util.Utils
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import java.io.IOException
import java.io.InputStream
import java.util.HashMap

class EPubNcxDocument(private val mInputStream: InputStream) {
    private var mBaseUrl: String? = null
    private val mTableMap: MutableMap<String, List<TocEntry>> = HashMap()

    fun setBaseUrl(baseUrl: String?) {
        this.mBaseUrl = baseUrl
    }

    fun parse(): Boolean {
        try {
            val parser = Xml.newPullParser()
            val simplifiedParser = SimplifiedXmlParser(parser)
            parser.setInput(mInputStream, null)
            parser.setFeature("http://xmlpull.org/v1/doc/features.html#process-namespaces", false)
            while (true) {
                val nextPath = simplifiedParser.nextPath() ?: return true
                if ("ncx/navMap" == nextPath) {
                    parseTocTable(parser, simplifiedParser, "toc")
                }
            }
        } catch (e: IOException) {
            e.printStackTrace()
            return false
        } catch (e2: XmlPullParserException) {
            e2.printStackTrace()
            return false
        }
    }

    @Throws(XmlPullParserException::class, IOException::class)
    private fun parseTocTable(
        xmlPullParser: XmlPullParser,
        simplifiedXmlParser: SimplifiedXmlParser,
        tableName: String
    ) {
        val list = ArrayList<TocEntry>()
        val depth = simplifiedXmlParser.depth
        while (true) {
            val nextPath = simplifiedXmlParser.nextPath(depth)
            if (nextPath != null) {
                if ("navPoint" == nextPath) {
                    parseNavPoint(xmlPullParser, simplifiedXmlParser, list, 0, null)
                }
            } else {
                mTableMap[tableName] = list
                return
            }
        }
    }

    @Throws(XmlPullParserException::class, IOException::class)
    private fun parseNavPoint(
        xmlPullParser: XmlPullParser,
        simplifiedXmlParser: SimplifiedXmlParser,
        list: MutableList<TocEntry>,
        depth: Int,
        parent: TocEntry?
    ) {
        val currentDepth = simplifiedXmlParser.depth
        val entry = TocEntry().apply {
            this.depth = depth
            this.parent = parent
            this.children = ArrayList()
        }
        val childList = ArrayList<TocEntry>()
        while (true) {
            val nextPath = simplifiedXmlParser.nextPath(currentDepth)
            if (nextPath != null) {
                when (nextPath) {
                    "navLabel/text" -> {
                        entry.title = xmlPullParser.nextText()
                    }
                    "content" -> {
                        val src = xmlPullParser.getAttributeValue(null, "src")
                        if (src != null) {
                            var decoded = UrlUtils.safeDecode(src, "UTF-8")
                            val base = mBaseUrl
                            entry.path = base
                            if (base != null) {
                                decoded = base + decoded
                            }
                            entry.url = Utils.normalizePath(decoded)
                        }
                    }
                    "navPoint" -> {
                        val subList = ArrayList<TocEntry>()
                        parseNavPoint(xmlPullParser, simplifiedXmlParser, subList, depth + 1, entry)
                        entry.children?.addAll(subList)
                        childList.addAll(subList)
                    }
                }
            } else {
                if (entry.title == null || entry.url == null) {
                    return
                }
                list.add(entry)
                list.addAll(childList)
                return
            }
        }
    }

    fun getTable(name: String): List<TocEntry> {
        return mTableMap[name] ?: ArrayList()
    }
}
