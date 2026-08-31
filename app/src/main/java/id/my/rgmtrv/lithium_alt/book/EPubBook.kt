package id.my.rgmtrv.lithium_alt.book

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.text.TextUtils
import android.util.Log
import android.util.Xml
import id.my.rgmtrv.lithium_alt.db.AnnotationsTable
import id.my.rgmtrv.lithium_alt.db.BooksTable
import id.my.rgmtrv.lithium_alt.exceptions.BookLoadException
import id.my.rgmtrv.lithium_alt.exceptions.BookNotFoundException
import id.my.rgmtrv.lithium_alt.exceptions.EncryptedBookException
import id.my.rgmtrv.lithium_alt.exceptions.MalformedBookException
import id.my.rgmtrv.lithium_alt.themes.AppThemeManager
import id.my.rgmtrv.lithium_alt.util.UrlUtils
import id.my.rgmtrv.lithium_alt.util.Utils
import id.my.rgmtrv.lithium_alt.util.ZipFileCompat
import org.apache.commons.codec.digest.DigestUtils
import org.jsoup.Jsoup
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import java.io.BufferedReader
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.util.HashMap
import java.util.HashSet
import java.util.zip.ZipEntry
import java.util.zip.ZipException

class EPubBook : Book() {
    private var mAdobeFontDecryptor: EPubFontDecryptor? = null
    private var mCreator: String? = null
    private var mGuideCoverHtml: String? = null
    private var mGuideCoverImage: String? = null
    private var mIdpfFontDecryptor: EPubFontDecryptor? = null
    private var mItemRenditionMap: MutableMap<String, Rendition> = HashMap()
    private var mLanguage: String? = null
    private var mLinkedCoverImage: String? = null
    private var mManifestEntries: MutableMap<String, ManifestEntry> = HashMap()
    private var mManifestEntryByFile: MutableMap<String, ManifestEntry> = HashMap()
    private var mPageDirection: Int = 0
    private var mPaperPageMap: MutableMap<Int, String>? = null
    private var mSpineItemRefs: MutableList<String> = ArrayList()
    private var mTitle: String? = null
    private var mTocEntries: MutableList<TocEntry>? = null
    private var mPathOrUri: String? = null
    private var mZip: ZipFileCompat? = null
    private val mFontDecryptorMap: MutableMap<String, EPubFontDecryptor> = HashMap()
    private val mRendition: Rendition = Rendition()

    @Throws(BookLoadException::class)
    public override fun load(pathOrUri: String) {
        Log.d(TAG, "Loading $pathOrUri")
        this.mPathOrUri = pathOrUri
        try {
            this.mZip = ZipFileCompat(pathOrUri)
            try {
                readEpub()
            } catch (e: BookLoadException) {
                close()
                throw e
            }
        } catch (e2: ZipException) {
            val message = e2.message
            if (Build.VERSION.SDK_INT == 24 && message != null && message.contains("too short") &&
                !pathOrUri.startsWith("content://") && !File(pathOrUri).exists()
            ) {
                throw BookNotFoundException()
            }
            throw MalformedBookException(e2)
        } catch (e3: IOException) {
            if (e3 is FileNotFoundException) {
                throw BookNotFoundException(e3)
            }
            throw MalformedBookException(e3)
        } catch (e4: ArrayIndexOutOfBoundsException) {
            throw MalformedBookException("Failed to open ZIP. Internal ZipFile error thrown.", e4)
        } catch (e5: IllegalArgumentException) {
            val message2 = e5.message
            if (message2 != null && message2.contains("MALFORMED")) {
                throw MalformedBookException("Failed to open ZIP. It likely contains non-UTF-8 file names.", e5)
            }
            throw e5
        }
    }

    fun getMimeType(path: String): String? {
        val entry = mManifestEntryByFile[path]
        return entry?.mediaType
    }

    override fun close() {
        try {
            mZip?.close()
        } catch (e: IOException) {
            e.printStackTrace()
        }
        mZip = null
    }

