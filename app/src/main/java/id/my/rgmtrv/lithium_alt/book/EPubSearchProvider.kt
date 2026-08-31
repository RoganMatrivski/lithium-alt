package id.my.rgmtrv.lithium_alt.book

import android.os.Handler
import android.os.Looper
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import org.jsoup.Jsoup
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.jsoup.select.NodeFilter
import org.jsoup.select.NodeTraversor
import java.io.IOException
import java.io.InputStream
import java.lang.ref.WeakReference
import java.util.regex.Pattern
import kotlin.math.max
import kotlin.math.min

class EPubSearchProvider(private val mBook: EPubBook) : SearchProvider {
    private val mHandler = Handler(Looper.getMainLooper())
    private var mThread: SearchThread? = null

    override fun startSearch(query: String, callbacks: SearchProvider.Callbacks) {
        if (mThread != null) {
            cancelSearch()
        }
        val thread = SearchThread(query, callbacks)
        mThread = thread
        thread.start()
    }

    override fun cancelSearch() {
        mThread?.cancel()
    }

    inner class SearchThread(
        private val mKeyword: String,
        callbacks: SearchProvider.Callbacks
    ) : Thread() {
        private val mCallbacksRef = WeakReference(callbacks)
        private var mCancelled = false
        private val mPattern: Pattern = Pattern.compile(Pattern.quote(mKeyword), Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE)
        private val mResults: MutableList<SearchResult> = ArrayList()

        override fun run() {
            if (searchToc()) {
                var nextSpineItem: String? = null
                do {
                    nextSpineItem = mBook.nextSpineItem(nextSpineItem)
                    if (nextSpineItem == null) {
                        break
                    }
                } while (searchFile(nextSpineItem))
            }
            if (mCancelled) {
                return
            }
            mHandler.post {
                if (!mCancelled) {
                    val cb = mCallbacksRef.get()
                    cb?.onSearchFinished(mResults)
                }
            }
        }

        private fun searchToc(): Boolean {
            val tocEntries = mBook.tocEntries ?: return true
            for (tocEntry in tocEntries) {
                val title = tocEntry.title ?: continue
                val matcher = mPattern.matcher(title)
                if (matcher.find()) {
                    val searchResult = SearchResult().apply {
                        type = SearchResult.TYPE_TOC_ENTRY
                        snippet = title
                        snippetIndexStart = matcher.start()
                        snippetIndexEnd = matcher.end()
                        position = tocEntry.url
                    }
                    mResults.add(searchResult)
                }
                if (mResults.size == SearchProvider.MAXIMUM_RESULTS || mCancelled) {
                    return false
                }
            }
            return true
        }

        private fun searchFile(file: String): Boolean {
            val mimeType = mBook.getMimeType(file)
            if (mimeType != null && (mimeType == "text/html" || mimeType == "application/xhtml+xml")) {
                return searchHtml(file)
            }
            return true
        }

        private fun buildStringFromInputStream(inputStream: InputStream): String? {
            return try {
                val document = Jsoup.parse(inputStream, "UTF-8", "/")
                try {
                    inputStream.close()
                } catch (e: IOException) {
                    e.printStackTrace()
                }
                val sb = java.lang.StringBuilder()
                NodeTraversor.filter(object : NodeFilter {
                    override fun tail(node: Node, depth: Int): NodeFilter.FilterResult {
                        return NodeFilter.FilterResult.CONTINUE
                    }

                    override fun head(node: Node, depth: Int): NodeFilter.FilterResult {
                        if (node is TextNode) {
                            sb.append(node.wholeText)
                        }
                        return NodeFilter.FilterResult.CONTINUE
                    }
                }, document.body())
                sb.toString()
            } catch (e2: IOException) {
                e2.printStackTrace()
                try {
                    inputStream.close()
                } catch (e3: IOException) {
                    e3.printStackTrace()
                }
                null
            } catch (th: Throwable) {
                try {
                    inputStream.close()
                } catch (e4: IOException) {
                    e4.printStackTrace()
                }
                throw th
            }
        }

        private fun searchHtml(file: String): Boolean {
            val stream = mBook.getInputStreamForFile(file) ?: return true
            val text = buildStringFromInputStream(stream) ?: return true
            val cleanText = text.replace("(\r\n)|[\r\n]".toRegex(), " ")
            val matcher = mPattern.matcher(cleanText)
            val keywordLength = mKeyword.length
            val textLength = cleanText.length
            while (matcher.find()) {
                val start = matcher.start()
                val end = matcher.end()
                val result = SearchResult().apply {
                    val jsonObject = JsonObject().apply {
                        add("filename", JsonPrimitive(file))
                        add("start", JsonPrimitive(start as Number))
                        add("end", JsonPrimitive(end as Number))
                    }
                    position = jsonObject.toString()
                }
                var minPos = max(0, start - SNIPPET_SIZE)
                var maxPos = min(textLength, end + SNIPPET_SIZE)
                val diff = ((keywordLength + SNIPPET_SIZE) + SNIPPET_SIZE) - (maxPos - minPos)
                if (diff > 0) {
                    if (minPos == 0 && maxPos < textLength) {
                        maxPos += min(diff, textLength - maxPos)
                    } else if (maxPos == textLength && minPos > 0) {
                        minPos -= min(diff, minPos)
                    }
                }
                result.snippet = cleanText.substring(minPos, maxPos)
                result.snippetIndexStart = start - minPos
                result.snippetIndexEnd = result.snippetIndexStart + keywordLength
                mResults.add(result)
                if (mResults.size == SearchProvider.MAXIMUM_RESULTS || mCancelled) {
                    return false
                }
            }
            return true
        }

        fun cancel() {
            mCancelled = true
        }
    }

    companion object {
        private const val SNIPPET_SIZE = 100
        private const val TAG = "EPubSearchProvider"
    }
}
