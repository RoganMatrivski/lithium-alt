package id.my.rgmtrv.lithium_alt.book;

import android.os.Handler;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.select.NodeFilter;
import org.jsoup.select.NodeTraversor;

public class EPubSearchProvider implements SearchProvider {
    private static final int SNIPPET_SIZE = 100;
    private static final String TAG = "EPubSearchProvider";
    private EPubBook mBook;
    private Handler mHandler = new Handler();
    private SearchThread mThread;

    public EPubSearchProvider(EPubBook ePubBook) {
        this.mBook = ePubBook;
    }

    @Override // id.my.rgmtrv.lithium_alt.book.SearchProvider
    public void startSearch(String str, SearchProvider.Callbacks callbacks) {
        if (this.mThread != null) {
            cancelSearch();
        }
        SearchThread searchThread = new SearchThread(str, callbacks);
        this.mThread = searchThread;
        searchThread.start();
    }

    @Override // id.my.rgmtrv.lithium_alt.book.SearchProvider
    public void cancelSearch() {
        SearchThread searchThread = this.mThread;
        if (searchThread != null) {
            searchThread.cancel();
        }
    }

    
    class SearchThread extends Thread {
        private WeakReference<SearchProvider.Callbacks> mCallbacksRef;
        private boolean mCancelled;
        private String mKeyword;
        private Pattern mPattern;
        private List<SearchResult> mResults = new ArrayList();

        SearchThread(String str, SearchProvider.Callbacks callbacks) {
            this.mKeyword = str;
            this.mPattern = Pattern.compile(Pattern.quote(str), 66);
            this.mCallbacksRef = new WeakReference<>(callbacks);
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            if (searchToc()) {
                String strNextSpineItem = null;
                do {
                    strNextSpineItem = EPubSearchProvider.this.mBook.nextSpineItem(strNextSpineItem);
                    if (strNextSpineItem == null) {
                        break;
                    }
                } while (searchFile(strNextSpineItem));
            }
            if (this.mCancelled) {
                return;
            }
            EPubSearchProvider.this.mHandler.post(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$run$0$EPubSearchProvider$SearchThread();
                }
            });
        }

        public  void lambda$run$0$EPubSearchProvider$SearchThread() {
            SearchProvider.Callbacks callbacks;
            if (this.mCancelled || (callbacks = this.mCallbacksRef.get()) == null) {
                return;
            }
            callbacks.onSearchFinished(this.mResults);
        }

        private boolean searchToc() {
            for (TocEntry tocEntry : EPubSearchProvider.this.mBook.getTocEntries()) {
                Matcher matcher = this.mPattern.matcher(tocEntry.title);
                if (matcher.find()) {
                    SearchResult searchResult = new SearchResult();
                    searchResult.type = 1;
                    searchResult.snippet = tocEntry.title;
                    searchResult.snippetIndexStart = matcher.start();
                    searchResult.snippetIndexEnd = matcher.end();
                    searchResult.position = tocEntry.url;
                    this.mResults.add(searchResult);
                }
                if (this.mResults.size() == 5000 || this.mCancelled) {
                    return false;
                }
            }
            return true;
        }

        private boolean searchFile(String str) {
            String mimeType = EPubSearchProvider.this.mBook.getMimeType(str);
            mimeType.hashCode();
            if (mimeType.equals("text/html") || mimeType.equals("application/xhtml+xml")) {
                return searchHtml(str);
            }
            return true;
        }

        private String buildStringFromInputStream(InputStream inputStream) {
            try {
                try {
                    Document document = Jsoup.parse(inputStream, "UTF-8", "/");
                    try {
                        inputStream.close();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                    final StringBuilder sb = new StringBuilder();
                    NodeTraversor.filter(new NodeFilter() { 
                        @Override // org.jsoup.select.NodeFilter
                        public NodeFilter.FilterResult tail(Node node, int i) {
                            return null;
                        }

                        @Override // org.jsoup.select.NodeFilter
                        public NodeFilter.FilterResult head(Node node, int i) {
                            if (node instanceof TextNode) {
                                sb.append(((TextNode) node).getWholeText());
                            }
                            return NodeFilter.FilterResult.CONTINUE;
                        }
                    }, document.body());
                    return sb.toString();
                } catch (IOException e2) {
                    e2.printStackTrace();
                    try {
                        inputStream.close();
                    } catch (IOException e3) {
                        e3.printStackTrace();
                    }
                    return null;
                }
            } catch (Throwable th) {
                try {
                    inputStream.close();
                } catch (IOException e4) {
                    e4.printStackTrace();
                }
                throw th;
            }
        }

        private boolean searchHtml(String str) {
            String strBuildStringFromInputStream;
            InputStream inputStreamForFile = EPubSearchProvider.this.mBook.getInputStreamForFile(str);
            if (inputStreamForFile == null || (strBuildStringFromInputStream = buildStringFromInputStream(inputStreamForFile)) == null) {
                return true;
            }
            String strReplaceAll = strBuildStringFromInputStream.replaceAll("(\r\n)|[\r\n]", " ");
            Matcher matcher = this.mPattern.matcher(strReplaceAll);
            int length = this.mKeyword.length();
            int length2 = strReplaceAll.length();
            while (matcher.find()) {
                int iStart = matcher.start();
                int iEnd = matcher.end();
                SearchResult searchResult = new SearchResult();
                JsonObject jsonObject = new JsonObject();
                jsonObject.add("filename", new JsonPrimitive(str));
                jsonObject.add("start", new JsonPrimitive((Number) Integer.valueOf(iStart)));
                jsonObject.add("end", new JsonPrimitive((Number) Integer.valueOf(iEnd)));
                searchResult.position = jsonObject.toString();
                int iMax = Math.max(0, iStart - 100);
                int i = length2 - 1;
                int iMin = Math.min(i, iEnd + 100);
                int i2 = ((length + 100) + 100) - (iMin - iMax);
                if (i2 > 0) {
                    if (iMax == 0 && iMin < length2) {
                        iMin += Math.min(i2, length2 - iMin);
                    } else if (iMin == i && iMax > 0) {
                        iMax -= Math.min(i2, iMax);
                    }
                }
                searchResult.snippet = strReplaceAll.substring(iMax, iMin);
                searchResult.snippetIndexStart = iStart - iMax;
                searchResult.snippetIndexEnd = searchResult.snippetIndexStart + length;
                this.mResults.add(searchResult);
                if (this.mResults.size() == 5000 || this.mCancelled) {
                    return false;
                }
            }
            return true;
        }

        public void cancel() {
            this.mCancelled = true;
        }
    }
}