    @Throws(BookLoadException::class)
    protected fun readEpub() {
        val container = readContainer() ?: throw MalformedBookException("No rootfile found in container.xml.")
        mTocEntries = ArrayList()
        mManifestEntries = HashMap()
        mManifestEntryByFile = HashMap()
        mSpineItemRefs = ArrayList()
        mItemRenditionMap = HashMap()
        readEncryptionInfo()
        readOpfFile(container)
    }

    @Throws(BookLoadException::class)
    private fun validateMimeType(): Boolean {
        val zip = mZip ?: return false
        val entry = zip.getEntryFromRoot("mimetype") ?: run {
            Log.e(TAG, "Missing mimetype!")
            return false
        }
        return try {
            zip.getInputStream(entry).use { isStream ->
                BufferedReader(InputStreamReader(isStream)).use { reader ->
                    val line = reader.readLine()
                    if (MIME_TYPE == line) {
                        true
                    } else {
                        Log.e(TAG, "Mime type is incorrect: '$line' expected: '$MIME_TYPE'")
                        false
                    }
                }
            }
        } catch (e: IOException) {
            Log.e(TAG, "Failed to read mimetype", e)
            false
        }
    }

    @Throws(BookLoadException::class)
    private fun readEncryptionInfo() {
        val zip = mZip ?: return
        val entry = zip.getEntryFromRoot("META-INF/encryption.xml") ?: return
        try {
            zip.getInputStream(entry).use { inputStream ->
                val parser = Xml.newPullParser()
                val simplifiedParser = SimplifiedXmlParser(parser)
                parser.setInput(inputStream, null)
                while (true) {
                    val nextPath = simplifiedParser.nextPath() ?: break
                    if ("encryption/EncryptedData" == nextPath) {
                        readEncryptedData(simplifiedParser, parser, simplifiedParser.depth)
                    }
                }
            }
        } catch (e: IOException) {
            throw MalformedBookException("Exception while reading container file.", e)
        } catch (e: XmlPullParserException) {
            throw MalformedBookException("Exception while reading container file.", e)
        }
    }

    @Throws(XmlPullParserException::class, BookLoadException::class, IOException::class)
    private fun readEncryptedData(
        simplifiedXmlParser: SimplifiedXmlParser,
        xmlPullParser: XmlPullParser,
        depth: Int
    ) {
        val hashSet = HashSet<String>()
        var decryptor: EPubFontDecryptor? = null
        while (true) {
            val nextPath = simplifiedXmlParser.nextPath(depth)
            if (nextPath == null) {
                if (decryptor == null) {
                    return
                }
                for (uri in hashSet) {
                    mFontDecryptorMap[uri] = decryptor
                }
                return
            }
            if (nextPath == "EncryptionMethod") {
                val algorithm = xmlPullParser.getAttributeValue(null, "Algorithm") ?: continue
                when (algorithm) {
                    "http://ns.adobe.com/pdf/enc#RC" -> {
                        val ad = mAdobeFontDecryptor ?: EPubFontDecryptor().also { mAdobeFontDecryptor = it }
                        decryptor = ad
                    }
                    "http://www.idpf.org/2008/embedding" -> {
                        val idpf = mIdpfFontDecryptor ?: EPubFontDecryptor().also { mIdpfFontDecryptor = it }
                        decryptor = idpf
                    }
                    else -> throw EncryptedBookException("$algorithm is not supported.")
                }
            } else if (nextPath == "CipherData/CipherReference") {
                val uri = xmlPullParser.getAttributeValue(null, "URI")
                if (uri != null) {
                    hashSet.add(uri)
                }
            }
        }
    }

