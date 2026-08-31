package id.my.rgmtrv.lithium_alt.db

import android.provider.BaseColumns
import id.my.rgmtrv.lithium_alt.sync.SyncDataDefinition

object ThemesTable : BaseColumns, SyncBaseColumns {
    const val _ID: String = BaseColumns._ID
    const val COLUMN_CREATED_DATE = "created_date"
    const val COLUMN_HIDDEN = "hidden"
    const val COLUMN_MODIFIED_DATE = "modified_date"
    const val COLUMN_NAME = "name"
    const val COLUMN_POSITION = "position"
    const val TABLE_NAME = "themes"
    const val NIGHT_SYNC_ID = "04fd477e-bdbb-4dea-8f38-6bead547a00b"
    const val NIGHT_AMOLED_SYNC_ID = "f9715217-d3bb-41e3-974c-71e0ffaeee0b"
    const val SEPIA_SYNC_ID = "4948c360-f7cb-42b7-af6a-cf3431145f41"
    const val COLUMN_BUILTIN = "builtin"
    const val COLUMN_BG_COLOR = "bg_color"
    const val COLUMN_BG_COLOR_TIMESTAMP = "bg_color_timestamp"
    const val COLUMN_TEXT_COLOR = "text_color"
    const val COLUMN_TEXT_COLOR_TIMESTAMP = "text_color_timestamp"
    const val COLUMN_LINK_COLOR = "link_color"
    const val COLUMN_LINK_COLOR_TIMESTAMP = "link_color_timestamp"
    const val COLUMN_USE_DARK_CHROME = "use_dark_chrome"
    const val COLUMN_USE_DARK_CHROME_TIMESTAMP = "use_dark_chrome_timestamp"

    @JvmField
    val SYNC_DEFINITION: SyncDataDefinition = SyncDataDefinition()
        .setTableName(TABLE_NAME)
        .setTimestampKey("modified_date")
        .setFixedSyncIds(NIGHT_SYNC_ID, NIGHT_AMOLED_SYNC_ID, SEPIA_SYNC_ID)
        .addImmutable("created_date")
        .addImmutable(COLUMN_BUILTIN)
        .addImmutable("position")
        .add("name")
        .add("hidden")
        .add(COLUMN_BG_COLOR, COLUMN_BG_COLOR_TIMESTAMP)
        .add(COLUMN_TEXT_COLOR, COLUMN_TEXT_COLOR_TIMESTAMP)
        .add(COLUMN_LINK_COLOR, COLUMN_LINK_COLOR_TIMESTAMP)
        .add(COLUMN_USE_DARK_CHROME, COLUMN_USE_DARK_CHROME_TIMESTAMP)
}
