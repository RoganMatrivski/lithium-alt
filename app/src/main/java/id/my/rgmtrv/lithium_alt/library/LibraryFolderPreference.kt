package id.my.rgmtrv.lithium_alt.library

import android.content.Context
import android.content.Intent
import android.util.AttributeSet
import androidx.preference.Preference
import id.my.rgmtrv.lithium_alt.R

class LibraryFolderPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defStyleRes: Int = 0
) : Preference(context, attrs, defStyleAttr, defStyleRes) {

    init {
        init()
    }

    private fun init() {
        isPersistent = false
        setTitle(R.string.pref_library_folder_title)
        setOnPreferenceClickListener {
            val ctx = context
            ctx.startActivity(Intent(ctx, LibraryFoldersActivity::class.java))
            true
        }
        updateSummary()
    }

    fun updateSummary() {
        val folders = LibraryFolderRepository.getFolders(context)
        if (folders.isEmpty()) {
            setSummary(R.string.pref_library_folder_none)
        } else if (folders.size == 1) {
            summary = folders[0].displayName
        } else {
            summary = "${folders.size} folders configured"
        }
    }

    override fun onAttached() {
        super.onAttached()
        updateSummary()
    }
}
