package id.my.rgmtrv.lithium_alt.export

import android.content.Context
import android.database.Cursor
import android.text.Html
import android.text.TextUtils
import id.my.rgmtrv.lithium_alt.R
import id.my.rgmtrv.lithium_alt.db.AnnotationsTable
import id.my.rgmtrv.lithium_alt.db.BookmarksTable
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter

class HtmlExportDataFormatter : ExportDataFormatter {
    override val fileExtension: String
        get() = "html"

    override val mimeType: String
        get() = "text/html"

    @Throws(IOException::class)
    override fun format(
        context: Context,
        bookTitle: String,
        annotationsCursor: Cursor?,
        bookmarksCursor: Cursor?,
        writer: OutputStreamWriter
    ) {
        val sb = StringBuilder()
        context.assets.open("export_html_style.css").use { inputStream ->
            BufferedReader(InputStreamReader(inputStream)).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    sb.append(line)
                }
            }
        }

        writer.write("<html><head>\n")
        writer.write("<style type='text/css'>\n")
        writer.write(sb.toString())
        writer.write("</style>\n")
        writer.write("</head>\n")
        writer.write("<body>\n")
        writer.write("<h1>" + Html.escapeHtml(bookTitle) + "</h1>\n")
        if (annotationsCursor != null) {
            writer.write(String.format("<h2>%s</h1>", Html.escapeHtml(context.getString(R.string.export_doc_highlights_header))))
            writeAnnotations(context, annotationsCursor, writer)
        }
        if (bookmarksCursor != null) {
            writer.write(String.format("<h2>%s</h1>", Html.escapeHtml(context.getString(R.string.export_doc_bookmarks_header))))
            writeBookmarks(bookmarksCursor, writer)
        }
        writer.write("</body></html>")
    }

    @Throws(IOException::class)
    private fun writeAnnotations(context: Context, cursor: Cursor, writer: OutputStreamWriter) {
        val noteLabel = Html.escapeHtml(context.getString(R.string.export_doc_note))
        val textIdx = cursor.getColumnIndexOrThrow(AnnotationsTable.COLUMN_TEXT)
        val noteIdx = cursor.getColumnIndexOrThrow(AnnotationsTable.COLUMN_NOTE)
        val colorIdx = cursor.getColumnIndexOrThrow(AnnotationsTable.COLUMN_COLOR)
        val sectionTitleIdx = cursor.getColumnIndexOrThrow("section_title")

        while (cursor.moveToNext()) {
            val sectionTitle = escapeHtmlIfNotNull(cursor.getString(sectionTitleIdx))
            val text = escapeHtmlIfNotNull(cursor.getString(textIdx))
            val note = escapeHtmlIfNotNull(cursor.getString(noteIdx))
            val colorHex = "#" + Integer.toHexString(cursor.getInt(colorIdx))

            writer.write("<div class='annotation'>\n")
            writer.write(String.format("<div class='color' style='background-color: %s'></div>\n", colorHex))
            writer.write(String.format("<div class='title'>%s</div>\n", sectionTitle))
            writer.write(String.format("<div class='highlight'>%s</div>\n", text))
            writer.write("</div>\n")
            if (!TextUtils.isEmpty(note)) {
                writer.write(String.format("<div class='notelabel'>%s</div>\n", noteLabel))
                writer.write(String.format("<div class='note'>%s</div>\n", note))
            }
        }
    }

    @Throws(IOException::class)
    private fun writeBookmarks(cursor: Cursor, writer: OutputStreamWriter) {
        val sectionTitleIdx = cursor.getColumnIndexOrThrow("section_title")
        val pageIdx = cursor.getColumnIndexOrThrow(BookmarksTable.COLUMN_PAGE)
        writer.write("<ul>")
        while (cursor.moveToNext()) {
            writer.write("<li>")
            writer.write("<div class='bookmark-title'>" + escapeHtmlIfNotNull(cursor.getString(sectionTitleIdx)) + "</div>\n")
            writer.write("<div class='bookmark-content'>Page " + cursor.getInt(pageIdx) + "</div>\n\n")
            writer.write("</li>")
        }
        writer.write("</ul>")
    }

    private fun escapeHtmlIfNotNull(str: String?): String? {
        return if (str != null) Html.escapeHtml(str) else null
    }
}