    @Throws(BookLoadException::class)
    private fun readContainer(): String? {
        val zip = mZip ?: return null
        val entry = zip.getEntryFromRoot("META-INF/container.xml")
            ?: throw MalformedBookException("Missing META-INF/container.xml!")
        try {
            zip.getInputStream(entry).use { inputStream ->
                val parser = Xml.newPullParser()
                val simplifiedParser = SimplifiedXmlParser(parser)
                parser.setInput(inputStream, null)
                while (true) {
                    val nextPath = simplifiedParser.nextPath() ?: return null
                    if ("container/rootfiles/rootfile" == nextPath) {
                        val mediaType = parser.getAttributeValue(null, "media-type")
                        val fullPath = parser.getAttributeValue(null, "full-path")
                        if (mediaType == null || mediaType == "application/oebps-package+xml") {
                            return fullPath
                        }
                        Log.e(TAG, "Unknown media-type '$mediaType'")
                    }
                }
            }
        } catch (e: IOException) {
            throw MalformedBookException("Exception while reading container file.", e)
        } catch (e: XmlPullParserException) {
            throw MalformedBookException("Exception while reading container file.", e)
        }
    }

    @Throws(BookLoadException::class)
    private fun readOpfFile(opfPath: String) {
        val pathFromUrl = Utils.getPathFromUrl(opfPath)
        val zip = mZip ?: throw MalformedBookException("ZIP file is closed")
        val entry = zip.getEntryFromRoot(opfPath)
            ?: throw MalformedBookException("Missing referenced root-file '$opfPath'")
        try {
            val parser = Xml.newPullParser()
            val simplifiedParser = SimplifiedXmlParser(parser)
            zip.getInputStream(entry).use { inputStream ->
                parser.setInput(inputStream, null)
                parser.setFeature("http://xmlpull.org/v1/doc/features.html#process-namespaces", false)
                var navDocPath: String? = null
                var ncxDocId: String? = null
                var uniqueIdentifierName: String? = null
                var uniqueIdentifierValue: String? = null
                var coverMetaId: String? = null
                while (true) {
                    val nextPath = simplifiedParser.nextPath()
                    if (nextPath != null) {
                        when (nextPath) {
                            "package" -> {
                                uniqueIdentifierName = parser.getAttributeValue(null, "unique-identifier")
                            }
                            "package/metadata/title", "package/metadata/dc-metadata/title" -> {
                                mTitle = parser.nextText()
                            }
                            "package/metadata/creator", "package/metadata/dc-metadata/creator" -> {
                                mCreator = parser.nextText()
                            }
                            "package/metadata/identifier", "package/metadata/dc-metadata/identifier" -> {
                                val id = parser.getAttributeValue(null, "id")
                                if (uniqueIdentifierName != null && uniqueIdentifierName == id) {
                                    uniqueIdentifierValue = parser.nextText()
                                }
                            }
                            "package/metadata/language", "package/metadata/dc-metadata/language" -> {
                                mLanguage = parser.nextText().trim()
                            }
                            "package/metadata/meta" -> {
                                val name = parser.getAttributeValue(null, "name")
                                val property = parser.getAttributeValue(null, "property")
                                val text = parser.nextText()
                                if ("rendition:layout" == property) {
                                    when (text) {
                                        "pre-paginated" -> mRendition.layoutStyle = Rendition.LAYOUT_FIXED
                                        "reflowable" -> mRendition.layoutStyle = Rendition.LAYOUT_REFLOW
                                    }
                                } else if ("rendition:flow" == property) {
                                    when (text) {
                                        "paginated" -> mRendition.flowStyle = Rendition.FLOW_PAGED
                                        "scrolled-continuous", "scrolled-doc" -> mRendition.flowStyle = Rendition.FLOW_SCROLLED
                                        AppThemeManager.VALUE_AUTO -> mRendition.flowStyle = Rendition.UNSPECIFIED
                                    }
                                } else if (BooksTable.COLUMN_COVER == name) {
                                    coverMetaId = parser.getAttributeValue(null, "content")
                                }
                            }
                            "package/manifest/item" -> {
                                val id = parser.getAttributeValue(null, "id")
                                val href = parser.getAttributeValue(null, "href")
                                var mediaType = parser.getAttributeValue(null, "media-type")
                                val properties = parser.getAttributeValue(null, "properties")
                                if (href != null && id != null) {
                                    if ("application/x-ibooks-html" == mediaType) {
                                        mediaType = parser.getAttributeValue(null, "ibooks:real-media-type") ?: "text/html"
                                        mItemRenditionMap[id] = Rendition.withLayoutStyle(Rendition.LAYOUT_FIXED)
                                    }
                                    val decodedHref = Utils.normalizePath(pathFromUrl + UrlUtils.safeDecode(href, "UTF-8"))
                                    val item = ManifestEntry().apply {
                                        this.id = id
                                        this.href = decodedHref
                                        this.mediaType = mediaType
                                    }
                                    mManifestEntries[id] = item
                                    mManifestEntryByFile[decodedHref] = item
                                    if ("cover-image" == properties) {
                                        mLinkedCoverImage = pathFromUrl + href
                                    } else if ("nav" == properties) {
                                        navDocPath = pathFromUrl + href
                                    }
                                }
                            }
                            "package/spine" -> {
                                val toc = parser.getAttributeValue(null, "toc")
                                if (toc != null) {
                                    ncxDocId = toc
                                }
                                mPageDirection = if ("rtl" == parser.getAttributeValue(null, "page-progression-direction")) {
                                    Book.DIRECTION_RTL
                                } else {
                                    Book.DIRECTION_LTR
                                }
                            }
                            "package/spine/itemref" -> {
                                val idref = parser.getAttributeValue(null, "idref")
                                val linear = parser.getAttributeValue(null, "linear")
                                if ((linear == null || "no" != linear) && idref != null && !mSpineItemRefs.contains(idref)) {
                                    mSpineItemRefs.add(idref)
                                    val properties = parser.getAttributeValue(null, "properties")
                                    if (properties != null) {
                                        val parts = properties.split(" ")
                                        val rendition = Rendition(mRendition)
                                        for (part in parts) {
                                            when (part) {
                                                "rendition:layout-pre-paginated" -> rendition.layoutStyle = Rendition.LAYOUT_FIXED
                                                "rendition:layout-reflowable" -> rendition.layoutStyle = Rendition.LAYOUT_REFLOW
                                                "rendition:flow-paginated" -> rendition.flowStyle = Rendition.FLOW_PAGED
                                                "rendition:flow-scrolled-continuous", "rendition:flow-scrolled-doc" -> rendition.flowStyle = Rendition.FLOW_SCROLLED
                                                "rendition:flow-auto" -> rendition.flowStyle = Rendition.UNSPECIFIED
                                            }
                                        }
                                        mItemRenditionMap[idref] = rendition
                                    }
                                }
                            }
                            "package/guide/reference" -> {
                                val type = parser.getAttributeValue(null, AnnotationsTable.COLUMN_TYPE)
                                val href = parser.getAttributeValue(null, "href")
                                if (href != null) {
                                    if (BooksTable.COLUMN_COVER == type) {
                                        val stripped = Utils.stripHashFromUrl(href)
                                        val lower = stripped.lowercase()
                                        if (lower.endsWith(".xhtml") || lower.endsWith(".html") || lower.endsWith(".htm")) {
                                            mGuideCoverHtml = Utils.normalizePath(pathFromUrl + UrlUtils.safeDecode(stripped, "UTF-8"))
                                        }
                                    } else if ("other.ms-coverimage-standard" == type) {
                                        mGuideCoverImage = Utils.normalizePath(pathFromUrl + UrlUtils.safeDecode(href, "UTF-8"))
                                    }
                                }
                            }
                        }
                    } else {
                        // End of OPF parsing
                        if (navDocPath == null || !readNavDocument(navDocPath)) {
                            if (navDocPath != null) {
                                Log.e(TAG, "Failed to read nav document, falling back to ncx.")
                            }
                            val ncxEntry = mManifestEntries[ncxDocId]
                            val ncxHref = ncxEntry?.href
                            if (ncxHref != null) {
                                readNcxFile(ncxHref)
                            }
                        }
                        if (mSpineItemRefs.isEmpty()) {
                            throw MalformedBookException("Book has no spine items.")
                        }
                        val visitedHrefs = HashSet<String>()
                        val iterator = mSpineItemRefs.iterator()
                        while (iterator.hasNext()) {
                            val idref = iterator.next()
                            val entryItem = mManifestEntries[idref]
                                ?: throw MalformedBookException("Manifest item '$idref' referenced by the spine does not exist.")
                            val entryHref = entryItem.href
                            if (entryHref != null) {
                                if (visitedHrefs.contains(entryHref)) {
                                    iterator.remove()
                                } else {
                                    visitedHrefs.add(entryHref)
                                    if (zip.getEntryFromRoot(entryHref) == null) {
                                        throw MalformedBookException("File '$entryHref' referenced by the spine (item '$idref') does not exist.")
                                    }
                                }
                            }
                        }
                        val idpf = mIdpfFontDecryptor
                        if (idpf != null) {
                            if (uniqueIdentifierValue != null) {
                                idpf.setKey(DigestUtils.sha(uniqueIdentifierValue.replace(" ", "").replace("\t", "").replace("\r", "").replace("\n", "")))
                                idpf.setStop(1040)
                            } else {
                                Log.e(TAG, "Book uses IDPF font mangling, but no id is provided.")
                            }
                        }
                        val adobe = mAdobeFontDecryptor
                        if (adobe != null) {
                            if (uniqueIdentifierValue != null) {
                                val cleanId = uniqueIdentifierValue.replace("urn:uuid:", "").replace("-", "")
                                if (cleanId.matches("^[a-fA-F0-9]{32}$".toRegex())) {
                                    val bArr = ByteArray(16)
                                    var i = 0
                                    while (i < 32) {
                                        val i2 = i + 2
                                        bArr[i / 2] = cleanId.substring(i, i2).toInt(16).toByte()
                                        i = i2
                                    }
                                    adobe.setKey(bArr)
                                    adobe.setStop(1024)
                                } else {
                                    Log.e(TAG, "Book uses Adobe font mangling, but the id specified is not a valid UUID: $uniqueIdentifierValue")
                                }
                            } else {
                                Log.e(TAG, "Book uses Adobe font mangling, but no id is provided.")
                            }
                        }
                        if (mLinkedCoverImage == null && coverMetaId != null) {
                            val coverEntry = mManifestEntries[coverMetaId]
                            if (coverEntry != null) {
                                mLinkedCoverImage = coverEntry.href
                            }
                        }
                        val title = mTitle
                        if (title == null || title.trim().isEmpty()) {
                            val name = mPathOrUri ?: ""
                            var fileName = name.substring(name.lastIndexOf("/") + 1)
                            val lastEpub = fileName.lowercase().lastIndexOf(".epub")
                            if (lastEpub > -1) {
                                fileName = fileName.substring(0, lastEpub)
                            }
                            mTitle = fileName
                        }
                        return
                    }
                }
            }
        } catch (e: IOException) {
            throw MalformedBookException("Exception while reading OPF file", e)
        } catch (e: XmlPullParserException) {
            throw MalformedBookException("Exception while reading OPF file", e)
        }
    }

