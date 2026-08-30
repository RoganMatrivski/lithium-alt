package id.my.rgmtrv.lithium_alt.widget;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.util.TypedValue;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import id.my.rgmtrv.lithium_alt.R;

public class NavigationTintedToolbar extends Toolbar {
    private int mColorControlNormal;
    private boolean mColorFetched;

    public NavigationTintedToolbar(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
    }

    @Override // androidx.appcompat.widget.Toolbar
    public void setNavigationIcon(Drawable drawable) {
        if (drawable == null) {
            super.setNavigationIcon(drawable);
            return;
        }
        fetchColor();
        Drawable drawableWrap = DrawableCompat.wrap(drawable);
        DrawableCompat.setTint(drawableWrap, this.mColorControlNormal);
        super.setNavigationIcon(drawableWrap);
    }

    private void fetchColor() {
        if (this.mColorFetched) {
            return;
        }
        Context context = getContext();
        Resources.Theme theme = context.getTheme();
        TypedValue typedValue = new TypedValue();
        if (theme.resolveAttribute(androidx.appcompat.R.attr.colorControlNormal, typedValue, true)) {
            this.mColorControlNormal = ContextCompat.getColor(context, typedValue.resourceId);
        }
        this.mColorFetched = true;
    }
}
