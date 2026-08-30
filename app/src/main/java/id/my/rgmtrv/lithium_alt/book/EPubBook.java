package id.my.rgmtrv.lithium_alt.book;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.text.TextUtils;
import android.util.Log;
import android.util.Xml;
import id.my.rgmtrv.lithium_alt.db.AnnotationsTable;
import id.my.rgmtrv.lithium_alt.db.BooksTable;
import id.my.rgmtrv.lithium_alt.exceptions.BookLoadException;
import id.my.rgmtrv.lithium_alt.exceptions.BookNotFoundException;
import id.my.rgmtrv.lithium_alt.exceptions.EncryptedBookException;
import id.my.rgmtrv.lithium_alt.exceptions.MalformedBookException;
import id.my.rgmtrv.lithium_alt.themes.AppThemeManager;
import id.my.rgmtrv.lithium_alt.util.UrlUtils;
import id.my.rgmtrv.lithium_alt.util.Utils;
import id.my.rgmtrv.lithium_alt.util.ZipFileCompat;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import org.apache.commons.codec.digest.DigestUtils;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

public class EPubBook extends Book {
    private static final String MIME_TYPE = "application/epub+zip";
    private static final String TAG = "EPubBook";
    private EPubFontDecryptor mAdobeFontDecryptor;
    private String mCreator;
    private String mGuideCoverHtml;
    private String mGuideCoverImage;
    private EPubFontDecryptor mIdpfFontDecryptor;
    private Map<String, Rendition> mItemRenditionMap;
    private String mLanguage;
    private String mLinkedCoverImage;
    private Map<String, ManifestEntry> mManifestEntries;
    private Map<String, ManifestEntry> mManifestEntryByFile;
    private int mPageDirection;
    private Map<Integer, String> mPaperPageMap;
    private List<String> mSpineItemRefs;
    private String mTitle;
    private List<TocEntry> mTocEntries;
    private ZipFileCompat mZip;
    private Map<String, EPubFontDecryptor> mFontDecryptorMap = new HashMap();
    private Rendition mRendition = new Rendition();

    @Override // id.my.rgmtrv.lithium_alt.book.Book
    protected void load(String str) throws BookLoadException {
        Log.d(TAG, "Loading " + str);
        try {
            this.mZip = new ZipFileCompat(str);
            try {
                readEpub();
            } catch (BookLoadException e) {
                close();
                throw e;
            }
        } catch (ZipException e2) {
            String message = e2.getMessage();
            if (Build.VERSION.SDK_INT == 24 && message != null && message.contains("too short") && !str.startsWith("content://") && !new File(str).exists()) {
                throw new BookNotFoundException();
            }
            throw new MalformedBookException(e2);
        } catch (IOException e3) {
            if (e3 instanceof FileNotFoundException) {
                throw new BookNotFoundException(e3);
            }
            throw new MalformedBookException(e3);
        } catch (ArrayIndexOutOfBoundsException e4) {
            throw new MalformedBookException("Failed to open ZIP. Internal ZipFile error thrown.", e4);
        } catch (IllegalArgumentException e5) {
            String message2 = e5.getMessage();
            if (message2 != null && message2.contains("MALFORMED")) {
                throw new MalformedBookException("Failed to open ZIP. It likely contains non-UTF-8 file names.", e5);
            }
            throw e5;
        }
    }

    public String getMimeType(String str) {
        ManifestEntry manifestEntry = this.mManifestEntryByFile.get(str);
        if (manifestEntry != null) {
            return manifestEntry.mediaType;
        }
        return null;
    }

