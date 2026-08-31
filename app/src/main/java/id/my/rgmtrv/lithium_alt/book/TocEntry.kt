package id.my.rgmtrv.lithium_alt.book

class TocEntry {
    @JvmField var children: MutableList<TocEntry>? = null
    @JvmField var depth: Int = 0
    @JvmField var parent: TocEntry? = null
    @JvmField var path: String? = null
    @JvmField var title: String? = null
    @JvmField var url: String? = null

    override fun toString(): String {
        return title ?: ""
    }
}
