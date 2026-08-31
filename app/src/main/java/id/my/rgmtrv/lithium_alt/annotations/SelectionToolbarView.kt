package id.my.rgmtrv.lithium_alt.annotations

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.Interpolator
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.view.ViewCompat
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.api.client.http.HttpStatusCodes
import id.my.rgmtrv.lithium_alt.R
import id.my.rgmtrv.lithium_alt.model.ProManager
import id.my.rgmtrv.lithium_alt.util.Utils
import id.my.rgmtrv.lithium_alt.widget.ConstrainedContainerView
import java.util.ArrayList
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

class SelectionToolbarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : CardView(context, attrs, defStyleAttr), View.OnClickListener, SelectionToolbarOverflowAdapter.Listener {

    private var mAnchorY = 0
    private val mAnnotationMargin: Int
    private val mColorClickListener: View.OnClickListener
    private val mColorsView: ViewGroup
    private val mContainerView: View
    private val mContext: Context = context
    private val mFastOutSlowInInterpolator: Interpolator
    private var mHeightAnimator: ValueAnimator? = null
    private var mIgnoreTouches = false
    private var mInNotesDialog = false
    private var mListener: ToolbarListener? = null
    private val mMarginAboveSelection: Int
    private val mMarginBelowSelection: Int
    private val mNormalContainerView: View
    private val mNotesContainerView: View
    private val mNotesView: TextView
    private val mOverflowAdapter: SelectionToolbarOverflowAdapter
    private val mOverflowButton: ImageButton
    private val mOverflowContainerView: ConstrainedContainerView
    private val mScreenMargin: Int
    private var mSearchInOverflow = false
    private var mShownUpwards = false
    private var mState: State? = null
    private val mUnderlineButton: ImageButton
    private var mVisible = false
    private val mWebSearchButton: Button
    private var mWidthAnimator: ValueAnimator? = null

    class State {
        @JvmField var annotationType: Int = 0
        @JvmField var color: Int = 0
        @JvmField var notes: String? = null
        @JvmField var stateType: Int = 0
        @JvmField var text: String? = null

        companion object {
            const val TYPE_ANNOTATION = 1
            const val TYPE_TEXT_SELECTION = 0
        }
    }

    interface ToolbarListener {
        fun onAnnotationDelete()
        fun onColorPicked(color: Int)
        fun onDismiss()
        fun onNotesUpdated(notes: String?)
        fun onTypeSet(type: Int)
    }

    init {
        mColorClickListener = View.OnClickListener { view ->
            val color = (view.findViewById<View>(R.id.image).tag as Int)
            onColorClick(color)
        }
        LayoutInflater.from(context).inflate(R.layout.selection_toolbar, this)
        val resources = resources
        mScreenMargin = resources.getDimensionPixelOffset(R.dimen.selection_toolbar_screen_margin)
        mMarginAboveSelection = resources.getDimensionPixelOffset(R.dimen.selection_toolbar_selection_margin_above)
        mMarginBelowSelection = resources.getDimensionPixelOffset(R.dimen.selection_toolbar_selection_margin_below)
        mAnnotationMargin = resources.getDimensionPixelOffset(R.dimen.selection_toolbar_annotation_margin)
        radius = Utils.dpToPx(context, 4).toFloat()

        findViewById<View>(R.id.copy).setOnClickListener(this)
        findViewById<View>(R.id.share).setOnClickListener(this)
        mWebSearchButton = findViewById<Button>(R.id.web_search).apply { setOnClickListener(this@SelectionToolbarView) }
        mOverflowButton = findViewById<ImageButton>(R.id.overflow).apply { setOnClickListener(this@SelectionToolbarView) }

        val recyclerView = findViewById<RecyclerView>(R.id.overflow_actions)
        mOverflowAdapter = SelectionToolbarOverflowAdapter(mContext, this)
        recyclerView.adapter = mOverflowAdapter
        recyclerView.layoutManager = LinearLayoutManager(mContext, RecyclerView.VERTICAL, false)

        mContainerView = findViewById(R.id.container)
        mNormalContainerView = findViewById(R.id.normal_container)
        mOverflowContainerView = findViewById(R.id.overflow_container)
        mColorsView = findViewById(R.id.colors)
        buildColorsView()

        mUnderlineButton = findViewById<ImageButton>(R.id.underline).apply {
            val d = drawable
            if (d != null) {
                setImageDrawable(DrawableCompat.wrap(d))
            }
            setOnClickListener(this@SelectionToolbarView)
        }

        mNotesContainerView = findViewById(R.id.notes_container)
        mNotesView = findViewById<TextView>(R.id.notes).apply {
            setOnClickListener { startNotesDialog() }
        }
        mFastOutSlowInInterpolator = FastOutSlowInInterpolator()
    }

