package id.my.rgmtrv.lithium_alt.library

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import id.my.rgmtrv.lithium_alt.R
import id.my.rgmtrv.lithium_alt.exceptions.EncryptedBookException
import id.my.rgmtrv.lithium_alt.exceptions.MalformedBookException
import id.my.rgmtrv.lithium_alt.util.HtmlCompat
import id.my.rgmtrv.lithium_alt.util.Utils

class LibraryUpdateReportDialog : DialogFragment() {

    private var mResult: LibraryUpdate.Result? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        mResult = arguments?.getSerializable("result") as? LibraryUpdate.Result
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = LayoutInflater.from(requireActivity()).inflate(R.layout.dialog_library_update_report, null as ViewGroup?, false)
        view.findViewById<ListView>(R.id.files).adapter = Adapter()
        val count = mResult?.failedCount ?: 0
        return AlertDialog.Builder(requireActivity())
            .setTitle(resources.getQuantityString(R.plurals.library_update_failed_details_title, count, count))
            .setView(view)
            .setPositiveButton(R.string.library_update_failed_details_close, null as DialogInterface.OnClickListener?)
            .create()
    }

    fun getReasonString(failedBook: LibraryUpdate.FailedBook): String {
        var filename = failedBook.filename ?: ""
        val lastSlash = filename.lastIndexOf('/')
        if (lastSlash > -1) {
            filename = filename.substring(lastSlash + 1)
        }
        val formatted = "<b>$filename</b>"
        return when (failedBook.exception) {
            is MalformedBookException -> getString(R.string.library_update_failed_details_malformed, formatted)
            is EncryptedBookException -> getString(R.string.library_update_failed_details_encrypted, formatted)
            else -> getString(R.string.library_update_failed_details_other, formatted)
        }
    }

    private inner class Adapter : BaseAdapter() {
        override fun getItemId(position: Int): Long = 0L

        override fun getCount(): Int = mResult?.failedBooks?.size ?: 0

        override fun getItem(position: Int): Any? = mResult?.failedBooks?.get(position)

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val view = convertView ?: LayoutInflater.from(requireActivity()).inflate(R.layout.dialog_library_update_report_item, parent, false)
            val textView = view.findViewById<TextView>(R.id.text)
            val textView2 = view.findViewById<TextView>(R.id.location)
            val failedBook = mResult?.failedBooks?.get(position)
            if (failedBook != null) {
                textView.text = HtmlCompat.fromHtml(getReasonString(failedBook))
                textView2.text = Utils.getPathFromUrl(failedBook.filename)
            }
            return view
        }
    }

    companion object {
        @JvmStatic
        fun newInstance(result: LibraryUpdate.Result): LibraryUpdateReportDialog {
            val dialog = LibraryUpdateReportDialog()
            val bundle = Bundle().apply {
                putSerializable("result", result)
            }
            dialog.arguments = bundle
            return dialog
        }
    }
}
