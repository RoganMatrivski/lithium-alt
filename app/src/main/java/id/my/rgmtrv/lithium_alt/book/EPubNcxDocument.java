package id.my.rgmtrv.lithium_alt.book;

import android.util.Xml;
import id.my.rgmtrv.lithium_alt.util.UrlUtils;
import id.my.rgmtrv.lithium_alt.util.Utils;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

public class EPubNcxDocument {
    private String mBaseUrl;
    private InputStream mInputStream;
    private Map<String, List<TocEntry>> mTableMap = new HashMap();

    public EPubNcxDocument(InputStream inputStream) {
        this.mInputStream = inputStream;
    }

    public void setBaseUrl(String str) {
        this.mBaseUrl = str;
    }

    public boolean parse() {
        try {
            XmlPullParser xmlPullParserNewPullParser = Xml.newPullParser();
            SimplifiedXmlParser simplifiedXmlParser = new SimplifiedXmlParser(xmlPullParserNewPullParser);
            xmlPullParserNewPullParser.setInput(this.mInputStream, null);
            xmlPullParserNewPullParser.setFeature("http://xmlpull.org/v1/doc/features.html#process-namespaces", false);
            while (true) {
                String strNextPath = simplifiedXmlParser.nextPath();
                if (strNextPath == null) {
                    return true;
                }
                if ("ncx/navMap".equals(strNextPath)) {
                    parseTocTable(xmlPullParserNewPullParser, simplifiedXmlParser, "toc");
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        } catch (XmlPullParserException e2) {
            e2.printStackTrace();
            return false;
        }
    }

    private void parseTocTable(XmlPullParser xmlPullParser, SimplifiedXmlParser simplifiedXmlParser, String str) throws XmlPullParserException, IOException {
        ArrayList arrayList = new ArrayList();
        int depth = simplifiedXmlParser.getDepth();
        while (true) {
            String strNextPath = simplifiedXmlParser.nextPath(depth);
            if (strNextPath != null) {
                if ("navPoint".equals(strNextPath)) {
                    parseNavPoint(xmlPullParser, simplifiedXmlParser, arrayList, 0, null);
                }
            } else {
                this.mTableMap.put(str, arrayList);
                return;
            }
        }
    }

    private void parseNavPoint(XmlPullParser xmlPullParser, SimplifiedXmlParser simplifiedXmlParser, List<TocEntry> list, int i, TocEntry tocEntry) throws XmlPullParserException, IOException {
        int depth = simplifiedXmlParser.getDepth();
        TocEntry tocEntry2 = new TocEntry();
        tocEntry2.depth = i;
        tocEntry2.parent = tocEntry;
        tocEntry2.children = new ArrayList();
        ArrayList arrayList = new ArrayList();
        while (true) {
            String strNextPath = simplifiedXmlParser.nextPath(depth);
            if (strNextPath != null) {
                strNextPath.hashCode();
                switch (strNextPath) {
                    case "navLabel/text":
                        tocEntry2.title = xmlPullParser.nextText();
                        break;
                    case "content":
                        String attributeValue = xmlPullParser.getAttributeValue(null, "src");
                        if (attributeValue != null) {
                            String strSafeDecode = UrlUtils.safeDecode(attributeValue, "UTF-8");
                            tocEntry2.path = this.mBaseUrl;
                            if (this.mBaseUrl != null) {
                                strSafeDecode = this.mBaseUrl + strSafeDecode;
                            }
                            tocEntry2.url = Utils.normalizePath(strSafeDecode);
                        }
                        break;
                    case "navPoint":
                        ArrayList arrayList2 = new ArrayList();
                        parseNavPoint(xmlPullParser, simplifiedXmlParser, arrayList2, i + 1, tocEntry2);
                        tocEntry2.children.addAll(arrayList2);
                        arrayList.addAll(arrayList2);
                        break;
                }
            } else {
                if (tocEntry2.title == null || tocEntry2.url == null) {
                    return;
                }
                list.add(tocEntry2);
                list.addAll(arrayList);
                return;
            }
        }
    }

    public List<TocEntry> getTable(String str) {
        if (!this.mTableMap.containsKey(str)) {
            return new ArrayList();
        }
        return this.mTableMap.get(str);
    }
}
