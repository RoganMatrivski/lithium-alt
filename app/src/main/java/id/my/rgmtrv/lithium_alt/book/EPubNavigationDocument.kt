package id.my.rgmtrv.lithium_alt.book

import android.util.Xml
import id.my.rgmtrv.lithium_alt.util.UrlUtils
import id.my.rgmtrv.lithium_alt.util.Utils
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import java.io.IOException
import java.io.InputStream
import java.util.HashMap

class EPubNavigationDocument(private val mInputStream: InputStream) {
    private var mBaseUrl: String? = null
    var pageMap: MutableMap<Int, String>? = null
        private set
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
                if (nextPath.endsWith("/nav")) {
                    var epubType = parser.getAttributeValue(null, "epub:type")
                    if (epubType == null) {
                        epubType = "toc"
                    }
                    if ("toc" == epubType) {
                        mTableMap[epubType] = parseTocTable(parser, simplifiedParser, 0, null)
                    } else if ("page-list" == epubType) {
                        parsePageList(parser, simplifiedParser)
                    }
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
        depth: Int,
        parent: TocEntry?
    ): List<TocEntry> {
        val list = ArrayList<TocEntry>()
        val initialDepth = simplifiedXmlParser.depth
        while (true) {
            val nextPath = simplifiedXmlParser.nextPath(initialDepth) ?: break
            if (nextPath.endsWith("/li/a") || "li/a" == nextPath) {
                val href = xmlPullParser.getAttributeValue(null, "href")
                val title = parseTitle(xmlPullParser)
                if (href != null && title != null) {
                    var decoded = UrlUtils.safeDecode(href, "UTF-8")
                    val base = mBaseUrl
                    if (base != null) {
                        decoded = base + decoded
                    }
                    val entry = TocEntry().apply {
                        this.title = title
                        this.path = base
                        this.url = Utils.normalizePath(decoded)
                        this.depth = depth
                        this.parent = parent
                        this.children = ArrayList()
                    }
                    list.add(entry)
                }
            } else if (nextPath.endsWith("/li/span") || "li/span" == nextPath) {
                val title = parseTitle(xmlPullParser)
                if (title != null) {
                    val entry = TocEntry().apply {
                        this.title = title
                        this.path = mBaseUrl
                        this.depth = depth
                        this.parent = parent
                        this.children = ArrayList()
                    }
                    list.add(entry)
                }
            } else if (nextPath.endsWith("/li/ol") || "li/ol" == nextPath) {
                val lastEntry = if (list.isNotEmpty()) list[list.size - 1] else null
                val lastEntryNeedsUrl = lastEntry != null && lastEntry.url == null
                val subTable = parseTocTable(xmlPullParser, simplifiedXmlParser, depth + 1, lastEntry)
                list.addAll(subTable)
                if (lastEntryNeedsUrl && subTable.isNotEmpty()) {
                    lastEntry?.url = subTable[0].url
                }
            }
        }

        val iterator = list.iterator()
        while (iterator.hasNext()) {
            if (iterator.next().url == null) {
                iterator.remove()
            }
        }

        parent?.children?.addAll(list)
        return list
    }

    @Throws(XmlPullParserException::class, IOException::class)
    private fun parsePageList(
        xmlPullParser: XmlPullParser,
        simplifiedXmlParser: SimplifiedXmlParser
    ) {
        val initialDepth = simplifiedXmlParser.depth
        val pageMap = HashMap<Int, String>()
        this.pageMap = pageMap
        while (true) {
            val nextPath = simplifiedXmlParser.nextPath(initialDepth) ?: return
            if (nextPath.endsWith("/li/a")) {
                var href = xmlPullParser.getAttributeValue(null, "href")
                try {
                    val pageNum = xmlPullParser.nextText().toInt()
                    val base = mBaseUrl
                    if (base != null && href != null) {
                        href = base + href
                    }
                    if (href != null) {
                        pageMap[pageNum] = Utils.normalizePath(href)
                    }
                } catch (e: NumberFormatException) {
                    e.printStackTrace()
                }
            }
        }
    }

    @Throws(XmlPullParserException::class, IOException::class)
    fun parseTitle(xmlPullParser: XmlPullParser): String {
        val sb = StringBuilder()
        while (xmlPullParser.next() != XmlPullParser.END_TAG) {
            when (xmlPullParser.eventType) {
                XmlPullParser.START_TAG -> sb.append(parseTitle(xmlPullParser))
                XmlPullParser.TEXT -> sb.append(xmlPullParser.text)
            }
        }
        return sb.toString()
    }

    fun getTable(name: String): List<TocEntry> {
        return mTableMap[name] ?: ArrayList()
    }
}
