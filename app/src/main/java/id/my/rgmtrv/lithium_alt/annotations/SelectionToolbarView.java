package id.my.rgmtrv.lithium_alt.annotations;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import androidx.preference.PreferenceManager;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Interpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.core.view.ViewCompat;
import androidx.interpolator.view.animation.FastOutSlowInInterpolator;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import id.my.rgmtrv.lithium_alt.R;
import id.my.rgmtrv.lithium_alt.model.ProManager;
import id.my.rgmtrv.lithium_alt.util.Utils;
import id.my.rgmtrv.lithium_alt.widget.ConstrainedContainerView;
import com.google.api.client.http.HttpStatusCodes;
import java.util.ArrayList;

public class SelectionToolbarView extends CardView implements View.OnClickListener, SelectionToolbarOverflowAdapter.Listener {
    private static final String TAG = "SelectionToolbarView";
    private int mAnchorY;
    private int mAnnotationMargin;
    private View.OnClickListener mColorClickListener;
    private ViewGroup mColorsView;
    private View mContainerView;
    private Context mContext;
    private Interpolator mFastOutSlowInInterpolator;
    private ValueAnimator mHeightAnimator;
    private boolean mIgnoreTouches;
    private boolean mInNotesDialog;
    private ToolbarListener mListener;
    private int mMarginAboveSelection;
    private int mMarginBelowSelection;
    private View mNormalContainerView;
    private View mNotesContainerView;
    private TextView mNotesView;
    private SelectionToolbarOverflowAdapter mOverflowAdapter;
    private ImageButton mOverflowButton;
    private ConstrainedContainerView mOverflowContainerView;
    private int mScreenMargin;
    private boolean mSearchInOverflow;
    private boolean mShownUpwards;
    private State mState;
    private ImageButton mUnderlineButton;
    private boolean mVisible;
    private Button mWebSearchButton;
    private ValueAnimator mWidthAnimator;

    public static class State {
        public static final int TYPE_ANNOTATION = 1;
        public static final int TYPE_TEXT_SELECTION = 0;
        int annotationType;
        int color;
        String notes;
        int stateType;
        String text;
    }

    public interface ToolbarListener {
        void onAnnotationDelete();

        void onColorPicked(int i);

        void onDismiss();

        void onNotesUpdated(String str);

        void onTypeSet(int i);
    }

    public  void lambda$new$0$SelectionToolbarView(View view) {
        onColorClick(((Integer) view.findViewById(R.id.image).getTag()).intValue());
    }

