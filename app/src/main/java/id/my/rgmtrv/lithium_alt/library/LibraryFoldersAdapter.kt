package id.my.rgmtrv.lithium_alt.library

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import id.my.rgmtrv.lithium_alt.R

class LibraryFoldersAdapter(
    private val mDeleteListener: OnFolderDeleteClickListener?
) : RecyclerView.Adapter<LibraryFoldersAdapter.ViewHolder>() {

    private val mFolders: MutableList<LibraryFolder> = ArrayList()

    fun interface OnFolderDeleteClickListener {
        fun onFolderDeleteClick(folder: LibraryFolder)
    }

    fun setFolders(folders: List<LibraryFolder>?) {
        this.mFolders.clear()
        if (folders != null) {
            this.mFolders.addAll(folders)
        }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_library_folder, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val folder = this.mFolders[position]
        holder.folderName.text = folder.displayName
        holder.folderPath.text = folder.uriOrPath
        if (folder.isCloud) {
            holder.folderIcon.setImageResource(R.drawable.ic_cloud_24dp)
        } else {
            holder.folderIcon.setImageResource(R.drawable.ic_folder_24dp)
        }
        holder.btnDelete.setOnClickListener {
            mDeleteListener?.onFolderDeleteClick(folder)
        }
    }

    override fun getItemCount(): Int = mFolders.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val folderIcon: ImageView = itemView.findViewById(R.id.folder_icon)
        val folderName: TextView = itemView.findViewById(R.id.folder_name)
        val folderPath: TextView = itemView.findViewById(R.id.folder_path)
        val btnDelete: ImageButton = itemView.findViewById(R.id.btn_delete_folder)
    }
}