    @Override // id.my.rgmtrv.lithium_alt.book.Book
    public void close() {
        try {
            this.mZip.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
        this.mZip = null;
    }

    protected void readEpub() throws BookLoadException {
        String container = readContainer();
        if (container == null) {
            throw new MalformedBookException("No rootfile found in container.xml.");
        }
        this.mTocEntries = new ArrayList();
        this.mManifestEntries = new HashMap();
        this.mManifestEntryByFile = new HashMap();
        this.mSpineItemRefs = new ArrayList();
        this.mItemRenditionMap = new HashMap();
        readEncryptionInfo();
        readOpfFile(container);
    }

    
    
    
    
    
    
    
    
    
    
    
    
    private boolean validateMimeType() throws BookLoadException {
        ZipEntry entryFromRoot = this.mZip.getEntryFromRoot("mimetype");
        if (entryFromRoot == null) {
            Log.e(TAG, "Missing mimetype!");
            return false;
        }
        try (InputStream is = this.mZip.getInputStream(entryFromRoot);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
            String line = reader.readLine();
            if (MIME_TYPE.equals(line)) {
                return true;
            }
            Log.e(TAG, "Mime type is incorrect: '" + line + "' expected: '" + MIME_TYPE + "'");
            return false;
        } catch (IOException e) {
            Log.e(TAG, "Failed to read mimetype", e);
            return false;
        }
    }

    
    
    
    
    
    
    
    private void readEncryptionInfo() throws BookLoadException {
        ZipEntry entryFromRoot = this.mZip.getEntryFromRoot("META-INF/encryption.xml");
        if (entryFromRoot == null) {
            return;
        }
        try (InputStream inputStream = this.mZip.getInputStream(entryFromRoot)) {
            XmlPullParser xmlPullParserNewPullParser = Xml.newPullParser();
            SimplifiedXmlParser simplifiedXmlParser = new SimplifiedXmlParser(xmlPullParserNewPullParser);
            xmlPullParserNewPullParser.setInput(inputStream, null);
            while (true) {
                String strNextPath = simplifiedXmlParser.nextPath();
                if (strNextPath == null) {
                    break;
                }
                if ("encryption/EncryptedData".equals(strNextPath)) {
                    readEncryptedData(simplifiedXmlParser, xmlPullParserNewPullParser, simplifiedXmlParser.getDepth());
                }
            }
        } catch (IOException | XmlPullParserException e) {
            throw new MalformedBookException("Exception while reading container file.", e);
        }
    }

    private void readEncryptedData(SimplifiedXmlParser simplifiedXmlParser, XmlPullParser xmlPullParser, int i) throws XmlPullParserException, BookLoadException, IOException {
        HashSet hashSet = new HashSet();
        EPubFontDecryptor ePubFontDecryptor = null;
        while (true) {
            String strNextPath = simplifiedXmlParser.nextPath(i);
            if (strNextPath == null) {
                if (ePubFontDecryptor == null) {
                    return;
                }
                Iterator it = hashSet.iterator();
                while (it.hasNext()) {
                    this.mFontDecryptorMap.put((String) it.next(), ePubFontDecryptor);
                }
                return;
            }
            strNextPath.hashCode();
            if (strNextPath.equals("EncryptionMethod")) {
                String attributeValue = xmlPullParser.getAttributeValue(null, "Algorithm");
                if (attributeValue == null) {
                    continue;
                } else {
                    attributeValue.hashCode();
                    if (attributeValue.equals("http://ns.adobe.com/pdf/enc#RC")) {
                        if (this.mAdobeFontDecryptor == null) {
                            this.mAdobeFontDecryptor = new EPubFontDecryptor();
                        }
                        ePubFontDecryptor = this.mAdobeFontDecryptor;
                    } else if (attributeValue.equals("http://www.idpf.org/2008/embedding")) {
                        if (this.mIdpfFontDecryptor == null) {
                            this.mIdpfFontDecryptor = new EPubFontDecryptor();
                        }
                        ePubFontDecryptor = this.mIdpfFontDecryptor;
                    } else {
                        throw new EncryptedBookException(attributeValue + " is not supported.");
                    }
                }
            } else if (strNextPath.equals("CipherData/CipherReference")) {
                hashSet.add(xmlPullParser.getAttributeValue(null, "URI"));
            }
        }
    }

    
    
    
    
    
    
    
    private String readContainer() throws BookLoadException {
        ZipEntry entryFromRoot = this.mZip.getEntryFromRoot("META-INF/container.xml");
        if (entryFromRoot == null) {
            throw new MalformedBookException("Missing META-INF/container.xml!");
        }
        try (InputStream inputStream = this.mZip.getInputStream(entryFromRoot)) {
            XmlPullParser xmlPullParserNewPullParser = Xml.newPullParser();
            SimplifiedXmlParser simplifiedXmlParser = new SimplifiedXmlParser(xmlPullParserNewPullParser);
            xmlPullParserNewPullParser.setInput(inputStream, null);
            while (true) {
                String strNextPath = simplifiedXmlParser.nextPath();
                if (strNextPath == null) {
                    return null;
                }
                if ("container/rootfiles/rootfile".equals(strNextPath)) {
                    String attributeValue = xmlPullParserNewPullParser.getAttributeValue(null, "media-type");
                    String attributeValue2 = xmlPullParserNewPullParser.getAttributeValue(null, "full-path");
                    if (attributeValue == null || attributeValue.equals("application/oebps-package+xml")) {
                        return attributeValue2;
                    }
                    Log.e(TAG, "Unknown media-type '" + attributeValue + "'");
                }
            }
        } catch (IOException | XmlPullParserException e) {
            throw new MalformedBookException("Exception while reading container file.", e);
        }
    }

    
    
    
    
    
    
    
    
    
    private void readOpfFile(String str) throws BookLoadException {
        ManifestEntry manifestEntry;
        byte b;
        Object obj;
        byte b2;
        byte b3;
        byte b4;
        String pathFromUrl = Utils.getPathFromUrl(str);
        ZipEntry entryFromRoot = this.mZip.getEntryFromRoot(str);
        if (entryFromRoot == null) {
            throw new MalformedBookException("Missing referenced root-file '" + str + "'");
        }
        try {
            XmlPullParser xmlPullParserNewPullParser = Xml.newPullParser();
            SimplifiedXmlParser simplifiedXmlParser = new SimplifiedXmlParser(xmlPullParserNewPullParser);
            try (InputStream inputStream = this.mZip.getInputStream(entryFromRoot)) {
                xmlPullParserNewPullParser.setInput(inputStream, null);
                xmlPullParserNewPullParser.setFeature("http://xmlpull.org/v1/doc/features.html#process-namespaces", false);
                String str2 = null;
                String str3 = null;
                String attributeValue = null;
                String strNextText = null;
                String attributeValue2 = null;
                while (true) {
                    String strNextPath = simplifiedXmlParser.nextPath();
                    if (strNextPath != null) {
                        switch (strNextPath.hashCode()) {
                            case -1950299377:
                                if (strNextPath.equals("package/metadata/dc-metadata/title")) {
                                    b = 2;
                                } else {
                                    b = -1;
                                }
                                break;
                            case -1139331008:
                                if (strNextPath.equals("package/metadata/identifier")) {
                                    b = 5;
                                } else {
                                    b = -1;
                                }
                                break;
                            case -1133127972:
                                if (strNextPath.equals("package/metadata/meta")) {
                                    b = 9;
                                } else {
                                    b = -1;
                                }
                                break;
                            case -807062458:
                                if (strNextPath.equals("package")) {
                                    b = 0;
                                } else {
                                    b = -1;
                                }
                                break;
                            case -774143765:
                                if (strNextPath.equals("package/spine/itemref")) {
                                    b = 12;
                                } else {
                                    b = -1;
                                }
                                break;
                            case -760644511:
                                if (strNextPath.equals("package/metadata/title")) {
                                    b = 1;
                                } else {
                                    b = -1;
                                }
                                break;
                            case -158312401:
                                if (strNextPath.equals("package/guide/reference")) {
                                    b = 13;
                                } else {
                                    b = -1;
                                }
                                break;
                            case 143331503:
                                if (strNextPath.equals("package/metadata/language")) {
                                    b = 7;
                                } else {
                                    b = -1;
                                }
                                break;
                            case 568278362:
                                if (strNextPath.equals("package/spine")) {
                                    b = 11;
                                } else {
                                    b = -1;
                                }
                                break;
                            case 703846179:
                                if (strNextPath.equals("package/metadata/dc-metadata/creator")) {
                                    b = 4;
                                } else {
                                    b = -1;
                                }
                                break;
                            case 1205345089:
                                if (strNextPath.equals("package/metadata/dc-metadata/language")) {
                                    b = 8;
                                } else {
                                    b = -1;
                                }
                                break;
                            case 1500871669:
                                if (strNextPath.equals("package/metadata/creator")) {
                                    b = 3;
                                } else {
                                    b = -1;
                                }
                                break;
                            case 1548475986:
                                if (strNextPath.equals("package/metadata/dc-metadata/identifier")) {
                                    b = 6;
                                } else {
                                    b = -1;
                                }
                                break;
                            case 1982884074:
                                if (strNextPath.equals("package/manifest/item")) {
                                    b = 10;
                                } else {
                                    b = -1;
                                }
                                break;
                            default:
                                b = -1;
                                break;
                        }
                        simplifiedXmlParser = simplifiedXmlParser;
                        String str4 = attributeValue2;
                        switch (b) {
                            case 0:
                                obj = null;
                                attributeValue = xmlPullParserNewPullParser.getAttributeValue(null, "unique-identifier");
                                attributeValue2 = str4;
                                break;
                            case 1:
                            case 2:
                                this.mTitle = xmlPullParserNewPullParser.nextText();
                                obj = null;
                                attributeValue2 = str4;
                                break;
                            case 3:
                            case 4:
                                this.mCreator = xmlPullParserNewPullParser.nextText();
                                obj = null;
                                attributeValue2 = str4;
                                break;
                            case 5:
                            case 6:
                                String attributeValue3 = xmlPullParserNewPullParser.getAttributeValue(null, "id");
                                if (attributeValue != null && attributeValue.equals(attributeValue3)) {
                                    strNextText = xmlPullParserNewPullParser.nextText();
                                    attributeValue2 = str4;
                                    obj = null;
                                }
                                obj = null;
                                attributeValue2 = str4;
                                break;
                            case 7:
                            case 8:
                                this.mLanguage = xmlPullParserNewPullParser.nextText().trim();
                                obj = null;
                                attributeValue2 = str4;
                                break;
                            case 9:
                                String attributeValue4 = xmlPullParserNewPullParser.getAttributeValue(null, "name");
                                String attributeValue5 = xmlPullParserNewPullParser.getAttributeValue(null, "property");
                                String strNextText2 = xmlPullParserNewPullParser.nextText();
                                if ("rendition:layout".equals(attributeValue5)) {
                                    int iHashCode = strNextText2.hashCode();
                                    if (iHashCode != -1310779357) {
                                        if (iHashCode == -1062110533 && strNextText2.equals("reflowable")) {
                                            b3 = 1;
                                        } else {
                                            b3 = -1;
                                        }
                                    } else if (strNextText2.equals("pre-paginated")) {
                                        b3 = 0;
                                    } else {
                                        b3 = -1;
                                    }
                                    if (b3 == 0) {
                                        this.mRendition.layoutStyle = 2;
                                    } else if (b3 == 1) {
                                        this.mRendition.layoutStyle = 1;
                                    }
                                } else if (!"rendition:flow".equals(attributeValue5)) {
                                    if (BooksTable.COLUMN_COVER.equals(attributeValue4)) {
                                        attributeValue2 = xmlPullParserNewPullParser.getAttributeValue(null, "content");
                                        obj = null;
                                    }
                                    break;
                                } else {
                                    switch (strNextText2.hashCode()) {
                                        case -1310935216:
                                            if (strNextText2.equals("scrolled-continuous")) {
                                                b2 = 1;
                                            } else {
                                                b2 = -1;
                                            }
                                            break;
                                        case -240158697:
                                            if (strNextText2.equals("scrolled-doc")) {
                                                b2 = 2;
                                            } else {
                                                b2 = -1;
                                            }
                                            break;
                                        case 3005871:
                                            if (strNextText2.equals(AppThemeManager.VALUE_AUTO)) {
                                                b2 = 3;
                                            } else {
                                                b2 = -1;
                                            }
                                            break;
                                        case 1011692237:
                                            if (strNextText2.equals("paginated")) {
                                                b2 = 0;
                                            } else {
                                                b2 = -1;
                                            }
                                            break;
                                        default:
                                            b2 = -1;
                                            break;
                                    }
                                    if (b2 == 0) {
                                        this.mRendition.flowStyle = 1;
                                    } else if (b2 == 1 || b2 == 2) {
                                        this.mRendition.flowStyle = 2;
                                    } else if (b2 == 3) {
                                        this.mRendition.flowStyle = 0;
                                    }
                                }
                                obj = null;
                                attributeValue2 = str4;
                                break;
                            case 10:
                                String attributeValue6 = xmlPullParserNewPullParser.getAttributeValue(null, "id");
                                String attributeValue7 = xmlPullParserNewPullParser.getAttributeValue(null, "href");
                                String attributeValue8 = xmlPullParserNewPullParser.getAttributeValue(null, "media-type");
                                String attributeValue9 = xmlPullParserNewPullParser.getAttributeValue(null, "properties");
                                if (attributeValue7 == null) {
                                    obj = null;
                                } else {
                                    if ("application/x-ibooks-html".equals(attributeValue8)) {
                                        attributeValue8 = xmlPullParserNewPullParser.getAttributeValue(null, "ibooks:real-media-type");
                                        if (attributeValue8 == null) {
                                            attributeValue8 = "text/html";
                                        }
                                        if (attributeValue6 != null) {
                                            this.mItemRenditionMap.put(attributeValue6, Rendition.withLayoutStyle(2));
                                        }
                                    }
                                    ManifestEntry manifestEntry2 = new ManifestEntry();
                                    manifestEntry2.id = attributeValue6;
                                    manifestEntry2.href = Utils.normalizePath(pathFromUrl + UrlUtils.safeDecode(attributeValue7, "UTF-8"));
                                    manifestEntry2.mediaType = attributeValue8;
                                    this.mManifestEntries.put(manifestEntry2.id, manifestEntry2);
                                    this.mManifestEntryByFile.put(manifestEntry2.href, manifestEntry2);
                                    if ("cover-image".equals(attributeValue9)) {
                                        this.mLinkedCoverImage = pathFromUrl + attributeValue7;
                                    } else if ("nav".equals(attributeValue9)) {
                                        str2 = pathFromUrl + attributeValue7;
                                        attributeValue2 = str4;
                                        obj = null;
                                    }
                                    obj = null;
                                }
                                attributeValue2 = str4;
                                break;
                            case 11:
                                String attributeValue10 = xmlPullParserNewPullParser.getAttributeValue(null, "toc");
                                if (attributeValue10 != null) {
                                    str3 = attributeValue10;
                                }
                                if ("rtl".equals(xmlPullParserNewPullParser.getAttributeValue(null, "page-progression-direction"))) {
                                    this.mPageDirection = 1;
                                } else {
                                    this.mPageDirection = 0;
                                }
                                attributeValue2 = str4;
                                obj = null;
                                break;
                            case 12:
                                String attributeValue11 = xmlPullParserNewPullParser.getAttributeValue(null, "idref");
                                String attributeValue12 = xmlPullParserNewPullParser.getAttributeValue(null, "linear");
                                if ((attributeValue12 == null || !"no".equals(attributeValue12)) && !this.mSpineItemRefs.contains(attributeValue11)) {
                                    this.mSpineItemRefs.add(attributeValue11);
                                    String attributeValue13 = xmlPullParserNewPullParser.getAttributeValue(null, "properties");
                                    if (attributeValue13 != null) {
                                        String[] strArrSplit = attributeValue13.split(" ");
                                        Rendition rendition = new Rendition(this.mRendition);
                                        for (String str5 : strArrSplit) {
                                            switch (str5.hashCode()) {
                                                case -2089031216:
                                                    if (str5.equals("rendition:flow-scrolled-doc")) {
                                                        b4 = 4;
                                                    } else {
                                                        b4 = -1;
                                                    }
                                                    break;
                                                case -1558199372:
                                                    if (str5.equals("rendition:flow-paginated")) {
                                                        b4 = 2;
                                                    } else {
                                                        b4 = -1;
                                                    }
                                                    break;
                                                case -1234919240:
                                                    if (str5.equals("rendition:layout-reflowable")) {
                                                        b4 = 1;
                                                    } else {
                                                        b4 = -1;
                                                    }
                                                    break;
                                                case 210818310:
                                                    if (str5.equals("rendition:layout-pre-paginated")) {
                                                        b4 = 0;
                                                    } else {
                                                        b4 = -1;
                                                    }
                                                    break;
                                                case 957911927:
                                                    if (str5.equals("rendition:flow-scrolled-continuous")) {
                                                        b4 = 3;
                                                    } else {
                                                        b4 = -1;
                                                    }
                                                    break;
                                                case 1029707880:
                                                    if (str5.equals("rendition:flow-auto")) {
                                                        b4 = 5;
                                                    } else {
                                                        b4 = -1;
                                                    }
                                                    break;
                                                default:
                                                    b4 = -1;
                                                    break;
                                            }
                                            if (b4 == 0) {
                                                rendition.layoutStyle = 2;
                                            } else if (b4 == 1) {
                                                rendition.layoutStyle = 1;
                                            } else if (b4 == 2) {
                                                rendition.flowStyle = 1;
                                            } else if (b4 == 3 || b4 == 4) {
                                                rendition.flowStyle = 2;
                                            } else if (b4 == 5) {
                                                rendition.flowStyle = 0;
                                            }
                                        }
                                        this.mItemRenditionMap.put(attributeValue11, rendition);
                                    }
                                    obj = null;
                                    attributeValue2 = str4;
                                } else {
                                    attributeValue2 = str4;
                                }
                                break;
                            case 13:
                                String attributeValue14 = xmlPullParserNewPullParser.getAttributeValue(null, AnnotationsTable.COLUMN_TYPE);
                                String attributeValue15 = xmlPullParserNewPullParser.getAttributeValue(null, "href");
                                if (attributeValue15 == null) {
                                    attributeValue2 = str4;
                                } else {
                                    if (BooksTable.COLUMN_COVER.equals(attributeValue14)) {
                                        String strStripHashFromUrl = Utils.stripHashFromUrl(attributeValue15);
                                        String lowerCase = strStripHashFromUrl.toLowerCase();
                                        if (lowerCase.endsWith(".xhtml") || lowerCase.endsWith(".html") || lowerCase.endsWith(".htm")) {
                                            this.mGuideCoverHtml = Utils.normalizePath(pathFromUrl + UrlUtils.safeDecode(strStripHashFromUrl, "UTF-8"));
                                        }
                                    } else if ("other.ms-coverimage-standard".equals(attributeValue14)) {
                                        this.mGuideCoverImage = Utils.normalizePath(pathFromUrl + UrlUtils.safeDecode(attributeValue15, "UTF-8"));
                                    }
                                    obj = null;
                                    attributeValue2 = str4;
                                }
                                break;
                            default:
                                obj = null;
                                attributeValue2 = str4;
                                break;
                        }
                    } else {
                        if (str2 == null || !readNavDocument(str2)) {
                            if (str2 != null) {
                                Log.e(TAG, "Failed to read nav document, falling back to ncx.");
                            }
                            ManifestEntry manifestEntry3 = this.mManifestEntries.get(str3);
                            if (manifestEntry3 != null) {
                                readNcxFile(manifestEntry3.href);
                            }
                        }
                        if (this.mSpineItemRefs.size() == 0) {
                            throw new MalformedBookException("Book has no spine items.");
                        }
                        HashSet hashSet = new HashSet();
                        Iterator<String> it = this.mSpineItemRefs.iterator();
                        while (it.hasNext()) {
                            String next = it.next();
                            ManifestEntry manifestEntry4 = this.mManifestEntries.get(next);
                            if (manifestEntry4 == null) {
                                throw new MalformedBookException("Manifest item '" + next + "' referenced by the spine does not exist.");
                            }
                            if (hashSet.contains(manifestEntry4.href)) {
                                it.remove();
                            } else {
                                hashSet.add(manifestEntry4.href);
                                if (this.mZip.getEntryFromRoot(manifestEntry4.href) == null) {
                                    throw new MalformedBookException("File '" + manifestEntry4.href + "' referenced by the spine (item '" + next + "') does not exist.");
                                }
                            }
                        }
                        if (this.mIdpfFontDecryptor != null) {
                            if (strNextText != null) {
                                this.mIdpfFontDecryptor.setKey(DigestUtils.sha(strNextText.replace(" ", "").replace("\t", "").replace("\r", "").replace("\n", "")));
                                this.mIdpfFontDecryptor.setStop(1040);
                            } else {
                                Log.e(TAG, "Book uses IDPF font mangling, but no id is provided.");
                            }
                        }
                        if (this.mAdobeFontDecryptor != null) {
                            if (strNextText != null) {
                                String strReplace = strNextText.replace("urn:uuid:", "").replace("-", "");
                                if (strReplace.matches("^[a-fA-F0-9]{32}$")) {
                                    byte[] bArr = new byte[16];
                                    int i = 0;
                                    while (i < 32) {
                                        int i2 = i + 2;
                                        bArr[i / 2] = (byte) Integer.parseInt(strReplace.substring(i, i2), 16);
                                        i = i2;
                                    }
                                    this.mAdobeFontDecryptor.setKey(bArr);
                                    this.mAdobeFontDecryptor.setStop(1024);
                                } else {
                                    Log.e(TAG, "Book uses Adobe font mangling, but the id specified is not a valid UUID: " + strNextText);
                                }
                            } else {
                                Log.e(TAG, "Book uses Adobe font mangling, but no id is provided.");
                            }
                        }
                        if (this.mLinkedCoverImage == null && attributeValue2 != null) {
                            ManifestEntry coverEntry = this.mManifestEntries.get(attributeValue2);
                            if (coverEntry != null) {
                                this.mLinkedCoverImage = coverEntry.href;
                            }
                        }
                        String str7 = this.mTitle;
                        if (str7 == null || str7.trim().isEmpty()) {
                            String name = this.mZip.getName();
                            String strSubstring = name.substring(name.lastIndexOf("/") + 1);
                            int iLastIndexOf = strSubstring.toLowerCase().lastIndexOf(".epub");
                            if (iLastIndexOf > -1) {
                                strSubstring = strSubstring.substring(0, iLastIndexOf);
                            }
                            this.mTitle = strSubstring;
                            return;
                        }
                        return;
                    }
                }
            }
        } catch (IOException | XmlPullParserException e) {
            throw new MalformedBookException("Exception while reading OPF file", e);
        }
    }

    private boolean readNavDocument(String str) {
        ZipEntry entryFromRoot = this.mZip.getEntryFromRoot(str);
        if (entryFromRoot == null) {
            Log.e(TAG, "Missing referenced nav file '" + str + "'");
            return false;
        }
        String pathFromUrl = Utils.getPathFromUrl(str);
        try {
            InputStream inputStream = this.mZip.getInputStream(entryFromRoot);
            EPubNavigationDocument ePubNavigationDocument = new EPubNavigationDocument(inputStream);
            ePubNavigationDocument.setBaseUrl(pathFromUrl);
            ePubNavigationDocument.parse();
            try {
                inputStream.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
            this.mTocEntries = ePubNavigationDocument.getTable("toc");
            this.mPaperPageMap = ePubNavigationDocument.getPageMap();
            return true;
        } catch (IOException e2) {
            e2.printStackTrace();
            return false;
        }
    }

    private boolean readNcxFile(String str) {
        ZipEntry entryFromRoot = this.mZip.getEntryFromRoot(str);
        if (entryFromRoot == null) {
            Log.e(TAG, "Missing referenced ncx file '" + str + "'");
            return false;
        }
        String pathFromUrl = Utils.getPathFromUrl(str);
        try {
            InputStream inputStream = this.mZip.getInputStream(entryFromRoot);
            EPubNcxDocument ePubNcxDocument = new EPubNcxDocument(inputStream);
            ePubNcxDocument.setBaseUrl(pathFromUrl);
            ePubNcxDocument.parse();
            try {
                inputStream.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
            this.mTocEntries = ePubNcxDocument.getTable("toc");
            return true;
        } catch (IOException e2) {
            e2.printStackTrace();
            return false;
        }
    }

    public InputStream getInputStreamForFile(String str) {
        ZipEntry entryFromRoot = this.mZip.getEntryFromRoot(str);
        if (entryFromRoot == null) {
            Log.e(TAG, "Zip entry '" + str + "' doesn't exist!");
            return null;
        }
        try {
            InputStream inputStream = this.mZip.getInputStream(entryFromRoot);
            EPubFontDecryptor ePubFontDecryptor = this.mFontDecryptorMap.get(str);
            return (ePubFontDecryptor == null || !ePubFontDecryptor.isValid()) ? inputStream : ePubFontDecryptor.decrypt(inputStream);
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    public boolean containsFile(String str) {
        return this.mZip.getEntryFromRoot(str) != null;
    }

    @Override // id.my.rgmtrv.lithium_alt.book.Book
    public String getTitle() {
        return this.mTitle;
    }

    @Override // id.my.rgmtrv.lithium_alt.book.Book
    public String getCreator() {
        return this.mCreator;
    }

    @Override // id.my.rgmtrv.lithium_alt.book.Book
    public int getPageDirection() {
        return this.mPageDirection;
    }

    @Override // id.my.rgmtrv.lithium_alt.book.Book
    public String getLanguage() {
        return this.mLanguage;
    }

    @Override // id.my.rgmtrv.lithium_alt.book.Book
    public List<TocEntry> getTocEntries() {
        return this.mTocEntries;
    }

    @Override // id.my.rgmtrv.lithium_alt.book.Book
    public TocEntry findTocEntry(String str) {
        for (TocEntry tocEntry : this.mTocEntries) {
            if (str.equalsIgnoreCase(tocEntry.url)) {
                return tocEntry;
            }
        }
        return null;
    }

    @Override // id.my.rgmtrv.lithium_alt.book.Book
    public Set<Integer> getPaperPages() {
        Map<Integer, String> map = this.mPaperPageMap;
        return map != null ? map.keySet() : new HashSet();
    }

    @Override // id.my.rgmtrv.lithium_alt.book.Book
    public SearchProvider getSearchProvider() {
        return new EPubSearchProvider(this);
    }

    public String nextSpineItem(String str) {
        String str2;
        int iIndexOf;
        if (str != null) {
            ManifestEntry manifestEntry = this.mManifestEntryByFile.get(str);
            if (manifestEntry == null || (iIndexOf = this.mSpineItemRefs.indexOf(manifestEntry.id)) == -1 || iIndexOf == this.mSpineItemRefs.size() - 1) {
                return null;
            }
            str2 = this.mSpineItemRefs.get(iIndexOf + 1);
        } else {
            str2 = this.mSpineItemRefs.get(0);
        }
        ManifestEntry manifestEntry2 = this.mManifestEntries.get(str2);
        if (manifestEntry2 == null) {
            return null;
        }
        return manifestEntry2.href;
    }

    public String previousSpineItem(String str) {
        String str2;
        int iIndexOf;
        if (str != null) {
            ManifestEntry manifestEntry = this.mManifestEntryByFile.get(str);
            if (manifestEntry == null || (iIndexOf = this.mSpineItemRefs.indexOf(manifestEntry.id)) == -1 || iIndexOf == 0) {
                return null;
            }
            str2 = this.mSpineItemRefs.get(iIndexOf - 1);
        } else {
            List<String> list = this.mSpineItemRefs;
            str2 = list.get(list.size() - 1);
        }
        ManifestEntry manifestEntry2 = this.mManifestEntries.get(str2);
        if (manifestEntry2 == null) {
            return null;
        }
        return manifestEntry2.href;
    }

    private Bitmap decodeBitmapForSize(String str, int i, int i2) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        InputStream inputStreamForFile = getInputStreamForFile(str);
        if (inputStreamForFile == null) {
            return null;
        }
        BitmapFactory.decodeStream(inputStreamForFile, null, options);
        try {
            inputStreamForFile.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
        options.inJustDecodeBounds = false;
        options.inSampleSize = Utils.calculateInSampleSize(options, i, i2);
        InputStream inputStreamForFile2 = getInputStreamForFile(str);
        if (inputStreamForFile2 == null) {
            return null;
        }
        Bitmap bitmapDecodeStream = BitmapFactory.decodeStream(inputStreamForFile2, null, options);
        try {
            inputStreamForFile2.close();
        } catch (IOException e2) {
            e2.printStackTrace();
        }
        return bitmapDecodeStream;
    }

    private Bitmap renderCoverBitmap(Context context) {
        Bitmap bitmapDecodeBitmapForSize;
        Bitmap bitmapDecodeBitmapForSize2;
        Bitmap bitmapDecodeBitmapForSize3;
        String strInferImageFromHtmlCover;
        Bitmap bitmapDecodeBitmapForSize4;
        Bitmap bitmapDecodeBitmapForSize5;
        int iDpToPx = Utils.dpToPx(context, Book.THUMBNAIL_SIZE);
        String str = this.mLinkedCoverImage;
        if (str != null && (bitmapDecodeBitmapForSize5 = decodeBitmapForSize(str, iDpToPx, iDpToPx)) != null) {
            return scaleToThumbnail(context, bitmapDecodeBitmapForSize5);
        }
        String str2 = this.mGuideCoverHtml;
        if (str2 != null && (strInferImageFromHtmlCover = inferImageFromHtmlCover(str2)) != null && (bitmapDecodeBitmapForSize4 = decodeBitmapForSize(strInferImageFromHtmlCover, iDpToPx, iDpToPx)) != null) {
            return scaleToThumbnail(context, bitmapDecodeBitmapForSize4);
        }
        String str3 = this.mGuideCoverImage;
        if (str3 != null && (bitmapDecodeBitmapForSize3 = decodeBitmapForSize(str3, iDpToPx, iDpToPx)) != null) {
            return scaleToThumbnail(context, bitmapDecodeBitmapForSize3);
        }
        if (this.mZip.getEntryFromRoot("iTunesArtwork") != null && (bitmapDecodeBitmapForSize2 = decodeBitmapForSize("iTunesArtwork", iDpToPx, iDpToPx)) != null) {
            return scaleToThumbnail(context, bitmapDecodeBitmapForSize2);
        }
        ManifestEntry manifestEntry = this.mManifestEntries.get(this.mSpineItemRefs.get(0));
        if (manifestEntry == null) {
            return null;
        }
        String str4 = manifestEntry.href;
        if ((str4.endsWith(".png") || str4.endsWith(".jpeg") || str4.endsWith(".jpg")) && (bitmapDecodeBitmapForSize = decodeBitmapForSize(str4, iDpToPx, iDpToPx)) != null) {
            return scaleToThumbnail(context, bitmapDecodeBitmapForSize);
        }
        return null;
    }

    private String inferImageFromHtmlCover(String str) {
        try (InputStream inputStreamForFile = getInputStreamForFile(str)) {
            if (inputStreamForFile == null) {
                return null;
            }
            String pathFromUrl = Utils.getPathFromUrl(str);
            Document document = Jsoup.parse(inputStreamForFile, "UTF-8", "/");
            if (!document.body().text().trim().isEmpty()) {
                return null;
            }
            Elements elementsByTag = document.getElementsByTag("img");
            if (elementsByTag.size() == 1) {
                return Utils.normalizePath(pathFromUrl + UrlUtils.safeDecode(elementsByTag.get(0).attr("src"), "UTF-8"));
            }
            Elements elementsByTag2 = document.getElementsByTag("svg");
            if (elementsByTag2.size() == 1) {
                Elements elementsByTag3 = elementsByTag2.get(0).getElementsByTag("image");
                if (elementsByTag3.size() == 1) {
                    Element element = elementsByTag3.get(0);
                    String strAttr = element.attr("href");
                    String strAttr2 = element.attr("xlink:href");
                    if (TextUtils.isEmpty(strAttr)) {
                        strAttr = strAttr2;
                    }
                    return Utils.normalizePath(pathFromUrl + UrlUtils.safeDecode(strAttr, "UTF-8"));
                }
            }
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    @Override // id.my.rgmtrv.lithium_alt.book.Book
    public Bitmap getCoverBitmap(Context context) {
        return renderCoverBitmap(context);
    }

    public Rendition getItemRendition(String str) {
        ManifestEntry manifestEntry = this.mManifestEntryByFile.get(str);
        if (manifestEntry == null) {
            return this.mRendition;
        }
        if (!this.mItemRenditionMap.containsKey(manifestEntry.id)) {
            return this.mRendition;
        }
        return this.mItemRenditionMap.get(manifestEntry.id);
    }

    public Map<Integer, String> getPaperPageMap() {
        return this.mPaperPageMap;
    }

    public class ManifestEntry {
        public String href;
        public String id;
        public String mediaType;

        public ManifestEntry() {
        }
    }
}
