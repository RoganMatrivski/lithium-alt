package id.my.rgmtrv.lithium_alt.util

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog

object DialogUtils {
    @JvmStatic
    fun showProgressDialog(context: Context, message: CharSequence): AlertDialog {
        val dialog = AlertDialog.Builder(context)
            .setView(createProgressView(context, message))
            .setCancelable(false)
            .create()
        dialog.show()
        return dialog
    }

    @JvmStatic
    fun showProgressDialog(context: Context, @StringRes messageResId: Int): AlertDialog {
        return showProgressDialog(context, context.getString(messageResId))
    }

    private fun createProgressView(context: Context, message: CharSequence): View {
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            val pad = Utils.dpToPx(context, 20)
            setPadding(pad, pad, pad, pad)
            gravity = Gravity.CENTER_VERTICAL
        }

        val progressBar = ProgressBar(context).apply {
            isIndeterminate = true
        }
        layout.addView(progressBar)

        val textView = TextView(context).apply {
            text = message
            setTextAppearance(context, androidx.appcompat.R.style.TextAppearance_AppCompat_Subhead)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = Utils.dpToPx(context, 16)
            }
        }
        layout.addView(textView)

        return layout
    }
}
