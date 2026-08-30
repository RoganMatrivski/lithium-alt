package id.my.rgmtrv.lithium_alt.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import id.my.rgmtrv.lithium_alt.R;
import id.my.rgmtrv.lithium_alt.book.TocEntry;
import id.my.rgmtrv.lithium_alt.util.Utils;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public class TocListAdapter extends RecyclerView.Adapter<TocListAdapter.ViewHolder> {
    private List<TocEntry> mAllEntries;
    private Context mContext;
    private TocEntry mCurrentEntry;
    private List<TocEntry> mEntries = new ArrayList();
    private Set<TocEntry> mExpandedRoots = new HashSet();
    private OnClickListener mOnClickListener;

    public interface OnClickListener {
        void onTocEntryClick(TocEntry tocEntry);
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public long getItemId(int i) {
        return 0L;
    }

    public TocListAdapter(Context context, OnClickListener onClickListener) {
        this.mContext = context;
        this.mOnClickListener = onClickListener;
    }

    public void setEntries(List<TocEntry> list) {
        this.mAllEntries = list;
        for (TocEntry tocEntry : list) {
            if (tocEntry.parent == null) {
                this.mEntries.add(tocEntry);
            }
        }
        notifyDataSetChanged();
    }

    private void updateEntries() {
        ArrayList arrayList = new ArrayList();
        ArrayList arrayList2 = new ArrayList();
        ArrayList arrayList3 = new ArrayList();
        int i = 0;
        for (TocEntry tocEntry : this.mAllEntries) {
            if (tocEntry.parent == null || this.mExpandedRoots.contains(tocEntry.parent)) {
                arrayList3.add(tocEntry);
                if (!this.mEntries.contains(tocEntry)) {
                    arrayList.add(Integer.valueOf(i));
                }
                i++;
            } else {
                int iIndexOf = this.mEntries.indexOf(tocEntry);
                if (iIndexOf != -1) {
                    arrayList2.add(0, Integer.valueOf(iIndexOf));
                }
            }
        }
        this.mEntries = arrayList3;
        Iterator it = arrayList2.iterator();
        while (it.hasNext()) {
            notifyItemRemoved(((Integer) it.next()).intValue());
        }
        Iterator it2 = arrayList.iterator();
        while (it2.hasNext()) {
            notifyItemInserted(((Integer) it2.next()).intValue());
        }
    }

    public void setCurrentEntry(TocEntry tocEntry) {
        HashSet hashSet = new HashSet();
        if (tocEntry != null) {
            for (TocEntry tocEntry2 = tocEntry.parent; tocEntry2 != null; tocEntry2 = tocEntry2.parent) {
                if (this.mExpandedRoots.add(tocEntry2)) {
                    hashSet.add(tocEntry2);
                }
            }
        }
        if (!hashSet.isEmpty()) {
            updateEntries();
        }
        for (int i = 0; i < this.mEntries.size(); i++) {
            TocEntry tocEntry3 = this.mEntries.get(i);
            if (tocEntry3 == this.mCurrentEntry || tocEntry3 == tocEntry || hashSet.contains(tocEntry3)) {
                notifyItemChanged(i);
            }
        }
        this.mCurrentEntry = tocEntry;
    }

    
    public boolean toggleRoot(TocEntry tocEntry) {
        boolean z;
        if (this.mExpandedRoots.contains(tocEntry)) {
            collapseRoot(tocEntry);
            z = false;
        } else {
            this.mExpandedRoots.add(tocEntry);
            z = true;
        }
        updateEntries();
        return z;
    }

    private void collapseRoot(TocEntry tocEntry) {
        this.mExpandedRoots.remove(tocEntry);
        Iterator<TocEntry> it = tocEntry.children.iterator();
        while (it.hasNext()) {
            collapseRoot(it.next());
        }
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public ViewHolder onCreateViewHolder(ViewGroup viewGroup, int i) {
        return new ViewHolder(LayoutInflater.from(this.mContext).inflate(R.layout.toc_list_item, viewGroup, false));
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public void onBindViewHolder(ViewHolder viewHolder, int i) {
        TocEntry tocEntry = this.mEntries.get(i);
        viewHolder.title.setText(tocEntry.title);
        viewHolder.itemView.setActivated(tocEntry == this.mCurrentEntry);
        viewHolder.title.setPadding(tocEntry.depth * Utils.dpToPx(this.mContext, 20), 0, 0, 0);
        viewHolder.expand.setVisibility(tocEntry.children.size() <= 0 ? 8 : 0);
        viewHolder.setExpanded(this.mExpandedRoots.contains(tocEntry));
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemCount() {
        return this.mEntries.size();
    }

    public int getFinalPosition(TocEntry tocEntry) {
        return this.mEntries.indexOf(tocEntry);
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        public ImageView expand;
        public TextView title;

        public ViewHolder(View view) {
            super(view);
            this.title = (TextView) view.findViewById(R.id.title);
            this.expand = (ImageView) view.findViewById(R.id.expand);
            view.setOnClickListener(new View.OnClickListener() { 
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    lambda$new$0$TocListAdapter$ViewHolder(view2);
                }
            });
            this.expand.setOnClickListener(new View.OnClickListener() { 
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    lambda$new$1$TocListAdapter$ViewHolder(view2);
                }
            });
        }

        public  void lambda$new$0$TocListAdapter$ViewHolder(View view) {
            int adapterPosition = getAdapterPosition();
            if (adapterPosition == -1) {
                return;
            }
            TocListAdapter.this.mOnClickListener.onTocEntryClick((TocEntry) TocListAdapter.this.mEntries.get(adapterPosition));
        }

        public  void lambda$new$1$TocListAdapter$ViewHolder(View view) {
            int adapterPosition = getAdapterPosition();
            if (adapterPosition == -1) {
                return;
            }
            TocListAdapter tocListAdapter = TocListAdapter.this;
            setExpanded(tocListAdapter.toggleRoot((TocEntry) tocListAdapter.mEntries.get(adapterPosition)));
        }

        public void setExpanded(boolean z) {
            this.expand.setImageResource(z ? R.drawable.ic_expand_less : R.drawable.ic_expand_more);
            this.expand.setContentDescription(z ? TocListAdapter.this.mContext.getString(R.string.contents_collapse_desc) : TocListAdapter.this.mContext.getString(R.string.contents_expand_desc));
        }
    }
}
