package id.my.rgmtrv.lithium_alt.export

import android.app.Dialog
import android.content.Context
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.CheckBox
import android.widget.CompoundButton
import android.widget.RadioGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import id.my.rgmtrv.lithium_alt.R
import id.my.rgmtrv.lithium_alt.db.BooksTable
import id.my.rgmtrv.lithium_alt.db.DatabaseProvider

class ExportDataDialog : DialogFragment(), DialogInterface.OnClickListener, CompoundButton.OnCheckedChangeListener {
    private var mBookId: Long = 0
    private var mBookTitle: String = ""
    private var mExportBookmarksCheck: CheckBox? = null
    private var mExportFormatGroup: RadioGroup? = null
    private var mExportHighlightsCheck: CheckBox? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mBookId = requireArguments().getLong(EXTRA_BOOK_ID)
        val db = DatabaseProvider.getDatabase(requireContext())
        db.query(
            BooksTable.TABLE_NAME,
            arrayOf(BooksTable.COLUMN_TITLE),
            "_id=?",
            arrayOf(mBookId.toString()),
            null, null, null
        ).use { cursor ->
            if (cursor.moveToNext()) {
                mBookTitle = cursor.getString(0) ?: ""
            } else {
                dismiss()
            }
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = LayoutInflater.from(activity).inflate(R.layout.dialog_export, null, false)
        view.findViewById<TextView>(R.id.book_title).text = mBookTitle

        mExportHighlightsCheck = view.findViewById<CheckBox>(R.id.data_highlights).apply {
            setOnCheckedChangeListener(this@ExportDataDialog)
            isChecked = true
        }

        mExportBookmarksCheck = view.findViewById<CheckBox>(R.id.data_bookmarks).apply {
            setOnCheckedChangeListener(this@ExportDataDialog)
            isChecked = true
        }

        mExportFormatGroup = view.findViewById<RadioGroup>(R.id.format_group).apply {
            check(R.id.format_html)
        }

        return AlertDialog.Builder(requireActivity())
            .setTitle(R.string.export_dialog_title)
            .setView(view)
            .setPositiveButton(R.string.export_dialog_ok, this)
            .setNegativeButton(R.string.export_dialog_cancel, null as DialogInterface.OnClickListener?)
            .create()
    }

    override fun onClick(dialog: DialogInterface?, which: Int) {
        val context = context ?: return
        val formatter: ExportDataFormatter = if (mExportFormatGroup?.checkedRadioButtonId == R.id.format_txt) {
            PlainTextExportDataFormatter()
        } else {
            HtmlExportDataFormatter()
        }
        val highlights = mExportHighlightsCheck?.isChecked == true
        val bookmarks = mExportBookmarksCheck?.isChecked == true
        ExportDataTask(
            context,
            formatter,
            mBookId,
            mBookTitle,
            DatabaseProvider.getDatabase(context),
            highlights,
            bookmarks
        ).execute()
    }

    override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
        val alertDialog = dialog as? AlertDialog ?: return
        val enabled = (mExportHighlightsCheck?.isChecked == true) || (mExportBookmarksCheck?.isChecked == true)
        alertDialog.getButton(DialogInterface.BUTTON_POSITIVE)?.isEnabled = enabled
    }

    companion object {
        private const val EXTRA_BOOK_ID = "book_id"
        private const val TAG = "ExportDataDialog"

        @JvmStatic
        fun newInstance(bookId: Long): ExportDataDialog {
            return ExportDataDialog().apply {
                arguments = Bundle().apply {
                    putLong(EXTRA_BOOK_ID, bookId)
                }
            }
        }
    }
}
