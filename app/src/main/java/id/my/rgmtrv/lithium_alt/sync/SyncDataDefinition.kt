package id.my.rgmtrv.lithium_alt.sync

import android.content.ContentValues
import android.database.Cursor
import android.util.LongSparseArray
import id.my.rgmtrv.lithium_alt.db.SyncBaseColumns

class SyncDataDefinition {
    @JvmField var fixedSyncIds: MutableSet<String>? = null
    @JvmField var modifyOnly: Boolean = false
    @JvmField var tableName: String? = null
    @JvmField var timestampKey: String? = null
    @JvmField var syncIdKey: String = SyncBaseColumns._SYNC_ID
    @JvmField val columns: MutableList<Column> = ArrayList()

    fun interface CustomSyncMethod {
        fun doSync(
            cursor: Cursor,
            cursor2: Cursor,
            contentValues: ContentValues,
            map: Map<String, LongSparseArray<Long>>,
            column: Column
        )
    }

    fun setTableName(str: String): SyncDataDefinition {
        this.tableName = str
        return this
    }

    fun setModifyOnly(): SyncDataDefinition {
        this.modifyOnly = true
        return this
    }

    fun setTimestampKey(str: String): SyncDataDefinition {
        this.timestampKey = str
        addTimestampHigh(str)
        return this
    }

    fun setSyncIdKey(str: String): SyncDataDefinition {
        this.syncIdKey = str
        return this
    }

    fun setFixedSyncIds(vararg strArr: String): SyncDataDefinition {
        val hashSet = HashSet<String>()
        this.fixedSyncIds = hashSet
        hashSet.addAll(strArr)
        return this
    }

    fun add(column: Column): SyncDataDefinition {
        if (column.timestampKey == null) {
            val str = this.timestampKey
            if (str != null) {
                column.timestampKey = str
            } else if (!column.immutable && column.type != Column.TYPE_TIMESTAMP_LOW && column.type != Column.TYPE_TIMESTAMP_HIGH) {
                throw IllegalArgumentException("Missing timestamp key.")
            }
        }
        this.columns.add(column)
        return this
    }

    fun add(str: String): SyncDataDefinition = add(makeColumn(str))

    fun add(str: String, str2: String): SyncDataDefinition = add(makeColumn(str).setTimestampKey(str2))

    fun addImmutable(str: String): SyncDataDefinition = add(makeColumn(str).setImmutable())

    fun addLinkedId(str: String, str2: String): SyncDataDefinition = add(makeLinkedIdColumn(str, str2))

    fun addLinkedId(str: String, str2: String, str3: String): SyncDataDefinition = add(makeLinkedIdColumn(str, str2).setTimestampKey(str3))

    fun addImmutableLinkedId(str: String, str2: String): SyncDataDefinition = add(makeLinkedIdColumn(str, str2).setImmutable())

    fun addTimestampHigh(str: String): SyncDataDefinition = add(makeTimestampHighColumn(str))

    fun addTimestampLow(str: String): SyncDataDefinition = add(makeTimestampLowColumn(str))

    companion object {
        @JvmStatic
        fun makeColumn(str: String): Column = Column(str, null, Column.TYPE_NORMAL, null)

        @JvmStatic
        fun makeTimestampHighColumn(str: String): Column = Column(str, null, Column.TYPE_TIMESTAMP_HIGH, null)

        @JvmStatic
        fun makeTimestampLowColumn(str: String): Column = Column(str, null, Column.TYPE_TIMESTAMP_LOW, null)

        @JvmStatic
        fun makeLinkedIdColumn(str: String, str2: String): Column = Column(str, null, Column.TYPE_LINKED_ID, str2)
    }

    class Column(
        @JvmField val key: String,
        @JvmField var timestampKey: String?,
        @JvmField val type: Int,
        @JvmField val table: String?
    ) {
        @JvmField var customSyncMethod: CustomSyncMethod? = null
        @JvmField var immutable: Boolean = false

        fun setTimestampKey(str: String): Column {
            this.timestampKey = str
            return this
        }

        fun setImmutable(): Column {
            this.immutable = true
            return this
        }

        fun setCustomSyncMethod(customSyncMethod: CustomSyncMethod?): Column {
            this.customSyncMethod = customSyncMethod
            return this
        }

        companion object {
            const val TYPE_LINKED_ID = 3
            const val TYPE_NORMAL = 0
            const val TYPE_TIMESTAMP_HIGH = 1
            const val TYPE_TIMESTAMP_LOW = 2
        }
    }
}