    public SelectionToolbarView(Context context) {
        super(context);
        this.mColorClickListener = new View.OnClickListener() { 
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                lambda$new$0$SelectionToolbarView(view);
            }
        };
        this.mContext = context;
        LayoutInflater.from(context).inflate(R.layout.selection_toolbar, this);
        Resources resources = getResources();
        this.mScreenMargin = resources.getDimensionPixelOffset(R.dimen.selection_toolbar_screen_margin);
        this.mMarginAboveSelection = resources.getDimensionPixelOffset(R.dimen.selection_toolbar_selection_margin_above);
        this.mMarginBelowSelection = resources.getDimensionPixelOffset(R.dimen.selection_toolbar_selection_margin_below);
        this.mAnnotationMargin = resources.getDimensionPixelOffset(R.dimen.selection_toolbar_annotation_margin);
        setRadius(Utils.dpToPx(context, 4));
        findViewById(R.id.copy).setOnClickListener(this);
        findViewById(R.id.share).setOnClickListener(this);
        Button button = (Button) findViewById(R.id.web_search);
        this.mWebSearchButton = button;
        button.setOnClickListener(this);
        ImageButton imageButton = (ImageButton) findViewById(R.id.overflow);
        this.mOverflowButton = imageButton;
        imageButton.setOnClickListener(this);
        RecyclerView recyclerView = (RecyclerView) findViewById(R.id.overflow_actions);
        SelectionToolbarOverflowAdapter selectionToolbarOverflowAdapter = new SelectionToolbarOverflowAdapter(this.mContext, this);
        this.mOverflowAdapter = selectionToolbarOverflowAdapter;
        recyclerView.setAdapter(selectionToolbarOverflowAdapter);
        recyclerView.setLayoutManager(new LinearLayoutManager(this.mContext, 1, false));
        this.mContainerView = findViewById(R.id.container);
        this.mNormalContainerView = findViewById(R.id.normal_container);
        this.mOverflowContainerView = (ConstrainedContainerView) findViewById(R.id.overflow_container);
        this.mColorsView = (ViewGroup) findViewById(R.id.colors);
        buildColorsView();
        ImageButton imageButton2 = (ImageButton) findViewById(R.id.underline);
        this.mUnderlineButton = imageButton2;
        imageButton2.setImageDrawable(DrawableCompat.wrap(imageButton2.getDrawable()));
        this.mUnderlineButton.setOnClickListener(this);
        this.mNotesContainerView = findViewById(R.id.notes_container);
        TextView textView = (TextView) findViewById(R.id.notes);
        this.mNotesView = textView;
        textView.setOnClickListener(new View.OnClickListener() { 
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                lambda$new$1$SelectionToolbarView(view);
            }
        });
        this.mFastOutSlowInInterpolator = new FastOutSlowInInterpolator();
    }

    public  void lambda$new$1$SelectionToolbarView(View view) {
        startNotesDialog();
    }

    public void setToolbarListener(ToolbarListener toolbarListener) {
        this.mListener = toolbarListener;
    }

    private void buildColorsView() {
        LayoutInflater layoutInflaterFrom = LayoutInflater.from(this.mContext);
        addColorView(layoutInflaterFrom, 0);
        for (int i : ProManager.isUnlocked(this.mContext) ? AnnotationColors.PRO_COLORS : AnnotationColors.FREE_COLORS) {
            addColorView(layoutInflaterFrom, i);
        }
    }

    private void addColorView(LayoutInflater layoutInflater, int i) {
        View viewInflate = layoutInflater.inflate(R.layout.selection_toolbar_color_button, this.mColorsView, false);
        ImageView imageView = (ImageView) viewInflate.findViewById(R.id.image);
        if (i == 0) {
            imageView.setImageResource(R.drawable.annotation_color_none);
        } else {
            imageView.setImageDrawable(getCircularColorDrawable(i));
        }
        imageView.setTag(Integer.valueOf(i));
        viewInflate.setOnClickListener(this.mColorClickListener);
        this.mColorsView.addView(viewInflate);
    }

    private void updateColorsView() {
        Drawable drawable = ContextCompat.getDrawable(this.mContext, R.drawable.annotation_color_none);
        Drawable drawableWrap = DrawableCompat.wrap(ContextCompat.getDrawable(this.mContext, R.drawable.ic_annotation_remove));
        DrawableCompat.setTint(drawableWrap, ContextCompat.getColor(this.mContext, R.color.annotation_remove_color));
        for (int i = 0; i < this.mColorsView.getChildCount(); i++) {
            ImageView imageView = (ImageView) this.mColorsView.getChildAt(i).findViewById(R.id.image);
            int iIntValue = ((Integer) imageView.getTag()).intValue();
            if (iIntValue == 0) {
                imageView.setImageDrawable(this.mState.stateType == 0 ? drawable : drawableWrap);
            }
            imageView.setActivated(iIntValue == this.mState.color);
        }
    }

    private void updateUnderlineView() {
        this.mUnderlineButton.setActivated(this.mState.annotationType == 1);
    }

    private Drawable getCircularColorDrawable(int i) {
        int i2 = i | ViewCompat.MEASURED_STATE_MASK;
        GradientDrawable gradientDrawable = (GradientDrawable) ContextCompat.getDrawable(this.mContext, R.drawable.annotation_color).mutate();
        gradientDrawable.setColor(i2);
        gradientDrawable.setStroke(Utils.dpToPx(this.mContext, 1), ColorUtils.compositeColors(ContextCompat.getColor(this.mContext, R.color.color_circle_stroke_overlay), i2));
        return gradientDrawable;
    }

    public void show(State state, Rect rect) {
        Rect rect2 = new Rect(0, 0, ((View) getParent()).getWidth(), ((View) getParent()).getHeight());
        Rect rect3 = new Rect();
        if (rect3.setIntersect(rect, rect2)) {
            if (state != null) {
                this.mState = state;
                updateColorsView();
                updateNotesView();
                updateUnderlineView();
            }
            this.mNotesContainerView.setVisibility(this.mState.color != 0 ? 0 : 8);
            resetAnimations();
            calculateAndApplyPosition(rect3);
            moveActionsToOverflowMaybe();
            setupOverflowMenu();
            setVisibility(0);
            setAlpha(0.0f);
            animate().cancel();
            animate().alpha(1.0f).setDuration(150L);
            this.mVisible = true;
        }
    }

    
    
    
    private void calculateAndApplyPosition(Rect rect) {
        int iCenterY;
        char c;
        int width = ((View) getParent()).getWidth();
        int height2 = ((View) getParent()).getHeight();
        int iCenterX = rect.centerX();
        measure(View.MeasureSpec.makeMeasureSpec(width - (this.mScreenMargin * 2), Integer.MIN_VALUE), 0);
        int measuredWidth = getMeasuredWidth() / 2;
        int i = iCenterX - measuredWidth;
        int i2 = this.mScreenMargin;
        if (i < i2) {
            iCenterX = measuredWidth + i2;
        }
        if (iCenterX + measuredWidth > width - i2) {
            iCenterX = (width - i2) - measuredWidth;
        }
        int i3 = rect.top;
        int i4 = height2 - rect.bottom;
        if (rect.height() > height2 / 2) {
            iCenterY = rect.centerY();
            c = '0';
        } else if (i4 > i3) {
            iCenterY = rect.bottom + (this.mState.stateType == 1 ? this.mAnnotationMargin : this.mMarginBelowSelection);
            c = 'P';
        } else {
            iCenterY = rect.top - (this.mState.stateType == 1 ? this.mAnnotationMargin : this.mMarginAboveSelection);
            c = '0';
        }
        this.mAnchorY = iCenterY;
        RelativeLayout.LayoutParams layoutParams = (RelativeLayout.LayoutParams) getLayoutParams();
        layoutParams.leftMargin = (iCenterX - measuredWidth) - this.mScreenMargin;
        int height = ((View) getParent()).getHeight();
        if (c == '0') {
            layoutParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
            layoutParams.topMargin = 0;
            layoutParams.bottomMargin = (height - iCenterY) - this.mScreenMargin;
            this.mShownUpwards = true;
        } else if (c == 'P') {
            layoutParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, 0);
            layoutParams.topMargin = iCenterY - this.mScreenMargin;
            layoutParams.bottomMargin = 0;
            this.mShownUpwards = false;
        }
        setLayoutParams(layoutParams);
    }

    public void hide() {
        if (this.mVisible) {
            animate().cancel();
            animate().alpha(0.0f).setDuration(100L).withEndAction(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$hide$2$SelectionToolbarView();
                }
            });
            this.mVisible = false;
        }
    }

    public  void lambda$hide$2$SelectionToolbarView() {
        setVisibility(4);
        this.mNotesContainerView.setVisibility(8);
    }

    private void startNotesDialog() {
        View viewInflate = LayoutInflater.from(getContext()).inflate(R.layout.dialog_notes_edit, (ViewGroup) null);
        final EditText editText = (EditText) viewInflate.findViewById(R.id.notes);
        editText.setText(this.mState.notes);
        AlertDialog alertDialogCreate = new AlertDialog.Builder(getContext()).setView(viewInflate).setNegativeButton(R.string.selection_notes_dialog_cancel, (DialogInterface.OnClickListener) null).setPositiveButton(R.string.selection_notes_dialog_save, new DialogInterface.OnClickListener() { 
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                lambda$startNotesDialog$3$SelectionToolbarView(editText, dialogInterface, i);
            }
        }).setOnCancelListener(new DialogInterface.OnCancelListener() { 
            @Override // android.content.DialogInterface.OnCancelListener
            public final void onCancel(DialogInterface dialogInterface) {
                lambda$startNotesDialog$4$SelectionToolbarView(editText, dialogInterface);
            }
        }).setOnDismissListener(new DialogInterface.OnDismissListener() { 
            @Override // android.content.DialogInterface.OnDismissListener
            public final void onDismiss(DialogInterface dialogInterface) {
                lambda$startNotesDialog$5$SelectionToolbarView(dialogInterface);
            }
        }).create();
        if (this.mState.notes == null) {
            viewInflate.findViewById(R.id.focus_catcher).setVisibility(8);
            editText.requestFocus();
            alertDialogCreate.getWindow().setSoftInputMode(4);
        }
        alertDialogCreate.show();
        this.mInNotesDialog = true;
    }

    public  void lambda$startNotesDialog$3$SelectionToolbarView(EditText editText, DialogInterface dialogInterface, int i) {
        updateNotes(editText.getText().toString());
    }

    public  void lambda$startNotesDialog$4$SelectionToolbarView(EditText editText, DialogInterface dialogInterface) {
        updateNotes(editText.getText().toString());
    }

    public  void lambda$startNotesDialog$5$SelectionToolbarView(DialogInterface dialogInterface) {
        this.mInNotesDialog = false;
    }

    private void updateNotes(String str) {
        if (str.trim().isEmpty()) {
            str = null;
        }
        this.mState.notes = str;
        updateNotesView();
        ToolbarListener toolbarListener = this.mListener;
        if (toolbarListener != null) {
            toolbarListener.onNotesUpdated(str);
        }
    }

    private void updateNotesView() {
        int color;
        this.mNotesView.setText(this.mState.notes != null ? this.mState.notes : getResources().getString(R.string.selection_notes_none));
        if (this.mState.notes != null) {
            TypedArray typedArrayObtainStyledAttributes = this.mContext.getTheme().obtainStyledAttributes(new int[]{android.R.attr.textColorPrimary});
            color = typedArrayObtainStyledAttributes.getColor(0, -1);
            typedArrayObtainStyledAttributes.recycle();
        } else {
            color = ContextCompat.getColor(this.mContext, R.color.selection_notes_none_color);
        }
        this.mNotesView.setTextColor(color);
    }

    @Override // android.view.View.OnClickListener
    public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.copy) {
            ((ClipboardManager) this.mContext.getSystemService("clipboard")).setPrimaryClip(ClipData.newPlainText("text", this.mState.text));
        } else if (id == R.id.overflow) {
            openOverflowMenu();
            return;
        } else if (id == R.id.share) {
            Intent intent = new Intent("android.intent.action.SEND");
            intent.putExtra("android.intent.extra.TEXT", this.mState.text);
            intent.setType("text/plain");
            if (intent.resolveActivity(this.mContext.getPackageManager()) != null) {
                Context context = this.mContext;
                context.startActivity(Intent.createChooser(intent, context.getString(R.string.selection_share_dialog)));
            }
        } else if (id == R.id.underline) {
            if (this.mState.annotationType != 1) {
                this.mState.annotationType = 1;
            } else {
                this.mState.annotationType = 0;
            }
            ToolbarListener toolbarListener = this.mListener;
            if (toolbarListener != null) {
                toolbarListener.onTypeSet(this.mState.annotationType);
            }
            updateUnderlineView();
            if (this.mState.stateType == 0) {
                SharedPreferences defaultSharedPreferences = PreferenceManager.getDefaultSharedPreferences(this.mContext);
                if (defaultSharedPreferences.getBoolean("underline_notice_shown", false)) {
                    return;
                }
                defaultSharedPreferences.edit().putBoolean("underline_notice_shown", true).apply();
                Toast.makeText(this.mContext, R.string.underline_notice, Toast.LENGTH_SHORT).show();
                return;
            }
            return;
        } else if (id == R.id.web_search) {
            Intent intent2 = new Intent("android.intent.action.WEB_SEARCH");
            intent2.putExtra("query", this.mState.text);
            if (intent2.resolveActivity(this.mContext.getPackageManager()) != null) {
                this.mContext.startActivity(intent2);
            } else {
                Toast.makeText(this.mContext, R.string.selection_web_search_failed, Toast.LENGTH_SHORT).show();
            }
        }
        ToolbarListener toolbarListener2 = this.mListener;
        if (toolbarListener2 != null) {
            toolbarListener2.onDismiss();
        }
    }

    private void onColorClick(int i) {
        if (i == 0 && this.mState.stateType == 1) {
            ToolbarListener toolbarListener = this.mListener;
            if (toolbarListener != null) {
                toolbarListener.onAnnotationDelete();
                return;
            }
            return;
        }
        if (this.mState.color == 0 && i != 0) {
            animateShowView(this.mNotesContainerView);
        } else if (this.mState.color != 0 && i == 0) {
            animateHideView(this.mNotesContainerView);
        }
        this.mState.color = i;
        updateColorsView();
        ToolbarListener toolbarListener2 = this.mListener;
        if (toolbarListener2 != null) {
            toolbarListener2.onColorPicked(i);
        }
    }

    private void animateShowView(View view) {
        boolean z = view.getVisibility() == 0;
        float alpha = view.getAlpha();
        ValueAnimator valueAnimator = this.mHeightAnimator;
        if (valueAnimator != null && valueAnimator.isRunning()) {
            this.mHeightAnimator.cancel();
        }
        view.measure(View.MeasureSpec.makeMeasureSpec(getWidth(), Integer.MIN_VALUE), 0);
        int height = this.mContainerView.getHeight();
        int height2 = this.mNormalContainerView.getHeight() + (z ? 0 : view.getMeasuredHeight());
        final ViewGroup.LayoutParams layoutParams = this.mNormalContainerView.getLayoutParams();
        layoutParams.height = height2;
        this.mNormalContainerView.setLayoutParams(layoutParams);
        final ViewGroup.LayoutParams layoutParams2 = this.mContainerView.getLayoutParams();
        ValueAnimator valueAnimatorOfInt = ValueAnimator.ofInt(height, height2);
        this.mHeightAnimator = valueAnimatorOfInt;
        valueAnimatorOfInt.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { 
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public final void onAnimationUpdate(ValueAnimator valueAnimator2) {
                lambda$animateShowView$6$SelectionToolbarView(layoutParams2, valueAnimator2);
            }
        });
        this.mHeightAnimator.addListener(new AnimatorListenerAdapter() { 
            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationEnd(Animator animator) {
                layoutParams2.height = -2;
                SelectionToolbarView.this.mContainerView.setLayoutParams(layoutParams2);
                layoutParams.height = -2;
                SelectionToolbarView.this.mNormalContainerView.setLayoutParams(layoutParams);
            }
        });
        int i = ItemTouchHelper.Callback.DEFAULT_SWIPE_ANIMATION_DURATION;
        if ((height2 - height) / getResources().getDisplayMetrics().density > 75.0d) {
            i = 325;
        }
        this.mHeightAnimator.setDuration(i);
        this.mHeightAnimator.setInterpolator(this.mFastOutSlowInInterpolator);
        this.mHeightAnimator.start();
        view.setVisibility(0);
        if (!z) {
            alpha = 0.0f;
        }
        view.setAlpha(alpha);
        view.animate().alpha(1.0f).setDuration(150L);
    }

    public  void lambda$animateShowView$6$SelectionToolbarView(ViewGroup.LayoutParams layoutParams, ValueAnimator valueAnimator) {
        layoutParams.height = ((Integer) valueAnimator.getAnimatedValue()).intValue();
        this.mContainerView.setLayoutParams(layoutParams);
    }

    private void animateHideView(final View view) {
        ValueAnimator valueAnimator = this.mHeightAnimator;
        if (valueAnimator != null && valueAnimator.isRunning()) {
            this.mHeightAnimator.cancel();
        }
        int height = this.mContainerView.getHeight();
        int height2 = this.mNormalContainerView.getHeight() - view.getHeight();
        final ViewGroup.LayoutParams layoutParams = this.mNormalContainerView.getLayoutParams();
        layoutParams.height = this.mNormalContainerView.getHeight();
        this.mNormalContainerView.setLayoutParams(layoutParams);
        final ViewGroup.LayoutParams layoutParams2 = this.mContainerView.getLayoutParams();
        ValueAnimator valueAnimatorOfInt = ValueAnimator.ofInt(height, height2);
        this.mHeightAnimator = valueAnimatorOfInt;
        valueAnimatorOfInt.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { 
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public final void onAnimationUpdate(ValueAnimator valueAnimator2) {
                lambda$animateHideView$7$SelectionToolbarView(layoutParams2, valueAnimator2);
            }
        });
        this.mHeightAnimator.addListener(new AnimatorListenerAdapter() { 
            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationEnd(Animator animator) {
                layoutParams2.height = -2;
                SelectionToolbarView.this.mContainerView.setLayoutParams(layoutParams2);
                layoutParams.height = -2;
                SelectionToolbarView.this.mNormalContainerView.setLayoutParams(layoutParams);
                view.setVisibility(8);
                view.setAlpha(1.0f);
            }
        });
        this.mHeightAnimator.setDuration(((double) (((float) (height - height2)) / getResources().getDisplayMetrics().density)) > 75.0d ? 275 : 200);
        this.mHeightAnimator.setInterpolator(this.mFastOutSlowInInterpolator);
        this.mHeightAnimator.start();
        view.animate().alpha(0.0f).setDuration(150L);
    }

    public  void lambda$animateHideView$7$SelectionToolbarView(ViewGroup.LayoutParams layoutParams, ValueAnimator valueAnimator) {
        layoutParams.height = ((Integer) valueAnimator.getAnimatedValue()).intValue();
        this.mContainerView.setLayoutParams(layoutParams);
    }

    private void transitionToView(final View view, final View view2, final int i, final int i2) {
        int iMax;
        final ViewGroup.LayoutParams layoutParams = this.mContainerView.getLayoutParams();
        final int width = this.mContainerView.getWidth();
        final int height = this.mContainerView.getHeight();
        final float x = getX() + width;
        int iAbs = Math.abs(i - width);
        int iAbs2 = Math.abs(i2 - height);
        double dSqrt = Math.sqrt((iAbs * iAbs) + (iAbs2 * iAbs2));
        double d = getResources().getDisplayMetrics().density;
        Double.isNaN(d);
        double d2 = dSqrt / d;
        if (d2 < 150.0d) {
            iMax = Math.max(200, 0);
        } else {
            iMax = d2 > 300.0d ? HttpStatusCodes.STATUS_CODE_MULTIPLE_CHOICES : ItemTouchHelper.Callback.DEFAULT_SWIPE_ANIMATION_DURATION;
        }
        ValueAnimator valueAnimatorOfInt = ValueAnimator.ofInt(width, i);
        this.mWidthAnimator = valueAnimatorOfInt;
        valueAnimatorOfInt.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { 
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public final void onAnimationUpdate(ValueAnimator valueAnimator) {
                lambda$transitionToView$8$SelectionToolbarView(layoutParams, x, view, i, view2, width, valueAnimator);
            }
        });
        long j = iMax;
        this.mWidthAnimator.setDuration(j);
        this.mWidthAnimator.start();
        ValueAnimator valueAnimatorOfInt2 = ValueAnimator.ofInt(height, i2);
        this.mHeightAnimator = valueAnimatorOfInt2;
        valueAnimatorOfInt2.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { 
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public final void onAnimationUpdate(ValueAnimator valueAnimator) {
                lambda$transitionToView$9$SelectionToolbarView(layoutParams, view, i2, view2, height, valueAnimator);
            }
        });
        this.mHeightAnimator.setDuration(j);
        this.mHeightAnimator.start();
        view2.setTranslationX(0.0f);
        view2.setTranslationY(0.0f);
        view.setTranslationX(0.0f);
        view.setTranslationY(0.0f);
        view.setAlpha(0.0f);
        view.animate().alpha(1.0f).setDuration(150L).setListener(null);
        view.setVisibility(0);
        final ViewGroup.LayoutParams layoutParams2 = view2.getLayoutParams();
        layoutParams2.width = width;
        layoutParams2.height = height;
        view2.setLayoutParams(layoutParams2);
        final ViewGroup.LayoutParams layoutParams3 = view.getLayoutParams();
        layoutParams3.width = i;
        layoutParams3.height = i2;
        view.setLayoutParams(layoutParams3);
        this.mIgnoreTouches = true;
        view2.animate().alpha(0.0f).setDuration(150L);
        this.mHeightAnimator.addListener(new AnimatorListenerAdapter() { 
            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationEnd(Animator animator) {
                view2.setVisibility(8);
                layoutParams2.width = -2;
                layoutParams2.height = -2;
                view2.setLayoutParams(layoutParams2);
                layoutParams3.width = -2;
                layoutParams3.height = -2;
                view.setLayoutParams(layoutParams3);
                layoutParams.width = -2;
                layoutParams.height = -2;
                SelectionToolbarView.this.mContainerView.setLayoutParams(layoutParams);
                SelectionToolbarView.this.mIgnoreTouches = false;
            }
        });
    }

    public  void lambda$transitionToView$8$SelectionToolbarView(ViewGroup.LayoutParams layoutParams, float f, View view, int i, View view2, int i2, ValueAnimator valueAnimator) {
        layoutParams.width = ((Integer) valueAnimator.getAnimatedValue()).intValue();
        this.mContainerView.setLayoutParams(layoutParams);
        setX(f - layoutParams.width);
        view.setTranslationX(layoutParams.width - i);
        view2.setTranslationX(layoutParams.width - i2);
    }

    public  void lambda$transitionToView$9$SelectionToolbarView(ViewGroup.LayoutParams layoutParams, View view, int i, View view2, int i2, ValueAnimator valueAnimator) {
        layoutParams.height = ((Integer) valueAnimator.getAnimatedValue()).intValue();
        this.mContainerView.setLayoutParams(layoutParams);
        if (this.mShownUpwards) {
            view.setTranslationY(layoutParams.height - i);
            view2.setTranslationY(layoutParams.height - i2);
        }
    }

    private void resetAnimations() {
        ValueAnimator valueAnimator = this.mWidthAnimator;
        if (valueAnimator != null) {
            valueAnimator.cancel();
            this.mHeightAnimator.cancel();
        }
        this.mNormalContainerView.animate().cancel();
        this.mOverflowContainerView.animate().cancel();
        this.mNormalContainerView.setVisibility(0);
        this.mNormalContainerView.setAlpha(1.0f);
        this.mNormalContainerView.setTranslationX(0.0f);
        this.mNormalContainerView.setTranslationY(0.0f);
        this.mOverflowContainerView.setVisibility(8);
        setTranslationX(0.0f);
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) this.mNormalContainerView.getLayoutParams();
        layoutParams.width = -2;
        layoutParams.height = -2;
        this.mNormalContainerView.setLayoutParams(layoutParams);
        FrameLayout.LayoutParams layoutParams2 = (FrameLayout.LayoutParams) this.mOverflowContainerView.getLayoutParams();
        layoutParams2.width = -2;
        layoutParams2.height = -2;
        this.mOverflowContainerView.setLayoutParams(layoutParams2);
        FrameLayout.LayoutParams layoutParams3 = (FrameLayout.LayoutParams) this.mContainerView.getLayoutParams();
        layoutParams3.width = -2;
        layoutParams3.height = -2;
        this.mContainerView.setLayoutParams(layoutParams3);
    }

    private void moveActionsToOverflowMaybe() {
        View viewFindViewById = findViewById(R.id.copy);
        View viewFindViewById2 = findViewById(R.id.share);
        View viewFindViewById3 = findViewById(R.id.web_search);
        if (measureViewWidth(viewFindViewById) + measureViewWidth(viewFindViewById2) + measureViewWidth(viewFindViewById3) + this.mOverflowButton.getWidth() > ((View) viewFindViewById.getParent()).getWidth()) {
            viewFindViewById3.setVisibility(8);
            this.mSearchInOverflow = true;
        } else {
            viewFindViewById3.setVisibility(0);
            this.mSearchInOverflow = false;
        }
    }

    private int measureViewWidth(View view) {
        view.measure(0, 0);
        return view.getMeasuredWidth();
    }

    private void setupOverflowMenu() {
        int height;
        ArrayList arrayList = new ArrayList();
        if (this.mSearchInOverflow) {
            SelectionToolbarOverflowAdapter.Action action = new SelectionToolbarOverflowAdapter.Action();
            action.name = this.mContext.getString(R.string.selection_web_search);
            action.packageName = null;
            action.className = "search";
            arrayList.add(action);
        }
        if (Build.VERSION.SDK_INT >= 23) {
            PackageManager packageManager = this.mContext.getPackageManager();
            for (ResolveInfo resolveInfo : packageManager.queryIntentActivities(new Intent().setAction("android.intent.action.PROCESS_TEXT").setType("text/plain"), 0)) {
                SelectionToolbarOverflowAdapter.Action action2 = new SelectionToolbarOverflowAdapter.Action();
                action2.name = resolveInfo.loadLabel(packageManager).toString();
                action2.packageName = resolveInfo.activityInfo.packageName;
                action2.className = resolveInfo.activityInfo.name;
                arrayList.add(action2);
            }
        }
        if (this.mShownUpwards) {
            height = this.mAnchorY;
        } else {
            height = ((ViewGroup) getParent()).getHeight() - this.mAnchorY;
        }
        this.mOverflowContainerView.setMaxHeight(height - Utils.dpToPx(this.mContext, 20));
        this.mOverflowButton.setVisibility(arrayList.size() <= 0 ? 8 : 0);
        this.mOverflowAdapter.setActions(arrayList);
        this.mOverflowAdapter.setTopToBottom(!this.mShownUpwards);
        this.mOverflowAdapter.notifyDataSetChanged();
    }

    @Override // android.view.View
    public boolean onTouchEvent(MotionEvent motionEvent) {
        return this.mIgnoreTouches || super.onTouchEvent(motionEvent);
    }

    @Override // android.view.ViewGroup
    public boolean onInterceptTouchEvent(MotionEvent motionEvent) {
        return this.mIgnoreTouches || super.onInterceptTouchEvent(motionEvent);
    }

    private void openOverflowMenu() {
        this.mOverflowContainerView.measure(0, 0);
        ConstrainedContainerView constrainedContainerView = this.mOverflowContainerView;
        transitionToView(constrainedContainerView, this.mNormalContainerView, constrainedContainerView.getMeasuredWidth(), this.mOverflowContainerView.getMeasuredHeight());
    }

    @Override // id.my.rgmtrv.lithium_alt.annotations.SelectionToolbarOverflowAdapter.Listener
    public void onOverflowBack() {
        View view = this.mNormalContainerView;
        view.measure(View.MeasureSpec.makeMeasureSpec(view.getWidth(), View.MeasureSpec.EXACTLY), 0);
        View view2 = this.mNormalContainerView;
        transitionToView(view2, this.mOverflowContainerView, view2.getWidth(), this.mNormalContainerView.getMeasuredHeight());
    }

    @Override // id.my.rgmtrv.lithium_alt.annotations.SelectionToolbarOverflowAdapter.Listener
    public void onActionClick(SelectionToolbarOverflowAdapter.Action action) {
        if (action.packageName == null) {
            if ("search".equals(action.className)) {
                onClick(this.mWebSearchButton);
            }
        } else {
            if (Build.VERSION.SDK_INT < 23) {
                return;
            }
            this.mContext.startActivity(new Intent().setAction("android.intent.action.PROCESS_TEXT").setType("text/plain").putExtra("android.intent.extra.PROCESS_TEXT_READONLY", true).putExtra("android.intent.extra.PROCESS_TEXT", this.mState.text).setClassName(action.packageName, action.className));
            postDelayed(new Runnable() { 
                @Override // java.lang.Runnable
                public final void run() {
                    lambda$onActionClick$10$SelectionToolbarView();
                }
            }, 300L);
        }
    }

    public  void lambda$onActionClick$10$SelectionToolbarView() {
        this.mListener.onDismiss();
    }

    public void onProStateChanged() {
        this.mColorsView.removeAllViews();
        buildColorsView();
    }

    public boolean isInNotesDialog() {
        return this.mInNotesDialog;
    }
}
