package id.my.rgmtrv.lithium_alt.book

interface SearchProvider {
    fun interface Callbacks {
        fun onSearchFinished(list: List<SearchResult>)
    }

    fun cancelSearch()
    fun startSearch(query: String, callbacks: Callbacks)

    companion object {
        const val MAXIMUM_RESULTS = 5000
    }
}
