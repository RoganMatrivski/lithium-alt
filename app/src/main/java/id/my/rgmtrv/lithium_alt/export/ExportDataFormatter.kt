package id.my.rgmtrv.lithium_alt.export

import android.content.Context
import android.database.Cursor
import java.io.IOException
import java.io.OutputStreamWriter

interface ExportDataFormatter {
    @Throws(IOException::class)
    fun format(context: Context, bookTitle: String, annotationsCursor: Cursor?, bookmarksCursor: Cursor?, writer: OutputStreamWriter)

    val fileExtension: String

    val mimeType: String
}
