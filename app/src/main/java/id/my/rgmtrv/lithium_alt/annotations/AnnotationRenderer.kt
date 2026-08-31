package id.my.rgmtrv.lithium_alt.annotations

abstract class AnnotationRenderer {
    abstract fun clearSelection()
    abstract fun deleteAnnotation(id: Long)
    abstract fun hideNoteMarkers()
    abstract fun requestUpdatedBounds(requestId: Int, annotationId: Long)
    abstract fun restoreAnnotation(id: Long, type: Int, range: String, color: Int, hasNote: Boolean, upgradeFlag: Int)
    abstract fun setSelectionColor(color: Int)
    abstract fun showNoteMarkers()
    abstract fun updateAnnotation(id: Long, type: Int, color: Int, hasNote: Boolean)
}