    private fun readNavDocument(navPath: String): Boolean {
        val zip = mZip ?: return false
        val entry = zip.getEntryFromRoot(navPath) ?: run {
            Log.e(TAG, "Missing referenced nav file '$navPath'")
            return false
        }
        val pathFromUrl = Utils.getPathFromUrl(navPath)
        val stream = zip.getInputStream(entry) ?: return false
        return try {
            stream.use { inputStream ->
                val navDoc = EPubNavigationDocument(inputStream)
                navDoc.setBaseUrl(pathFromUrl)
                navDoc.parse()
                mTocEntries = navDoc.getTable("toc").toMutableList()
                mPaperPageMap = navDoc.pageMap
                true
            }
        } catch (e: IOException) {
            e.printStackTrace()
            false
        }
    }

    private fun readNcxFile(ncxPath: String): Boolean {
        val zip = mZip ?: return false
        val entry = zip.getEntryFromRoot(ncxPath) ?: run {
            Log.e(TAG, "Missing referenced ncx file '$ncxPath'")
            return false
        }
        val pathFromUrl = Utils.getPathFromUrl(ncxPath)
        val stream = zip.getInputStream(entry) ?: return false
        return try {
            stream.use { inputStream ->
                val ncxDoc = EPubNcxDocument(inputStream)
                ncxDoc.setBaseUrl(pathFromUrl)
                ncxDoc.parse()
                mTocEntries = ncxDoc.getTable("toc").toMutableList()
                true
            }
        } catch (e: IOException) {
            e.printStackTrace()
            false
        }
    }

