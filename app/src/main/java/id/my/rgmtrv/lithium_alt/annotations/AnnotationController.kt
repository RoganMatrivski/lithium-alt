package id.my.rgmtrv.lithium_alt.annotations

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import androidx.preference.PreferenceManager
import id.my.rgmtrv.lithium_alt.db.AnnotationsTable
import id.my.rgmtrv.lithium_alt.db.SyncBaseColumns
import id.my.rgmtrv.lithium_alt.sync.SyncUtils

class AnnotationController(
    private val mContext: Context,
    private val mDatabase: SQLiteDatabase,
    private val mContextBookId: Long
) : SelectionToolbarView.ToolbarListener {

    private var mBoundsRequestIdPool = 0
    private var mContextUrl: String? = null
    private var mIgnoreSelection = false
    private var mListener: AnnotationListener? = null
    private var mPendingBoundsRequestId = 0
    private var mRenderer: AnnotationRenderer? = null
    private var mSectionTitle: String? = null
    private var mSelectedAnnotationColor = 0
    private var mSelectedAnnotationId: Long = 0
    private var mSelectedAnnotationNotes: String? = null
    private var mSelectedAnnotationType = 0
    private var mSelectionColor = 0
    private var mSelectionNotes: String? = null
    private var mSelectionToolbarState: SelectionToolbarView.State? = null
    private var mSelectionToolbarView: SelectionToolbarView? = null
    private var mSelectionType = 0
    private var mState = STATE_NONE
    private val mScrollSettleRunnable = Runnable { onScrollSettled() }
    private val mHandler = Handler(Looper.getMainLooper())

    fun interface AnnotationListener {
        fun onAnnotationsChanged()
    }

    class FinalizeResult {
        @JvmField var hasNotes: Boolean = false
        @JvmField var id: Long = 0
        @JvmField var type: Int = 0
    }

    init {
        val defaultSharedPreferences = PreferenceManager.getDefaultSharedPreferences(mContext)
        mSelectionColor = defaultSharedPreferences.getInt(PREF_LAST_SELECTION_COLOR, 0)
        mSelectionType = defaultSharedPreferences.getInt(PREF_LAST_SELECTION_TYPE, 0)
        if (mSelectionColor == -1) {
            mSelectionColor = 16219260
            mSelectionType = 1
            defaultSharedPreferences.edit()
                .putInt(PREF_LAST_SELECTION_COLOR, mSelectionColor)
                .putInt(PREF_LAST_SELECTION_TYPE, mSelectionType)
                .apply()
        }
    }

    fun setContext(url: String?, renderer: AnnotationRenderer?) {
        cancel()
        mContextUrl = url
        mRenderer = renderer
    }

    fun setSectionTitle(sectionTitle: String?) {
        mSectionTitle = sectionTitle
    }

    fun setListener(listener: AnnotationListener?) {
        mListener = listener
    }

    fun setSelectionToolbarView(view: SelectionToolbarView) {
        mSelectionToolbarView = view
        view.setToolbarListener(this)
    }

    fun initRenderer() {
        restoreAnnotations()
        mRenderer?.setSelectionColor(mSelectionColor)
    }

    fun finalizeAnnotation(range: String?, text: String?, color: Int): FinalizeResult? {
        if (mIgnoreSelection) {
            return null
        }
        val result = FinalizeResult().apply {
            id = commitAnnotationToDatabase(mSelectionType, range, text, color, mSelectionNotes)
            type = mSelectionType
            hasNotes = mSelectionNotes != null
        }
        mHandler.post {
            mListener?.onAnnotationsChanged()
        }
        return result
    }

    private fun commitAnnotationToDatabase(type: Int, range: String?, text: String?, color: Int, note: String?): Long {
        val contentValues = ContentValues().apply {
            put("book_id", mContextBookId)
            put("url", mContextUrl)
            put(AnnotationsTable.COLUMN_RANGE, range)
            put(AnnotationsTable.COLUMN_TYPE, type)
            put(AnnotationsTable.COLUMN_TEXT, text)
            put("section_title", mSectionTitle)
            put(AnnotationsTable.COLUMN_COLOR, color)
            put(AnnotationsTable.COLUMN_NOTE, note)
            put("created_date", System.currentTimeMillis())
            put(SyncBaseColumns._SYNC_ID, SyncUtils.newSyncId())
        }
        return mDatabase.insert(AnnotationsTable.TABLE_NAME, null, contentValues)
    }

    private fun deleteAnnotationFromDatabase(id: Long) {
        SyncUtils.deleteAndMark(mDatabase, AnnotationsTable.TABLE_NAME, "_id=?", arrayOf(id.toString()))
    }

    private fun updateAnnotationInDatabase(id: Long, contentValues: ContentValues) {
        contentValues.put(AnnotationsTable.COLUMN_EDITED_DATE, System.currentTimeMillis())
        mDatabase.update(AnnotationsTable.TABLE_NAME, contentValues, "_id=?", arrayOf(id.toString()))
    }

    fun deleteAnnotation(id: Long) {
        val cursor = mDatabase.query(
            AnnotationsTable.TABLE_NAME,
            arrayOf("url"),
            "_id=?",
            arrayOf(id.toString()),
            null, null, null
        )
        if (!cursor.moveToFirst()) {
            cursor.close()
            return
        }
        val url = cursor.getString(0)
        cursor.close()
        deleteAnnotationFromDatabase(id)
        if (mRenderer != null && url == mContextUrl) {
            mRenderer?.deleteAnnotation(id)
        }
        mListener?.onAnnotationsChanged()
    }

    fun isBusy(): Boolean {
        return mState != STATE_NONE
    }

    fun restoreAnnotations() {
        val cursor = mDatabase.query(
            AnnotationsTable.TABLE_NAME,
            arrayOf("_id", AnnotationsTable.COLUMN_TYPE, AnnotationsTable.COLUMN_RANGE, AnnotationsTable.COLUMN_COLOR, AnnotationsTable.COLUMN_NOTE, AnnotationsTable.COLUMN_TEXT),
            "book_id=? AND url=?",
            arrayOf(mContextBookId.toString(), mContextUrl),
            null, null, null
        )
        while (cursor.moveToNext()) {
            mRenderer?.restoreAnnotation(
                cursor.getLong(0),
                cursor.getInt(1),
                cursor.getString(2),
                cursor.getInt(3),
                cursor.getString(4) != null,
                if (cursor.getString(5) == null) 1 else 0
            )
        }
        cursor.close()
    }

    fun selectAnnotation(id: Long, rect: Rect, text: String?) {
        if (mState == STATE_ANNOTATION_SELECTED && mSelectedAnnotationId == id) {
            return
        }
        val cursor = mDatabase.query(
            AnnotationsTable.TABLE_NAME,
            arrayOf(AnnotationsTable.COLUMN_TYPE, AnnotationsTable.COLUMN_COLOR, AnnotationsTable.COLUMN_NOTE),
            "_id=?",
            arrayOf(id.toString()),
            null, null, null
        )
        if (!cursor.moveToFirst()) {
            cursor.close()
            return
        }
        mState = STATE_ANNOTATION_SELECTED
        mSelectedAnnotationId = id
        mSelectedAnnotationType = cursor.getInt(0)
        mSelectedAnnotationColor = cursor.getInt(1)
        mSelectedAnnotationNotes = cursor.getString(2)
        cursor.close()
        if (mSelectionToolbarView != null) {
            val state = SelectionToolbarView.State().apply {
                stateType = SelectionToolbarView.State.TYPE_ANNOTATION
                annotationType = mSelectedAnnotationType
                this.text = text
                color = mSelectedAnnotationColor
                notes = mSelectedAnnotationNotes
            }
            showSelectionToolbar(state, rect)
        }
        mRenderer?.hideNoteMarkers()
    }

    fun deselectAnnotation() {
        mState = STATE_NONE
        mSelectionToolbarView?.hide()
        mRenderer?.showNoteMarkers()
    }

    fun isAnnotationSelected(): Boolean {
        return mState == STATE_ANNOTATION_SELECTED
    }

    fun deleteSelectedAnnotation() {
        mRenderer?.deleteAnnotation(mSelectedAnnotationId)
        deleteAnnotationFromDatabase(mSelectedAnnotationId)
        deselectAnnotation()
        mListener?.onAnnotationsChanged()
    }

    fun onSelectionCreated() {
        if (mState == STATE_TEXT_SELECTED) {
            return
        }
        mState = STATE_TEXT_SELECTED
        mSelectionNotes = null
        mIgnoreSelection = false
        mRenderer?.hideNoteMarkers()
    }

    fun onSelectionStarted() {
        mSelectionToolbarView?.hide()
    }

    fun onSelectionStopped(rect: Rect, text: String?) {
        if (mState != STATE_TEXT_SELECTED) {
            return
        }
        mPendingBoundsRequestId = 0
        mHandler.removeCallbacks(mScrollSettleRunnable)
        if (mSelectionToolbarView != null) {
            val state = SelectionToolbarView.State().apply {
                stateType = SelectionToolbarView.State.TYPE_TEXT_SELECTION
                annotationType = mSelectionType
                this.text = text
                color = mSelectionColor
                notes = mSelectionNotes
            }
            showSelectionToolbar(state, rect)
        }
    }

    fun onSelectionDestroyed() {
        if (mState != STATE_TEXT_SELECTED) {
            return
        }
        mState = STATE_NONE
        mPendingBoundsRequestId = 0
        mHandler.removeCallbacks(mScrollSettleRunnable)
        mSelectionToolbarView?.hide()
        mSelectionToolbarState = null
        mRenderer?.showNoteMarkers()
        PreferenceManager.getDefaultSharedPreferences(mContext).edit()
            .putInt(PREF_LAST_SELECTION_COLOR, mSelectionColor)
            .putInt(PREF_LAST_SELECTION_TYPE, mSelectionType)
            .apply()
    }

    private fun showSelectionToolbar(state: SelectionToolbarView.State?, rect: Rect) {
        if (state != null) {
            mSelectionToolbarState = state
        }
        mSelectionToolbarView?.show(state, rect)
    }

    fun cancelTextSelection() {
        if (mState != STATE_TEXT_SELECTED) {
            return
        }
        mRenderer?.clearSelection()
        onSelectionDestroyed()
    }

    fun cancel() {
        when (mState) {
            STATE_TEXT_SELECTED -> cancelTextSelection()
            STATE_ANNOTATION_SELECTED -> deselectAnnotation()
        }
    }


    fun cancelMaybe() {
        if (mSelectionToolbarView?.isInNotesDialog == true) {
            return
        }
        cancel()
    }

    fun notifyScroll() {
        if (mState == STATE_TEXT_SELECTED || mState == STATE_ANNOTATION_SELECTED) {
            mSelectionToolbarView?.hide()
            mHandler.removeCallbacks(mScrollSettleRunnable)
            mHandler.postDelayed(mScrollSettleRunnable, SCROLL_SETTLE_TIMEOUT)
        }
    }

    fun onScrollSettled() {
        if (mState == STATE_TEXT_SELECTED || mState == STATE_ANNOTATION_SELECTED) {
            val reqId = mBoundsRequestIdPool + 1
            mBoundsRequestIdPool = reqId
            mPendingBoundsRequestId = reqId
            mRenderer?.requestUpdatedBounds(reqId, if (mState == STATE_ANNOTATION_SELECTED) mSelectedAnnotationId else -1L)
        }
    }

    fun onBoundsUpdated(requestId: Int, rect: Rect) {
        if ((mState == STATE_TEXT_SELECTED || mState == STATE_ANNOTATION_SELECTED) &&
            requestId == mPendingBoundsRequestId && mPendingBoundsRequestId != 0
        ) {
            val state = mSelectionToolbarState
            if (mSelectionToolbarView != null && state != null) {
                showSelectionToolbar(state, rect)
            }
            mPendingBoundsRequestId = 0
        }
    }

    override fun onDismiss() {
        mIgnoreSelection = true
        cancel()
    }

    override fun onTypeSet(type: Int) {
        if (mState == STATE_TEXT_SELECTED) {
            mSelectionType = type
            return
        }
        if (mState != STATE_ANNOTATION_SELECTED) {
            return
        }
        mSelectedAnnotationType = type
        mRenderer?.updateAnnotation(mSelectedAnnotationId, type, mSelectedAnnotationColor, mSelectedAnnotationNotes != null)
        val contentValues = ContentValues().apply {
            put(AnnotationsTable.COLUMN_TYPE, type)
            put(AnnotationsTable.COLUMN_TYPE_TIMESTAMP, System.currentTimeMillis())
        }
        updateAnnotationInDatabase(mSelectedAnnotationId, contentValues)
    }

    override fun onColorPicked(color: Int) {
        if (mState == STATE_TEXT_SELECTED) {
            mSelectionColor = color
            mRenderer?.setSelectionColor(color)
            return
        }
        if (mState != STATE_ANNOTATION_SELECTED) {
            return
        }
        mSelectedAnnotationColor = color
        mRenderer?.updateAnnotation(mSelectedAnnotationId, mSelectedAnnotationType, color, mSelectedAnnotationNotes != null)
        val contentValues = ContentValues().apply {
            put(AnnotationsTable.COLUMN_COLOR, color)
            put(AnnotationsTable.COLUMN_COLOR_TIMESTAMP, System.currentTimeMillis())
        }
        updateAnnotationInDatabase(mSelectedAnnotationId, contentValues)
        mListener?.onAnnotationsChanged()
    }

    override fun onNotesUpdated(notes: String?) {
        if (mState == STATE_TEXT_SELECTED) {
            mSelectionNotes = notes
            return
        }
        if (mState != STATE_ANNOTATION_SELECTED) {
            return
        }
        mSelectedAnnotationNotes = notes
        mRenderer?.updateAnnotation(mSelectedAnnotationId, mSelectedAnnotationType, mSelectedAnnotationColor, notes != null)
        val contentValues = ContentValues().apply {
            put(AnnotationsTable.COLUMN_NOTE, notes)
            put(AnnotationsTable.COLUMN_NOTE_TIMESTAMP, System.currentTimeMillis())
        }
        updateAnnotationInDatabase(mSelectedAnnotationId, contentValues)
        mListener?.onAnnotationsChanged()
    }

    override fun onAnnotationDelete() {
        deleteSelectedAnnotation()
    }

    fun shouldInsertAnnotation(): Boolean {
        return !mIgnoreSelection
    }

    fun upgradeAnnotation19(id: Long, text: String?) {
        val contentValues = ContentValues().apply {
            put(AnnotationsTable.COLUMN_TEXT, text)
        }
        mDatabase.update(AnnotationsTable.TABLE_NAME, contentValues, "_id=?", arrayOf(id.toString()))
        mListener?.onAnnotationsChanged()
    }

    companion object {
        private const val PREF_LAST_SELECTION_COLOR = "last_selection_color"
        private const val PREF_LAST_SELECTION_TYPE = "last_selection_type"
        const val RESTORE_FLAG_UPGRADE_19 = 1
        private const val SCROLL_SETTLE_TIMEOUT = 300L
        private const val STATE_ANNOTATION_SELECTED = 2
        private const val STATE_NONE = 0
        private const val STATE_TEXT_SELECTED = 1
        private const val TAG = "AnnotationController"
        const val TYPE_HIGHLIGHT = 0
        const val TYPE_UNDERLINE = 1
    }
}
