package id.my.rgmtrv.lithium_alt.book;

import java.util.List;

public class TocEntry {
    public List<TocEntry> children;
    public int depth;
    public TocEntry parent;
    public String path;
    public String title;
    public String url;

    public String toString() {
        return this.title;
    }
}
