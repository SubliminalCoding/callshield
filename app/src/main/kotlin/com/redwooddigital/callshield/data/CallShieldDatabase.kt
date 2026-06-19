package com.redwooddigital.callshield.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [StoredNumberEntry::class],
    version = 1,
    exportSchema = false,
)
abstract class CallShieldDatabase : RoomDatabase() {
    abstract fun storedNumberDao(): StoredNumberDao

    companion object {
        @Volatile
        private var instance: CallShieldDatabase? = null

        fun getInstance(context: Context): CallShieldDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CallShieldDatabase::class.java,
                    "callshield.db",
                ).build().also { instance = it }
            }
    }
}