    fun getInputStreamForFile(filePath: String): InputStream? {
        val zip = mZip ?: return null
        val entry = zip.getEntryFromRoot(filePath) ?: run {
            Log.e(TAG, "Zip entry '$filePath' doesn't exist!")
            return null
        }
        return try {
            val inputStream = zip.getInputStream(entry) ?: return null
            val decryptor = mFontDecryptorMap[filePath]
            if (decryptor == null || !decryptor.isValid) inputStream else decryptor.decrypt(inputStream)
        } catch (e: IOException) {
            e.printStackTrace()
            null
        }
    }

    fun containsFile(filePath: String): Boolean {
        return mZip?.getEntryFromRoot(filePath) != null
    }

    override val title: String?
        get() = mTitle

    override val creator: String?
        get() = mCreator

    override val pageDirection: Int
        get() = mPageDirection

    override val language: String?
        get() = mLanguage

    override val tocEntries: List<TocEntry>?
        get() = mTocEntries

    override fun findTocEntry(url: String): TocEntry? {
        val entries = mTocEntries ?: return null
        for (tocEntry in entries) {
            if (url.equals(tocEntry.url, ignoreCase = true)) {
                return tocEntry
            }
        }
        return null
    }

    override val paperPages: Set<Int>
        get() = mPaperPageMap?.keys ?: emptySet()

