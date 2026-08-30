package id.my.rgmtrv.lithium_alt.util;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;

public class DialogUtils {
    public static AlertDialog showProgressDialog(Context context, CharSequence message) {
        AlertDialog dialog = new AlertDialog.Builder(context)
            .setView(createProgressView(context, message))
            .setCancelable(false)
            .create();
        dialog.show();
        return dialog;
    }

    public static AlertDialog showProgressDialog(Context context, int messageResId) {
        return showProgressDialog(context, context.getString(messageResId));
    }

    private static View createProgressView(Context context, CharSequence message) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        int pad = Utils.dpToPx(context, 20);
        layout.setPadding(pad, pad, pad, pad);
        layout.setGravity(Gravity.CENTER_VERTICAL);

        ProgressBar progressBar = new ProgressBar(context);
        progressBar.setIndeterminate(true);
        layout.addView(progressBar);

        TextView textView = new TextView(context);
        textView.setText(message);
        textView.setTextAppearance(context, androidx.appcompat.R.style.TextAppearance_AppCompat_Subhead);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.leftMargin = Utils.dpToPx(context, 16);
        textView.setLayoutParams(params);
        layout.addView(textView);

        return layout;
    }
}
