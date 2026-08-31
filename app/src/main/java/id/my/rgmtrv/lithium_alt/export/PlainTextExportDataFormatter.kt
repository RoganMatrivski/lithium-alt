package id.my.rgmtrv.lithium_alt.export

import android.content.Context
import android.database.Cursor
import android.text.TextUtils
import id.my.rgmtrv.lithium_alt.R
import id.my.rgmtrv.lithium_alt.db.AnnotationsTable
import id.my.rgmtrv.lithium_alt.db.BookmarksTable
import java.io.IOException
import java.io.OutputStreamWriter

class PlainTextExportDataFormatter : ExportDataFormatter {
    override val fileExtension: String
        get() = "txt"

    override val mimeType: String
        get() = "plain/text"

    @Throws(IOException::class)
    override fun format(
        context: Context,
        bookTitle: String,
        annotationsCursor: Cursor?,
        bookmarksCursor: Cursor?,
        writer: OutputStreamWriter
    ) {
        writer.write("$bookTitle\n")
        writer.write("----------------------------------------------\n\n")
        if (annotationsCursor != null) {
            writer.write(context.getString(R.string.export_doc_highlights_header) + ":\n")
            writeAnnotations(context, annotationsCursor, writer)
        }
        if (bookmarksCursor != null) {
            writer.write(context.getString(R.string.export_doc_bookmarks_header) + ":\n")
            writeBookmarks(bookmarksCursor, writer)
        }
    }

    @Throws(IOException::class)
    private fun writeAnnotations(context: Context, cursor: Cursor, writer: OutputStreamWriter) {
        val noteLabel = context.getString(R.string.export_doc_note)
        val textIdx = cursor.getColumnIndexOrThrow(AnnotationsTable.COLUMN_TEXT)
        val noteIdx = cursor.getColumnIndexOrThrow(AnnotationsTable.COLUMN_NOTE)
        val sectionTitleIdx = cursor.getColumnIndexOrThrow("section_title")
        while (cursor.moveToNext()) {
            writer.write("* " + cursor.getString(sectionTitleIdx) + "\n")
            writer.write("  \"" + cursor.getString(textIdx) + "\"\n")
            val note = cursor.getString(noteIdx)
            if (!TextUtils.isEmpty(note)) {
                writer.write("  \n  $noteLabel\n  $note\n")
            }
            writer.write("\n\n")
        }
    }

    @Throws(IOException::class)
    private fun writeBookmarks(cursor: Cursor, writer: OutputStreamWriter) {
        val sectionTitleIdx = cursor.getColumnIndexOrThrow("section_title")
        val pageIdx = cursor.getColumnIndexOrThrow(BookmarksTable.COLUMN_PAGE)
        while (cursor.moveToNext()) {
            writer.write("* ")
            writer.write(cursor.getString(sectionTitleIdx) + "\n")
            writer.write("  Page: " + cursor.getInt(pageIdx) + "\n\n")
        }
    }
}
