package id.my.rgmtrv.lithium_alt.book;

import java.util.List;

public interface SearchProvider {
    public static final int MAXIMUM_RESULTS = 5000;

    public interface Callbacks {
        void onSearchFinished(List<SearchResult> list);
    }

    void cancelSearch();

    void startSearch(String str, Callbacks callbacks);
}
