package id.my.rgmtrv.lithium_alt.util.adapters;

import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class MultiAdapter extends BaseAdapter {
    private int mCurrentSize;
    private List<SourceInfo> mSources = new ArrayList();

    public static class Projection {
        public BaseAdapter adapter;
        public int index;
        protected SourceInfo source;
    }

    @Override // android.widget.BaseAdapter, android.widget.ListAdapter
    public boolean areAllItemsEnabled() {
        return false;
    }

    public void addAdapter(BaseAdapter baseAdapter) {
        this.mSources.add(new SourceInfo(baseAdapter));
    }

    @Override // android.widget.Adapter
    public int getCount() {
        return this.mCurrentSize;
    }

    @Override // android.widget.Adapter
    public Object getItem(int i) {
        Projection projection = getProjection(i);
        return projection.adapter.getItem(projection.index);
    }

    @Override // android.widget.Adapter
    public long getItemId(int i) {
        Projection projection = getProjection(i);
        return projection.adapter.getItemId(projection.index);
    }

    @Override // android.widget.BaseAdapter, android.widget.ListAdapter
    public boolean isEnabled(int i) {
        Projection projection = getProjection(i);
        return projection.adapter.isEnabled(projection.index);
    }

    @Override // android.widget.Adapter
    public View getView(int i, View view, ViewGroup viewGroup) {
        Projection projection = getProjection(i);
        return projection.adapter.getView(projection.index, view, viewGroup);
    }

    @Override // android.widget.BaseAdapter, android.widget.Adapter
    public int getViewTypeCount() {
        Iterator<SourceInfo> it = this.mSources.iterator();
        int viewTypeCount = 0;
        while (it.hasNext()) {
            viewTypeCount += it.next().adapter.getViewTypeCount();
        }
        return viewTypeCount;
    }

    @Override // android.widget.BaseAdapter, android.widget.Adapter
    public int getItemViewType(int i) {
        SourceInfo next;
        Projection projection = getProjection(i);
        Iterator<SourceInfo> it = this.mSources.iterator();
        int viewTypeCount = 0;
        while (it.hasNext() && projection.source != (next = it.next())) {
            viewTypeCount += next.adapter.getViewTypeCount();
        }
        return viewTypeCount + projection.source.adapter.getItemViewType(projection.index);
    }

    @Override // android.widget.BaseAdapter
    public void notifyDataSetChanged() {
        int i = 0;
        for (SourceInfo sourceInfo : this.mSources) {
            if (sourceInfo.enabled) {
                sourceInfo.adapter.notifyDataSetChanged();
                sourceInfo.curStartIndex = i;
                sourceInfo.curCount = sourceInfo.adapter.getCount();
                i += sourceInfo.curCount;
            }
        }
        this.mCurrentSize = i;
        super.notifyDataSetChanged();
    }

    public Projection getProjection(int i) {
        Projection projection = new Projection();
        for (SourceInfo sourceInfo : this.mSources) {
            if (sourceInfo.enabled && i >= sourceInfo.curStartIndex && i < sourceInfo.curStartIndex + sourceInfo.curCount) {
                projection.source = sourceInfo;
                projection.adapter = sourceInfo.adapter;
                projection.index = i - sourceInfo.curStartIndex;
                break;
            }
        }
        if (projection.source != null) {
            return projection;
        }
        throw new IndexOutOfBoundsException("getProjection() called with out of bounds index=" + i + ", size=" + this.mCurrentSize);
    }

    public void setEnabled(BaseAdapter baseAdapter, boolean z) {
        for (SourceInfo sourceInfo : this.mSources) {
            if (sourceInfo.adapter == baseAdapter) {
                sourceInfo.enabled = z;
                return;
            }
        }
    }

    public static class SourceInfo {
        public BaseAdapter adapter;
        public int curCount;
        public int curStartIndex;
        public boolean enabled = true;

        public SourceInfo(BaseAdapter baseAdapter) {
            this.adapter = baseAdapter;
        }
    }
}
