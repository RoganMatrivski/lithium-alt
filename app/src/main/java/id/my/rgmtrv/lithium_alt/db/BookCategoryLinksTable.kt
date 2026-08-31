package id.my.rgmtrv.lithium_alt.db

import android.provider.BaseColumns
import id.my.rgmtrv.lithium_alt.sync.SyncDataDefinition
import id.my.rgmtrv.lithium_alt.sync.SyncUpdateBookIdMethod

object BookCategoryLinksTable : BaseColumns, SyncBaseColumns {
    const val _ID: String = BaseColumns._ID
    const val COLUMN_BOOK_ID = "book_id"
    const val TABLE_NAME = "book_category_links"
    const val COLUMN_CATEGORY_ID = "category_id"

    @JvmField
    val SYNC_DEFINITION: SyncDataDefinition = SyncDataDefinition()
        .setTableName(TABLE_NAME)
        .add(
            SyncDataDefinition.makeLinkedIdColumn("book_id", BooksTable.TABLE_NAME)
                .setImmutable()
                .setCustomSyncMethod(SyncUpdateBookIdMethod.INSTANCE)
        )
        .addImmutableLinkedId(COLUMN_CATEGORY_ID, CategoriesTable.TABLE_NAME)
}