    fun setToolbarListener(toolbarListener: ToolbarListener?) {
        this.mListener = toolbarListener
    }

    private fun buildColorsView() {
        val layoutInflater = LayoutInflater.from(mContext)
        addColorView(layoutInflater, 0)
        val colors = if (ProManager.isUnlocked(mContext)) AnnotationColors.PRO_COLORS else AnnotationColors.FREE_COLORS
        for (c in colors) {
            addColorView(layoutInflater, c)
        }
    }

    private fun addColorView(layoutInflater: LayoutInflater, color: Int) {
        val view = layoutInflater.inflate(R.layout.selection_toolbar_color_button, mColorsView, false)
        val imageView = view.findViewById<ImageView>(R.id.image)
        if (color == 0) {
            imageView.setImageResource(R.drawable.annotation_color_none)
        } else {
            imageView.setImageDrawable(getCircularColorDrawable(color))
        }
        imageView.tag = color
        view.setOnClickListener(mColorClickListener)
        mColorsView.addView(view)
    }

    private fun updateColorsView() {
        val state = mState ?: return
        val noneDrawable = ContextCompat.getDrawable(mContext, R.drawable.annotation_color_none)
        val removeDrawableRaw = ContextCompat.getDrawable(mContext, R.drawable.ic_annotation_remove)
        val removeDrawable = if (removeDrawableRaw != null) DrawableCompat.wrap(removeDrawableRaw) else null
        if (removeDrawable != null) {
            DrawableCompat.setTint(removeDrawable, ContextCompat.getColor(mContext, R.color.annotation_remove_color))
        }
        for (i in 0 until mColorsView.childCount) {
            val imageView = mColorsView.getChildAt(i).findViewById<ImageView>(R.id.image)
            val tagColor = imageView.tag as Int
            if (tagColor == 0) {
                imageView.setImageDrawable(if (state.stateType == State.TYPE_TEXT_SELECTION) noneDrawable else removeDrawable)
            }
            imageView.isActivated = (tagColor == state.color)
        }
    }

    private fun updateUnderlineView() {
        val state = mState ?: return
        mUnderlineButton.isActivated = (state.annotationType == 1)
    }

    private fun getCircularColorDrawable(color: Int): Drawable {
        val c = color or -16777216
        val drawable = (ContextCompat.getDrawable(mContext, R.drawable.annotation_color)!!.mutate()) as GradientDrawable
        drawable.setColor(c)
        drawable.setStroke(Utils.dpToPx(mContext, 1), ColorUtils.compositeColors(ContextCompat.getColor(mContext, R.color.color_circle_stroke_overlay), c))
        return drawable
    }

    fun show(state: State?, rect: Rect) {
        val parent = parent as? View ?: return
        val parentRect = Rect(0, 0, parent.width, parent.height)
        val intersectRect = Rect()
        if (intersectRect.setIntersect(rect, parentRect)) {
            if (state != null) {
                mState = state
                updateColorsView()
                updateNotesView()
                updateUnderlineView()
            }
            mNotesContainerView.visibility = if (mState?.color != 0) View.VISIBLE else View.GONE
            resetAnimations()
            calculateAndApplyPosition(intersectRect)
            moveActionsToOverflowMaybe()
            setupOverflowMenu()
            visibility = View.VISIBLE
            alpha = 0f
            animate().cancel()
            animate().alpha(1.0f).setDuration(150L)
            mVisible = true
        }
    }

