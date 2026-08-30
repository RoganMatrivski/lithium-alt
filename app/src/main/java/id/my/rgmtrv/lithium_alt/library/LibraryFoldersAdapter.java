package id.my.rgmtrv.lithium_alt.library;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import id.my.rgmtrv.lithium_alt.R;
import java.util.ArrayList;
import java.util.List;

public class LibraryFoldersAdapter extends RecyclerView.Adapter<LibraryFoldersAdapter.ViewHolder> {
    private final List<LibraryFolder> mFolders = new ArrayList<>();
    private final OnFolderDeleteClickListener mDeleteListener;

    public interface OnFolderDeleteClickListener {
        void onFolderDeleteClick(LibraryFolder folder);
    }

    public LibraryFoldersAdapter(OnFolderDeleteClickListener deleteListener) {
        this.mDeleteListener = deleteListener;
    }

    public void setFolders(List<LibraryFolder> folders) {
        this.mFolders.clear();
        if (folders != null) {
            this.mFolders.addAll(folders);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_library_folder, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final LibraryFolder folder = this.mFolders.get(position);
        holder.folderName.setText(folder.getDisplayName());
        holder.folderPath.setText(folder.getUriOrPath());
        holder.btnDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mDeleteListener != null) {
                    mDeleteListener.onFolderDeleteClick(folder);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return this.mFolders.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView folderIcon;
        TextView folderName;
        TextView folderPath;
        ImageButton btnDelete;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            this.folderIcon = itemView.findViewById(R.id.folder_icon);
            this.folderName = itemView.findViewById(R.id.folder_name);
            this.folderPath = itemView.findViewById(R.id.folder_path);
            this.btnDelete = itemView.findViewById(R.id.btn_delete_folder);
        }
    }
}
