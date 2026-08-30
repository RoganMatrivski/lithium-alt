package id.my.rgmtrv.lithium_alt.export;

import android.content.Context;
import android.database.Cursor;
import android.text.Html;
import android.text.TextUtils;
import id.my.rgmtrv.lithium_alt.R;
import id.my.rgmtrv.lithium_alt.db.AnnotationsTable;
import id.my.rgmtrv.lithium_alt.db.BookmarksTable;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;

public class HtmlExportDataFormatter implements ExportDataFormatter {
    @Override // id.my.rgmtrv.lithium_alt.export.ExportDataFormatter
    public String getFileExtension() {
        return "html";
    }

    @Override // id.my.rgmtrv.lithium_alt.export.ExportDataFormatter
    public String getMimeType() {
        return "text/html";
    }

    @Override // id.my.rgmtrv.lithium_alt.export.ExportDataFormatter
    public void format(Context context, String str, Cursor cursor, Cursor cursor2, OutputStreamWriter outputStreamWriter) throws IOException {
        StringBuilder sb = new StringBuilder();
        InputStream inputStreamOpen = context.getAssets().open("export_html_style.css");
        BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStreamOpen));
        while (true) {
            String line = bufferedReader.readLine();
            if (line == null) {
                break;
            } else {
                sb.append(line);
            }
        }
        bufferedReader.close();
        inputStreamOpen.close();
        outputStreamWriter.write("<html><head>\n");
        outputStreamWriter.write("<style type='text/css'>\n");
        outputStreamWriter.write(sb.toString());
        outputStreamWriter.write("</style>\n");
        outputStreamWriter.write("</head>\n");
        outputStreamWriter.write("<body>\n");
        outputStreamWriter.write("<h1>" + Html.escapeHtml(str) + "</h1>\n");
        if (cursor != null) {
            outputStreamWriter.write(String.format("<h2>%s</h1>", Html.escapeHtml(context.getString(R.string.export_doc_highlights_header))));
            writeAnnotations(context, cursor, outputStreamWriter);
        }
        if (cursor2 != null) {
            outputStreamWriter.write(String.format("<h2>%s</h1>", Html.escapeHtml(context.getString(R.string.export_doc_bookmarks_header))));
            writeBookmarks(cursor2, outputStreamWriter);
        }
        outputStreamWriter.write("</body></html>");
    }

    private void writeAnnotations(Context context, Cursor cursor, OutputStreamWriter outputStreamWriter) throws IOException {
        String strEscapeHtml = Html.escapeHtml(context.getString(R.string.export_doc_note));
        int columnIndexOrThrow = cursor.getColumnIndexOrThrow(AnnotationsTable.COLUMN_TEXT);
        int columnIndexOrThrow2 = cursor.getColumnIndexOrThrow(AnnotationsTable.COLUMN_NOTE);
        int columnIndexOrThrow3 = cursor.getColumnIndexOrThrow(AnnotationsTable.COLUMN_COLOR);
        cursor.getColumnIndexOrThrow(AnnotationsTable.COLUMN_TYPE);
        int columnIndexOrThrow4 = cursor.getColumnIndexOrThrow("section_title");
        while (cursor.moveToNext()) {
            String strEscapeHtmlIfNotNull = escapeHtmlIfNotNull(cursor.getString(columnIndexOrThrow4));
            String strEscapeHtmlIfNotNull2 = escapeHtmlIfNotNull(cursor.getString(columnIndexOrThrow));
            String strEscapeHtmlIfNotNull3 = escapeHtmlIfNotNull(cursor.getString(columnIndexOrThrow2));
            String str = "#" + Integer.toHexString(cursor.getInt(columnIndexOrThrow3));
            outputStreamWriter.write("<div class='annotation'>\n");
            outputStreamWriter.write(String.format("<div class='color' style='background-color: %s'></div>\n", str));
            outputStreamWriter.write(String.format("<div class='title'>%s</div>\n", strEscapeHtmlIfNotNull));
            outputStreamWriter.write(String.format("<div class='highlight'>%s</div>\n", strEscapeHtmlIfNotNull2));
            outputStreamWriter.write("</div>\n");
            if (!TextUtils.isEmpty(strEscapeHtmlIfNotNull3)) {
                outputStreamWriter.write(String.format("<div class='notelabel'>%s</div>\n", strEscapeHtml));
                outputStreamWriter.write(String.format("<div class='note'>%s</div>\n", strEscapeHtmlIfNotNull3));
            }
        }
    }

    private void writeBookmarks(Cursor cursor, OutputStreamWriter outputStreamWriter) throws IOException {
        int columnIndexOrThrow = cursor.getColumnIndexOrThrow("section_title");
        int columnIndexOrThrow2 = cursor.getColumnIndexOrThrow(BookmarksTable.COLUMN_PAGE);
        outputStreamWriter.write("<ul>");
        while (cursor.moveToNext()) {
            outputStreamWriter.write("<li>");
            outputStreamWriter.write("<div class='bookmark-title'>" + escapeHtmlIfNotNull(cursor.getString(columnIndexOrThrow)) + "</div>\n");
            outputStreamWriter.write("<div class='bookmark-content'>Page " + cursor.getInt(columnIndexOrThrow2) + "</div>\n\n");
            outputStreamWriter.write("</li>");
        }
        outputStreamWriter.write("</ul>");
    }

    private static String escapeHtmlIfNotNull(String str) {
        if (str != null) {
            return Html.escapeHtml(str);
        }
        return null;
    }
}
