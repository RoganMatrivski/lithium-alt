package id.my.rgmtrv.lithium_alt.book;

import android.util.Xml;
import id.my.rgmtrv.lithium_alt.util.UrlUtils;
import id.my.rgmtrv.lithium_alt.util.Utils;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

public class EPubNavigationDocument {
    private String mBaseUrl;
    private InputStream mInputStream;
    private Map<Integer, String> mPageMap;
    private Map<String, List<TocEntry>> mTableMap = new HashMap();

    public EPubNavigationDocument(InputStream inputStream) {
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
                if (strNextPath.endsWith("/nav")) {
                    String attributeValue = xmlPullParserNewPullParser.getAttributeValue(null, "epub:type");
                    if (attributeValue == null) {
                        attributeValue = "toc";
                    }
                    byte b = -1;
                    int iHashCode = attributeValue.hashCode();
                    if (iHashCode != 115016) {
                        if (iHashCode == 837464348 && attributeValue.equals("page-list")) {
                            b = 1;
                        }
                    } else if (attributeValue.equals("toc")) {
                        b = 0;
                    }
                    if (b == 0) {
                        this.mTableMap.put(attributeValue, parseTocTable(xmlPullParserNewPullParser, simplifiedXmlParser, 0, null));
                    } else if (b == 1) {
                        parsePageList(xmlPullParserNewPullParser, simplifiedXmlParser);
                    }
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

    private List<TocEntry> parseTocTable(XmlPullParser xmlPullParser, SimplifiedXmlParser simplifiedXmlParser, int i, TocEntry tocEntry) throws XmlPullParserException, IOException {
        ArrayList arrayList = new ArrayList();
        int depth = simplifiedXmlParser.getDepth();
        while (true) {
            String strNextPath = simplifiedXmlParser.nextPath(depth);
            if (strNextPath == null) {
                break;
            }
            if (strNextPath.endsWith("/li/a") || "li/a".equals(strNextPath)) {
                String attributeValue = xmlPullParser.getAttributeValue(null, "href");
                String title = parseTitle(xmlPullParser);
                if (attributeValue != null && title != null) {
                    String strSafeDecode = UrlUtils.safeDecode(attributeValue, "UTF-8");
                    TocEntry tocEntry2 = new TocEntry();
                    tocEntry2.title = title;
                    tocEntry2.path = this.mBaseUrl;
                    if (this.mBaseUrl != null) {
                        strSafeDecode = this.mBaseUrl + strSafeDecode;
                    }
                    tocEntry2.url = Utils.normalizePath(strSafeDecode);
                    tocEntry2.depth = i;
                    tocEntry2.parent = tocEntry;
                    tocEntry2.children = new ArrayList();
                    arrayList.add(tocEntry2);
                }
            } else if (strNextPath.endsWith("/li/span") || "li/span".equals(strNextPath)) {
                String title2 = parseTitle(xmlPullParser);
                if (title2 != null) {
                    TocEntry tocEntry3 = new TocEntry();
                    tocEntry3.title = title2;
                    tocEntry3.path = this.mBaseUrl;
                    tocEntry3.depth = i;
                    tocEntry3.parent = tocEntry;
                    tocEntry3.children = new ArrayList();
                    arrayList.add(tocEntry3);
                }
            } else if (strNextPath.endsWith("/li/ol") || "li/ol".equals(strNextPath)) {
                TocEntry tocEntry4 = arrayList.size() > 0 ? (TocEntry) arrayList.get(arrayList.size() - 1) : null;
                boolean z = tocEntry4 != null && tocEntry4.url == null;
                List<TocEntry> tocTable = parseTocTable(xmlPullParser, simplifiedXmlParser, i + 1, tocEntry4);
                arrayList.addAll(tocTable);
                if (z && tocTable.size() > 0) {
                    tocEntry4.url = tocTable.get(0).url;
                }
            }
        }
        Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            if (((TocEntry) it.next()).url == null) {
                it.remove();
            }
        }
        if (tocEntry != null) {
            tocEntry.children.addAll(arrayList);
        }
        return arrayList;
    }

    private void parsePageList(XmlPullParser xmlPullParser, SimplifiedXmlParser simplifiedXmlParser) throws XmlPullParserException, IOException {
        int depth = simplifiedXmlParser.getDepth();
        this.mPageMap = new HashMap();
        while (true) {
            String strNextPath = simplifiedXmlParser.nextPath(depth);
            if (strNextPath == null) {
                return;
            }
            if (strNextPath.endsWith("/li/a")) {
                String attributeValue = xmlPullParser.getAttributeValue(null, "href");
                try {
                    Integer numValueOf = Integer.valueOf(Integer.parseInt(xmlPullParser.nextText()));
                    if (this.mBaseUrl != null) {
                        attributeValue = this.mBaseUrl + attributeValue;
                    }
                    this.mPageMap.put(numValueOf, Utils.normalizePath(attributeValue));
                } catch (NumberFormatException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public String parseTitle(XmlPullParser xmlPullParser) throws XmlPullParserException, IOException {
        StringBuilder sb = new StringBuilder();
        while (xmlPullParser.next() != 3) {
            int eventType = xmlPullParser.getEventType();
            if (eventType == 2) {
                sb.append(parseTitle(xmlPullParser));
            } else if (eventType == 4) {
                sb.append(xmlPullParser.getText());
            }
        }
        return sb.toString();
    }

    public List<TocEntry> getTable(String str) {
        if (!this.mTableMap.containsKey(str)) {
            return new ArrayList();
        }
        return this.mTableMap.get(str);
    }

    public Map<Integer, String> getPageMap() {
        return this.mPageMap;
    }
}
