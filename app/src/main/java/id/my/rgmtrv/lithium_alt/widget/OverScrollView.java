package id.my.rgmtrv.lithium_alt.widget;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import id.my.rgmtrv.lithium_alt.util.Utils;

public class OverScrollView extends FrameLayout {
    private int mActionThreshold;
    private Delegate mDelegate;
    private int mDownX;
    private int mDownY;
    private boolean mMovingVertically;
    private ValueAnimator mOverScrollPullAnimation;
    private boolean mOverScrolling;
    private int mPullX;
    private boolean mReversed;
    private boolean mTouchCancelled;
    private int mTouchOffset;
    private int mTouchSlop;
    private boolean mTouchSlopped;
    private boolean mTransition;
    private boolean mVerticalRestricted;

    public interface Delegate {
        boolean canOverScroll(int i);

        void onOverScroll(int i);
    }

    public OverScrollView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        this.mTouchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        this.mActionThreshold = Utils.dpToPx(context, 50);
        ValueAnimator valueAnimator = new ValueAnimator();
        this.mOverScrollPullAnimation = valueAnimator;
        valueAnimator.setDuration(300L);
        this.mOverScrollPullAnimation.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { 
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public final void onAnimationUpdate(ValueAnimator valueAnimator2) {
                lambda$new$0$OverScrollView(valueAnimator2);
            }
        });
    }

    public  void lambda$new$0$OverScrollView(ValueAnimator valueAnimator) {
        this.mPullX = ((Integer) valueAnimator.getAnimatedValue()).intValue();
        invalidate();
    }

    public void setDelegate(Delegate delegate) {
        this.mDelegate = delegate;
    }

    public void setReversed(boolean z) {
        this.mReversed = z;
    }

    public void setVerticalRestricted(boolean z) {
        this.mVerticalRestricted = z;
    }

    private View getChild() {
        return getChildAt(0);
    }

    private boolean isChildReadyForOverScroll(int i) {
        View child = getChild();
        if (!(child instanceof ViewGroup)) {
            return true;
        }
        do {
            ViewGroup viewGroup = (ViewGroup) child;
            if (viewGroup == null) {
                return true;
            }
            if (viewGroup.canScrollHorizontally(i)) {
                return false;
            }
            child = viewGroup.getChildAt(0);
        } while (child instanceof ViewGroup);
        return true;
    }

    @Override // android.view.ViewGroup
    public boolean onInterceptTouchEvent(MotionEvent motionEvent) {
        if (this.mTransition) {
            return false;
        }
        int action = motionEvent.getAction();
        if (action == 0) {
            this.mDownX = (int) motionEvent.getX();
            this.mDownY = (int) motionEvent.getY();
            this.mOverScrolling = false;
            this.mTouchSlopped = false;
            this.mTouchCancelled = false;
            this.mMovingVertically = false;
        } else if (action == 2 && handleMoveEvent(motionEvent)) {
            return true;
        }
        return false;
    }

    
    
    
    
    
    
    
    
    
    
    @Override // android.view.View
    public boolean onTouchEvent(MotionEvent motionEvent) {
        if (this.mTransition) {
            return false;
        }
        int action = motionEvent.getAction();
        if (action == 2) {
            if (handleMoveEvent(motionEvent)) {
                return true;
            }
        } else if (action == 1 || action == 3) {
            if (this.mOverScrolling) {
                int i = this.mPullX;
                int i2 = this.mActionThreshold;
                int i4;
                if (i < -i2) {
                    i4 = -1;
                } else if (i > i2) {
                    i4 = 1;
                } else {
                    i4 = 0;
                }
                if (i4 != 0) {
                    final int direction = this.mReversed ? (i4 > 0 ? -1 : 1) : i4;
                    this.mOverScrollPullAnimation.addListener(new AnimatorListenerAdapter() { 
                        @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
                        public void onAnimationEnd(Animator animator) {
                            OverScrollView.this.mOverScrollPullAnimation.removeAllListeners();
                            OverScrollView.this.mPullX = 0;
                            OverScrollView.this.mTransition = false;
                            OverScrollView.this.invalidate();
                            OverScrollView.this.mDelegate.onOverScroll(direction);
                        }
                    });
                    this.mTransition = true;
                }
                this.mOverScrollPullAnimation.setIntValues(this.mPullX, getWidth() * i4);
                this.mOverScrollPullAnimation.start();
                return true;
            }
        }
        return false;
    }

    public void cancel() {
        if (this.mTransition) {
            this.mOverScrollPullAnimation.removeAllListeners();
            this.mOverScrollPullAnimation.cancel();
            this.mTransition = false;
        }
        this.mOverScrolling = false;
        this.mPullX = 0;
        this.mTouchCancelled = true;
        invalidate();
    }

    public void doOverScroll(int i) {
        if ((i == 1 || i == -1) && !this.mTransition) {
            final int direction = this.mReversed ? (i > 0 ? -1 : 1) : i;
            this.mOverScrollPullAnimation.addListener(new AnimatorListenerAdapter() { 
                @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
                public void onAnimationEnd(Animator animator) {
                    OverScrollView.this.mOverScrollPullAnimation.removeAllListeners();
                    OverScrollView.this.mPullX = 0;
                    OverScrollView.this.mTransition = false;
                    OverScrollView.this.invalidate();
                    OverScrollView.this.mDelegate.onOverScroll(direction);
                }
            });
            this.mOverScrollPullAnimation.setIntValues(0, getWidth() * i);
            this.mOverScrollPullAnimation.start();
            this.mTransition = true;
        }
    }

    
    
    private boolean handleMoveEvent(MotionEvent motionEvent) {
        boolean z;
        boolean z2;
        int i = 0;
        if (this.mTouchCancelled) {
            return false;
        }
        int x = ((int) motionEvent.getX()) - this.mDownX;
        int y = ((int) motionEvent.getY()) - this.mDownY;
        if (!this.mTouchSlopped) {
            if (!this.mMovingVertically && Math.abs(y) > Math.abs(x)) {
                this.mMovingVertically = true;
            }
            boolean z3 = !this.mMovingVertically && Math.abs(x) > Math.abs(y) * 2;
            if ((this.mVerticalRestricted && !z3) || Math.abs(x) <= this.mTouchSlop) {
                return false;
            }
            this.mTouchOffset = -x;
            this.mTouchSlopped = true;
        }
        int i2 = x + this.mTouchOffset;
        if (isChildReadyForOverScroll(-1)) {
            if (this.mDelegate.canOverScroll(this.mReversed ? 1 : -1)) {
                z = true;
            } else {
                z = false;
            }
        } else {
            z = false;
        }
        if (isChildReadyForOverScroll(1)) {
            if (this.mDelegate.canOverScroll(this.mReversed ? -1 : 1)) {
                z2 = true;
            } else {
                z2 = false;
            }
        } else {
            z2 = false;
        }
        if ((i2 > 0 && z) || (i2 < 0 && z2)) {
            i = -i2;
            this.mOverScrolling = true;
        }
        if (i != this.mPullX) {
            this.mPullX = i;
            invalidate();
        }
        return this.mOverScrolling;
    }

    @Override // android.view.ViewGroup
    protected boolean drawChild(Canvas canvas, View view, long j) {
        canvas.save();
        canvas.translate(-this.mPullX, 0.0f);
        boolean zDrawChild = super.drawChild(canvas, view, j);
        canvas.restore();
        return zDrawChild;
    }
}
