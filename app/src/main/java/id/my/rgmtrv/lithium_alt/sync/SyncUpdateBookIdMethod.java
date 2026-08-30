package id.my.rgmtrv.lithium_alt.sync;

import android.content.ContentValues;
import android.database.Cursor;
import android.util.LongSparseArray;
import java.util.Map;

public class SyncUpdateBookIdMethod implements SyncDataDefinition.CustomSyncMethod {
    public static final SyncUpdateBookIdMethod INSTANCE = new SyncUpdateBookIdMethod();

    @Override // id.my.rgmtrv.lithium_alt.sync.SyncDataDefinition.CustomSyncMethod
    public void doSync(Cursor cursor, Cursor cursor2, ContentValues contentValues, Map<String, LongSparseArray<Long>> map, SyncDataDefinition.Column column) {
        long jLongValue = map.get(column.table).get(cursor2.getLong(cursor2.getColumnIndexOrThrow(column.key)), 0L).longValue();
        long j = cursor.getLong(cursor.getColumnIndexOrThrow(column.key));
        if (jLongValue == 0 || jLongValue == j) {
            return;
        }
        contentValues.put(column.key, Long.valueOf(jLongValue));
    }
}
