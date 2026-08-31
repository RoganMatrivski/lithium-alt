package id.my.rgmtrv.lithium_alt.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase

object DatabaseProvider {
    @Volatile
    private var sDatabase: SQLiteDatabase? = null
    private val sLock = Any()

    @JvmStatic
    fun getDatabase(context: Context): SQLiteDatabase {
        return sDatabase ?: synchronized(sLock) {
            sDatabase ?: DatabaseOpenHelper(context.applicationContext).writableDatabase.also {
                sDatabase = it
            }
        }
    }
}