    private fun calculateAndApplyPosition(rect: Rect) {
        val parent = parent as View
        val parentWidth = parent.width
        val parentHeight = parent.height
        var centerX = rect.centerX()
        measure(View.MeasureSpec.makeMeasureSpec(parentWidth - (mScreenMargin * 2), View.MeasureSpec.AT_MOST), 0)
        val halfMeasuredWidth = measuredWidth / 2
        if (centerX - halfMeasuredWidth < mScreenMargin) {
            centerX = halfMeasuredWidth + mScreenMargin
        }
        if (centerX + halfMeasuredWidth > parentWidth - mScreenMargin) {
            centerX = (parentWidth - mScreenMargin) - halfMeasuredWidth
        }
        val top = rect.top
        val bottomSpace = parentHeight - rect.bottom
        val centerY: Int
        val alignBottom: Boolean
        if (rect.height() > parentHeight / 2) {
            centerY = rect.centerY()
            alignBottom = true
        } else if (bottomSpace > top) {
            centerY = rect.bottom + (if (mState?.stateType == State.TYPE_ANNOTATION) mAnnotationMargin else mMarginBelowSelection)
            alignBottom = false
        } else {
            centerY = rect.top - (if (mState?.stateType == State.TYPE_ANNOTATION) mAnnotationMargin else mMarginAboveSelection)
            alignBottom = true
        }
        mAnchorY = centerY
        val layoutParams = layoutParams as RelativeLayout.LayoutParams
        layoutParams.leftMargin = (centerX - halfMeasuredWidth) - mScreenMargin
        if (alignBottom) {
            layoutParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
            layoutParams.topMargin = 0
            layoutParams.bottomMargin = (parentHeight - centerY) - mScreenMargin
            mShownUpwards = true
        } else {
            layoutParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, 0)
            layoutParams.topMargin = centerY - mScreenMargin
            layoutParams.bottomMargin = 0
            mShownUpwards = false
        }
        this.layoutParams = layoutParams
    }

    fun hide() {
        if (mVisible) {
            animate().cancel()
            animate().alpha(0f).setDuration(100L).withEndAction {
                visibility = View.INVISIBLE
                mNotesContainerView.visibility = View.GONE
            }
            mVisible = false
        }
    }

    private fun startNotesDialog() {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_notes_edit, null)
        val editText = view.findViewById<EditText>(R.id.notes)
        editText.setText(mState?.notes)
        val dialog = AlertDialog.Builder(context)
            .setView(view)
            .setNegativeButton(R.string.selection_notes_dialog_cancel, null)
            .setPositiveButton(R.string.selection_notes_dialog_save) { _, _ ->
                updateNotes(editText.text.toString())
            }
            .setOnCancelListener {
                updateNotes(editText.text.toString())
            }
            .setOnDismissListener {
                mInNotesDialog = false
            }
            .create()

        if (mState?.notes == null) {
            view.findViewById<View>(R.id.focus_catcher).visibility = View.GONE
            editText.requestFocus()
            dialog.window?.setSoftInputMode(4)
        }
        dialog.show()
        mInNotesDialog = true
    }

    private fun updateNotes(notes: String?) {
        var cleanNotes = notes
        if (cleanNotes != null && cleanNotes.trim().isEmpty()) {
            cleanNotes = null
        }
        mState?.notes = cleanNotes
        updateNotesView()
        mListener?.onNotesUpdated(cleanNotes)
    }

    private fun updateNotesView() {
        val state = mState ?: return
        mNotesView.text = if (state.notes != null) state.notes else resources.getString(R.string.selection_notes_none)
        val color = if (state.notes != null) {
            val typedArray = mContext.theme.obtainStyledAttributes(intArrayOf(android.R.attr.textColorPrimary))
            val c = typedArray.getColor(0, -1)
            typedArray.recycle()
            c
        } else {
            ContextCompat.getColor(mContext, R.color.selection_notes_none_color)
        }
        mNotesView.setTextColor(color)
    }

    override fun onClick(view: View) {
        val id = view.id
        val state = mState
        if (id == R.id.copy) {
            val clipboard = mContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("text", state?.text))
        } else if (id == R.id.overflow) {
            openOverflowMenu()
            return
        } else if (id == R.id.share) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                putExtra(Intent.EXTRA_TEXT, state?.text)
                type = "text/plain"
            }
            if (intent.resolveActivity(mContext.packageManager) != null) {
                mContext.startActivity(Intent.createChooser(intent, mContext.getString(R.string.selection_share_dialog)))
            }
        } else if (id == R.id.underline) {
            if (state != null) {
                state.annotationType = if (state.annotationType != 1) 1 else 0
                mListener?.onTypeSet(state.annotationType)
                updateUnderlineView()
                if (state.stateType == State.TYPE_TEXT_SELECTION) {
                    val prefs = PreferenceManager.getDefaultSharedPreferences(mContext)
                    if (!prefs.getBoolean("underline_notice_shown", false)) {
                        prefs.edit().putBoolean("underline_notice_shown", true).apply()
                        Toast.makeText(mContext, R.string.underline_notice, Toast.LENGTH_SHORT).show()
                        return
                    }
                }
            }
            return
        } else if (id == R.id.web_search) {
            val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra("query", state?.text)
            }
            if (intent.resolveActivity(mContext.packageManager) != null) {
                mContext.startActivity(intent)
            } else {
                Toast.makeText(mContext, R.string.selection_web_search_failed, Toast.LENGTH_SHORT).show()
            }
        }
        mListener?.onDismiss()
    }

    private fun onColorClick(color: Int) {
        val state = mState ?: return
        if (color == 0 && state.stateType == State.TYPE_ANNOTATION) {
            mListener?.onAnnotationDelete()
            return
        }
        if (state.color == 0 && color != 0) {
            animateShowView(mNotesContainerView)
        } else if (state.color != 0 && color == 0) {
            animateHideView(mNotesContainerView)
        }
        state.color = color
        updateColorsView()
        mListener?.onColorPicked(color)
    }

    private fun animateShowView(view: View) {
        val isVisible = view.visibility == View.VISIBLE
        var alphaVal = view.alpha
        mHeightAnimator?.cancel()

        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.AT_MOST), 0)
        val currentHeight = mContainerView.height
        val targetHeight = mNormalContainerView.height + (if (isVisible) 0 else view.measuredHeight)

        val normalParams = mNormalContainerView.layoutParams
        normalParams.height = targetHeight
        mNormalContainerView.layoutParams = normalParams

        val containerParams = mContainerView.layoutParams
        val animator = ValueAnimator.ofInt(currentHeight, targetHeight)
        mHeightAnimator = animator
        animator.addUpdateListener { va ->
            containerParams.height = (va.animatedValue as Int)
            mContainerView.layoutParams = containerParams
        }
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                containerParams.height = -2
                mContainerView.layoutParams = containerParams
                normalParams.height = -2
                mNormalContainerView.layoutParams = normalParams
            }
        })
        val duration = if ((targetHeight - currentHeight) / resources.displayMetrics.density > 75.0) 325L else ItemTouchHelper.Callback.DEFAULT_SWIPE_ANIMATION_DURATION.toLong()
        animator.duration = duration
        animator.interpolator = mFastOutSlowInInterpolator
        animator.start()

        view.visibility = View.VISIBLE
        if (!isVisible) {
            alphaVal = 0f
        }
        view.alpha = alphaVal
        view.animate().alpha(1.0f).setDuration(150L)
    }

    private fun animateHideView(view: View) {
        mHeightAnimator?.cancel()
        val currentHeight = mContainerView.height
        val targetHeight = mNormalContainerView.height - view.height

        val normalParams = mNormalContainerView.layoutParams
        normalParams.height = mNormalContainerView.height
        mNormalContainerView.layoutParams = normalParams

        val containerParams = mContainerView.layoutParams
        val animator = ValueAnimator.ofInt(currentHeight, targetHeight)
        mHeightAnimator = animator
        animator.addUpdateListener { va ->
            containerParams.height = (va.animatedValue as Int)
            mContainerView.layoutParams = containerParams
        }
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                containerParams.height = -2
                mContainerView.layoutParams = containerParams
                normalParams.height = -2
                mNormalContainerView.layoutParams = normalParams
                view.visibility = View.GONE
                view.alpha = 1.0f
            }
        })
        animator.duration = if ((currentHeight - targetHeight).toFloat() / resources.displayMetrics.density > 75.0) 275L else 200L
        animator.interpolator = mFastOutSlowInInterpolator
        animator.start()
        view.animate().alpha(0f).setDuration(150L)
    }

    private fun transitionToView(targetView: View, sourceView: View, targetWidth: Int, targetHeight: Int) {
        val containerParams = mContainerView.layoutParams
        val currentWidth = mContainerView.width
        val currentHeight = mContainerView.height
        val rightEdgeX = x + currentWidth
        val diffW = abs(targetWidth - currentWidth)
        val diffH = abs(targetHeight - currentHeight)
        val dist = sqrt((diffW * diffW + diffH * diffH).toDouble())
        val dpDist = dist / resources.displayMetrics.density
        val animDuration = if (dpDist < 150.0) {
            max(200, 0).toLong()
        } else {
            (if (dpDist > 300.0) HttpStatusCodes.STATUS_CODE_MULTIPLE_CHOICES else ItemTouchHelper.Callback.DEFAULT_SWIPE_ANIMATION_DURATION).toLong()
        }

        val widthAnim = ValueAnimator.ofInt(currentWidth, targetWidth)
        mWidthAnimator = widthAnim
        widthAnim.addUpdateListener { va ->
            containerParams.width = (va.animatedValue as Int)
            mContainerView.layoutParams = containerParams
            x = rightEdgeX - containerParams.width
            targetView.translationX = (containerParams.width - targetWidth).toFloat()
            sourceView.translationX = (containerParams.width - currentWidth).toFloat()
        }
        widthAnim.duration = animDuration
        widthAnim.start()

        val heightAnim = ValueAnimator.ofInt(currentHeight, targetHeight)
        mHeightAnimator = heightAnim
        heightAnim.addUpdateListener { va ->
            containerParams.height = (va.animatedValue as Int)
            mContainerView.layoutParams = containerParams
            if (mShownUpwards) {
                targetView.translationY = (containerParams.height - targetHeight).toFloat()
                sourceView.translationY = (containerParams.height - currentHeight).toFloat()
            }
        }
        heightAnim.duration = animDuration
        heightAnim.start()

        sourceView.translationX = 0f
        sourceView.translationY = 0f
        targetView.translationX = 0f
        targetView.translationY = 0f
        targetView.alpha = 0f
        targetView.animate().alpha(1.0f).setDuration(150L).setListener(null)
        targetView.visibility = View.VISIBLE

        val sourceParams = sourceView.layoutParams
        sourceParams.width = currentWidth
        sourceParams.height = currentHeight
        sourceView.layoutParams = sourceParams

        val targetParams = targetView.layoutParams
        targetParams.width = targetWidth
        targetParams.height = targetHeight
        targetView.layoutParams = targetParams

        mIgnoreTouches = true
        sourceView.animate().alpha(0f).setDuration(150L)
        heightAnim.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                sourceView.visibility = View.GONE
                sourceParams.width = -2
                sourceParams.height = -2
                sourceView.layoutParams = sourceParams
                targetParams.width = -2
                targetParams.height = -2
                targetView.layoutParams = targetParams
                containerParams.width = -2
                containerParams.height = -2
                mContainerView.layoutParams = containerParams
                mIgnoreTouches = false
            }
        })
    }

    private fun resetAnimations() {
        mWidthAnimator?.cancel()
        mHeightAnimator?.cancel()
        mNormalContainerView.animate().cancel()
        mOverflowContainerView.animate().cancel()
        mNormalContainerView.visibility = View.VISIBLE
        mNormalContainerView.alpha = 1.0f
        mNormalContainerView.translationX = 0f
        mNormalContainerView.translationY = 0f
        mOverflowContainerView.visibility = View.GONE
        translationX = 0f

        (mNormalContainerView.layoutParams as FrameLayout.LayoutParams).apply {
            width = -2
            height = -2
            mNormalContainerView.layoutParams = this
        }
        (mOverflowContainerView.layoutParams as FrameLayout.LayoutParams).apply {
            width = -2
            height = -2
            mOverflowContainerView.layoutParams = this
        }
        (mContainerView.layoutParams as FrameLayout.LayoutParams).apply {
            width = -2
            height = -2
            mContainerView.layoutParams = this
        }
    }

    private fun moveActionsToOverflowMaybe() {
        val copyView = findViewById<View>(R.id.copy)
        val shareView = findViewById<View>(R.id.share)
        val searchView = findViewById<View>(R.id.web_search)
        val parent = copyView.parent as View
        if (measureViewWidth(copyView) + measureViewWidth(shareView) + measureViewWidth(searchView) + mOverflowButton.width > parent.width) {
            searchView.visibility = View.GONE
            mSearchInOverflow = true
        } else {
            searchView.visibility = View.VISIBLE
            mSearchInOverflow = false
        }
    }

    private fun measureViewWidth(view: View): Int {
        view.measure(0, 0)
        return view.measuredWidth
    }

    private fun setupOverflowMenu() {
        val actions = ArrayList<SelectionToolbarOverflowAdapter.Action>()
        if (mSearchInOverflow) {
            actions.add(SelectionToolbarOverflowAdapter.Action().apply {
                name = mContext.getString(R.string.selection_web_search)
                packageName = null
                className = "search"
            })
        }
        if (Build.VERSION.SDK_INT >= 23) {
            val pm = mContext.packageManager
            val activities = pm.queryIntentActivities(Intent().setAction(Intent.ACTION_PROCESS_TEXT).setType("text/plain"), 0)
            for (resolveInfo in activities) {
                actions.add(SelectionToolbarOverflowAdapter.Action().apply {
                    name = resolveInfo.loadLabel(pm).toString()
                    packageName = resolveInfo.activityInfo.packageName
                    className = resolveInfo.activityInfo.name
                })
            }
        }
        val maxHeight = if (mShownUpwards) mAnchorY else ((parent as ViewGroup).height - mAnchorY)
        mOverflowContainerView.setMaxHeight(maxHeight - Utils.dpToPx(mContext, 20))
        mOverflowButton.visibility = if (actions.isEmpty()) View.GONE else View.VISIBLE
        mOverflowAdapter.setActions(actions)
        mOverflowAdapter.setTopToBottom(!mShownUpwards)
        mOverflowAdapter.notifyDataSetChanged()
    }

    override fun onTouchEvent(motionEvent: MotionEvent): Boolean {
        return mIgnoreTouches || super.onTouchEvent(motionEvent)
    }

    override fun onInterceptTouchEvent(motionEvent: MotionEvent): Boolean {
        return mIgnoreTouches || super.onInterceptTouchEvent(motionEvent)
    }

    private fun openOverflowMenu() {
        mOverflowContainerView.measure(0, 0)
        transitionToView(mOverflowContainerView, mNormalContainerView, mOverflowContainerView.measuredWidth, mOverflowContainerView.measuredHeight)
    }

    override fun onOverflowBack() {
        mNormalContainerView.measure(View.MeasureSpec.makeMeasureSpec(mNormalContainerView.width, View.MeasureSpec.EXACTLY), 0)
        transitionToView(mNormalContainerView, mOverflowContainerView, mNormalContainerView.width, mNormalContainerView.measuredHeight)
    }

    override fun onActionClick(action: SelectionToolbarOverflowAdapter.Action) {
        if (action.packageName == null) {
            if ("search" == action.className) {
                onClick(mWebSearchButton)
            }
        } else {
            if (Build.VERSION.SDK_INT < 23) {
                return
            }
            val intent = Intent().apply {
                setAction(Intent.ACTION_PROCESS_TEXT)
                type = "text/plain"
                putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true)
                putExtra(Intent.EXTRA_PROCESS_TEXT, mState?.text)
                setClassName(action.packageName!!, action.className!!)
            }
            mContext.startActivity(intent)
            postDelayed({ mListener?.onDismiss() }, 300L)
        }
    }

    fun onProStateChanged() {
        mColorsView.removeAllViews()
        buildColorsView()
    }

    val isInNotesDialog: Boolean
        get() = mInNotesDialog

    companion object {
        private const val TAG = "SelectionToolbarView"
    }
}
