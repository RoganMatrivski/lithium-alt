package id.my.rgmtrv.lithium_alt;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.transition.ChangeBounds;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import androidx.core.view.ViewCompat;
import androidx.interpolator.view.animation.FastOutSlowInInterpolator;
import id.my.rgmtrv.lithium_alt.widget.PhotoViewDragToCloseFrame;
import id.my.rgmtrv.lithium_alt.widget.ScrimInsetsFrameLayout;
import com.github.chrisbanes.photoview.OnViewTapListener;
import com.github.chrisbanes.photoview.PhotoView;

public class PhotoActivity extends BaseActivity implements View.OnSystemUiVisibilityChangeListener, OnViewTapListener, PhotoViewDragToCloseFrame.Listener {
    public static Bitmap sPhotoCarry;
    private Bitmap mBitmap;
    private boolean mChromeVisible;
    private PhotoViewDragToCloseFrame mCloseFrame;
    private View mDecorView;
    private PhotoView mImageView;
    private ScrimInsetsFrameLayout mScrimLayout;
    private ColorDrawable mWindowBg = new ColorDrawable(ViewCompat.MEASURED_STATE_MASK);

    @Override // id.my.rgmtrv.lithium_alt.BaseActivity, androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().setBackgroundDrawable(this.mWindowBg);
        if (Build.VERSION.SDK_INT >= 19) {
            getWindow().getDecorView().setSystemUiVisibility(1792);
        }
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams attributes = getWindow().getAttributes();
            attributes.layoutInDisplayCutoutMode = 1;
            getWindow().setAttributes(attributes);
        }
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setSharedElementEnterTransition(new ChangeBounds().setDuration(250L).setInterpolator(new FastOutSlowInInterpolator()));
            getWindow().setSharedElementsUseOverlay(false);
        }
        setToolbarHasElevation(false);
        setContentView(R.layout.activity_photo);
        setUseScreenSettings(true);
        setDisplayUpButton(true);
        View decorView = getWindow().getDecorView();
        this.mDecorView = decorView;
        decorView.setOnSystemUiVisibilityChangeListener(this);
        Bitmap bitmap = (Bitmap) getLastCustomNonConfigurationInstance();
        this.mBitmap = bitmap;
        if (bitmap == null) {
            this.mBitmap = sPhotoCarry;
            sPhotoCarry = null;
        }
        ScrimInsetsFrameLayout scrimInsetsFrameLayout = (ScrimInsetsFrameLayout) findViewById(R.id.scrim_layout);
        this.mScrimLayout = scrimInsetsFrameLayout;
        scrimInsetsFrameLayout.setOnInsetsCallback(new ScrimInsetsFrameLayout.OnInsetsCallback() { 
            @Override // id.my.rgmtrv.lithium_alt.widget.ScrimInsetsFrameLayout.OnInsetsCallback
            public final void onInsetsChanged(Rect rect) {
                lambda$onCreate$0$PhotoActivity(rect);
            }
        });
        PhotoViewDragToCloseFrame photoViewDragToCloseFrame = (PhotoViewDragToCloseFrame) findViewById(R.id.close_frame);
        this.mCloseFrame = photoViewDragToCloseFrame;
        photoViewDragToCloseFrame.setOnCloseListener(this);
        PhotoView photoView = (PhotoView) findViewById(R.id.showcasedImage);
        this.mImageView = photoView;
        photoView.setOnViewTapListener(this);
        this.mImageView.setImageDrawable(new OpaqueBitmapDrawable(getResources(), this.mBitmap));
        ViewCompat.setTransitionName(this.mImageView, "showcased_image");
        this.mChromeVisible = true;
    }

    public  void lambda$onCreate$0$PhotoActivity(Rect rect) {
        findViewById(R.id.ui_container).setPadding(rect.left, rect.top, rect.right, rect.bottom);
    }

    @Override // androidx.activity.ComponentActivity
    public Object onRetainCustomNonConfigurationInstance() {
        return this.mBitmap;
    }

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    protected void onSaveInstanceState(Bundle bundle) {
        super.onSaveInstanceState(bundle);
        bundle.putBoolean("chrome_visible", this.mChromeVisible);
    }

    @Override // android.app.Activity
    protected void onRestoreInstanceState(Bundle bundle) {
        super.onRestoreInstanceState(bundle);
        setChromeVisible(bundle.getBoolean("chrome_visible"), false);
    }

    @Override // android.app.Activity
    public void finishAfterTransition() {
        super.finishAfterTransition();
        this.mCloseFrame.stop();
    }

    private void setChromeVisible(final boolean z, boolean z2) {
        if (this.mChromeVisible == z) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 19) {
            this.mDecorView.setSystemUiVisibility(z ? 1792 : 3846);
        }
        if (z2) {
            getToolbar().animate().alpha(z ? 1.0f : 0.0f).setDuration(100L).setInterpolator(new DecelerateInterpolator()).setListener(new AnimatorListenerAdapter() { 
                @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
                public void onAnimationStart(Animator animator) {
                    if (z) {
                        PhotoActivity.this.setToolbarVisible(true);
                    }
                }

                @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
                public void onAnimationEnd(Animator animator) {
                    PhotoActivity.this.setToolbarVisible(z);
                }
            });
        } else {
            setToolbarVisible(z);
        }
        this.mChromeVisible = z;
    }

    @Override // android.view.View.OnSystemUiVisibilityChangeListener
    public void onSystemUiVisibilityChange(int i) {
        if ((i & 4) == 0) {
            setChromeVisible(true, true);
        } else {
            setChromeVisible(false, true);
        }
    }

    @Override // com.github.chrisbanes.photoview.OnViewTapListener
    public void onViewTap(View view, float f, float f2) {
        setChromeVisible(!this.mChromeVisible, true);
    }

    @Override // id.my.rgmtrv.lithium_alt.widget.PhotoViewDragToCloseFrame.Listener
    public void onDragCloseRatio(float f) {
        if (Build.VERSION.SDK_INT >= 21) {
            this.mWindowBg.setAlpha((int) (((-255.0f) * f) + 255.0f));
        }
        getToolbar().setAlpha(1.0f - f);
    }

    @Override // id.my.rgmtrv.lithium_alt.widget.PhotoViewDragToCloseFrame.Listener
    public void onDragClose() {
        supportFinishAfterTransition();
    }

    private static class OpaqueBitmapDrawable extends BitmapDrawable {
        private Rect mBounds;
        private boolean mDrawBackground;

        @Override // android.graphics.drawable.BitmapDrawable, android.graphics.drawable.Drawable
        public int getOpacity() {
            return -1;
        }

        public OpaqueBitmapDrawable(Resources resources, Bitmap bitmap) {
            super(resources, bitmap);
            if (bitmap != null) {
                this.mDrawBackground = bitmap.hasAlpha();
            }
        }

        @Override // android.graphics.drawable.BitmapDrawable, android.graphics.drawable.Drawable
        protected void onBoundsChange(Rect rect) {
            super.onBoundsChange(rect);
            this.mBounds = rect;
        }

        @Override // android.graphics.drawable.BitmapDrawable, android.graphics.drawable.Drawable
        public void draw(Canvas canvas) {
            if (this.mDrawBackground && this.mBounds != null) {
                canvas.save();
                canvas.clipRect(this.mBounds);
                canvas.drawColor(-1);
                canvas.restore();
            }
            super.draw(canvas);
        }
    }
}