    override val searchProvider: SearchProvider
        get() = EPubSearchProvider(this)

    fun nextSpineItem(currentPath: String?): String? {
        val nextId: String
        if (currentPath != null) {
            val manifestEntry = mManifestEntryByFile[currentPath] ?: return null
            val idx = mSpineItemRefs.indexOf(manifestEntry.id)
            if (idx == -1 || idx == mSpineItemRefs.size - 1) {
                return null
            }
            nextId = mSpineItemRefs[idx + 1]
        } else {
            if (mSpineItemRefs.isEmpty()) return null
            nextId = mSpineItemRefs[0]
        }
        return mManifestEntries[nextId]?.href
    }

    fun previousSpineItem(currentPath: String?): String? {
        val prevId: String
        if (currentPath != null) {
            val manifestEntry = mManifestEntryByFile[currentPath] ?: return null
            val idx = mSpineItemRefs.indexOf(manifestEntry.id)
            if (idx == -1 || idx == 0) {
                return null
            }
            prevId = mSpineItemRefs[idx - 1]
        } else {
            if (mSpineItemRefs.isEmpty()) return null
            prevId = mSpineItemRefs[mSpineItemRefs.size - 1]
        }
        return mManifestEntries[prevId]?.href
    }

    private fun decodeBitmapForSize(path: String, width: Int, height: Int): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        var stream = getInputStreamForFile(path) ?: return null
        BitmapFactory.decodeStream(stream, null, options)
        try {
            stream.close()
        } catch (e: IOException) {
            e.printStackTrace()
        }
        options.inJustDecodeBounds = false
        options.inSampleSize = Utils.calculateInSampleSize(options, width, height)
        stream = getInputStreamForFile(path) ?: return null
        val bitmap = BitmapFactory.decodeStream(stream, null, options)
        try {
            stream.close()
        } catch (e2: IOException) {
            e2.printStackTrace()
        }
        return bitmap
    }

    private fun renderCoverBitmap(context: Context): Bitmap? {
        val thumbSize = Utils.dpToPx(context, Book.THUMBNAIL_SIZE)
        val linkedCover = mLinkedCoverImage
        if (linkedCover != null) {
            val bitmap = decodeBitmapForSize(linkedCover, thumbSize, thumbSize)
            if (bitmap != null) {
                return scaleToThumbnail(context, bitmap)
            }
        }
        val guideCoverHtml = mGuideCoverHtml
        if (guideCoverHtml != null) {
            val inferred = inferImageFromHtmlCover(guideCoverHtml)
            if (inferred != null) {
                val bitmap = decodeBitmapForSize(inferred, thumbSize, thumbSize)
                if (bitmap != null) {
                    return scaleToThumbnail(context, bitmap)
                }
            }
        }
        val guideCoverImage = mGuideCoverImage
        if (guideCoverImage != null) {
            val bitmap = decodeBitmapForSize(guideCoverImage, thumbSize, thumbSize)
            if (bitmap != null) {
                return scaleToThumbnail(context, bitmap)
            }
        }
        val zip = mZip
        if (zip?.getEntryFromRoot("iTunesArtwork") != null) {
            val bitmap = decodeBitmapForSize("iTunesArtwork", thumbSize, thumbSize)
            if (bitmap != null) {
                return scaleToThumbnail(context, bitmap)
            }
        }
        if (mSpineItemRefs.isNotEmpty()) {
            val firstEntry = mManifestEntries[mSpineItemRefs[0]]
            val firstHref = firstEntry?.href
            if (firstHref != null && (firstHref.endsWith(".png") || firstHref.endsWith(".jpeg") || firstHref.endsWith(".jpg"))) {
                val bitmap = decodeBitmapForSize(firstHref, thumbSize, thumbSize)
                if (bitmap != null) {
                    return scaleToThumbnail(context, bitmap)
                }
            }
        }
        return null
    }

    private fun inferImageFromHtmlCover(coverHtmlPath: String): String? {
        val stream = getInputStreamForFile(coverHtmlPath) ?: return null
        return try {
            stream.use { inputStream ->
                val pathFromUrl = Utils.getPathFromUrl(coverHtmlPath)
                val document = Jsoup.parse(inputStream, "UTF-8", "/")
                if (document.body().text().trim().isNotEmpty()) {
                    return null
                }
                val imgElements = document.getElementsByTag("img")
                if (imgElements.size == 1) {
                    return Utils.normalizePath(pathFromUrl + UrlUtils.safeDecode(imgElements[0].attr("src"), "UTF-8"))
                }
                val svgElements = document.getElementsByTag("svg")
                if (svgElements.size == 1) {
                    val imageElements = svgElements[0].getElementsByTag("image")
                    if (imageElements.size == 1) {
                        val element = imageElements[0]
                        var attr = element.attr("href")
                        val xlinkAttr = element.attr("xlink:href")
                        if (TextUtils.isEmpty(attr)) {
                            attr = xlinkAttr
                        }
                        return Utils.normalizePath(pathFromUrl + UrlUtils.safeDecode(attr, "UTF-8"))
                    }
                }
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    override fun getCoverBitmap(context: Context): Bitmap? {
        return renderCoverBitmap(context)
    }

    fun getItemRendition(filePath: String): Rendition {
        val entry = mManifestEntryByFile[filePath] ?: return mRendition
        val itemRendition = mItemRenditionMap[entry.id]
        return itemRendition ?: mRendition
    }

    val paperPageMap: Map<Int, String>?
        get() = mPaperPageMap

    class ManifestEntry {
        @JvmField var href: String? = null
        @JvmField var id: String? = null
        @JvmField var mediaType: String? = null
    }

    companion object {
        private const val MIME_TYPE = "application/epub+zip"
        private const val TAG = "EPubBook"
    }
}
