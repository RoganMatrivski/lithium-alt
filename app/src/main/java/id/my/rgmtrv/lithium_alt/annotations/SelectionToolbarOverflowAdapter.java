package id.my.rgmtrv.lithium_alt.annotations;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import id.my.rgmtrv.lithium_alt.R;
import java.util.ArrayList;
import java.util.List;

public class SelectionToolbarOverflowAdapter extends RecyclerView.Adapter<SelectionToolbarOverflowAdapter.Holder> {
    private List<Action> mActions = new ArrayList();
    private Context mContext;
    private Listener mListener;
    private boolean mTopToBottom;

    public static class Action {
        String className;
        String name;
        String packageName;
    }

    public interface Listener {
        void onActionClick(Action action);

        void onOverflowBack();
    }

    public SelectionToolbarOverflowAdapter(Context context, Listener listener) {
        this.mContext = context;
        this.mListener = listener;
    }

    public void setActions(List<Action> list) {
        this.mActions = list;
    }

    public void setTopToBottom(boolean z) {
        this.mTopToBottom = z;
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public Holder onCreateViewHolder(ViewGroup viewGroup, int i) {
        return new Holder(LayoutInflater.from(this.mContext).inflate(i == 0 ? R.layout.selection_toolbar_overflow_action : R.layout.selection_toolbar_overflow_back, viewGroup, false));
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public void onBindViewHolder(Holder holder, int i) {
        if (holder.nameView != null) {
            if (this.mTopToBottom) {
                i--;
            }
            final Action action = this.mActions.get(i);
            holder.nameView.setText(action.name);
            holder.itemView.setOnClickListener(new View.OnClickListener() { 
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    lambda$onBindViewHolder$0$SelectionToolbarOverflowAdapter(action, view);
                }
            });
            return;
        }
        holder.backView.setOnClickListener(new View.OnClickListener() { 
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                lambda$onBindViewHolder$1$SelectionToolbarOverflowAdapter(view);
            }
        });
    }

    public  void lambda$onBindViewHolder$0$SelectionToolbarOverflowAdapter(Action action, View view) {
        this.mListener.onActionClick(action);
    }

    public  void lambda$onBindViewHolder$1$SelectionToolbarOverflowAdapter(View view) {
        this.mListener.onOverflowBack();
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemCount() {
        return this.mActions.size() + 1;
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemViewType(int i) {
        boolean z = this.mTopToBottom;
        if (z && i == 0) {
            return 1;
        }
        return (z || i != this.mActions.size()) ? 0 : 1;
    }

    public static class Holder extends RecyclerView.ViewHolder {
        ImageButton backView;
        TextView nameView;

        public Holder(View view) {
            super(view);
            this.nameView = (TextView) view.findViewById(R.id.name);
            this.backView = (ImageButton) view.findViewById(R.id.back);
        }
    }
}
