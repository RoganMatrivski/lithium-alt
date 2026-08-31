package id.my.rgmtrv.lithium_alt.book

class SearchResult {
    @JvmField var position: String? = null
    @JvmField var snippet: String? = null
    @JvmField var snippetIndexEnd: Int = 0
    @JvmField var snippetIndexStart: Int = 0
    @JvmField var type: Int = 0

    companion object {
        const val TYPE_NORMAL = 0
        const val TYPE_TOC_ENTRY = 1
    }
}
