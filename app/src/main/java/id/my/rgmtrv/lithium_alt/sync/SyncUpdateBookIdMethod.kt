package id.my.rgmtrv.lithium_alt.sync

import android.content.ContentValues
import android.database.Cursor
import android.util.LongSparseArray

class SyncUpdateBookIdMethod : SyncDataDefinition.CustomSyncMethod {

    override fun doSync(
        cursor: Cursor,
        cursor2: Cursor,
        contentValues: ContentValues,
        map: Map<String, LongSparseArray<Long>>,
        column: SyncDataDefinition.Column
    ) {
        val tableMap = map[column.table] ?: return
        val targetId = tableMap.get(cursor2.getLong(cursor2.getColumnIndexOrThrow(column.key)), 0L)
        val currentId = cursor.getLong(cursor.getColumnIndexOrThrow(column.key))
        if (targetId == 0L || targetId == currentId) {
            return
        }
        contentValues.put(column.key, targetId)
    }

    companion object {
        @JvmField
        val INSTANCE = SyncUpdateBookIdMethod()
    }
}
