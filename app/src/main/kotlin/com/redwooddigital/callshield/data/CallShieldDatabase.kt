package com.redwooddigital.callshield.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [StoredNumberEntry::class, ScreenedCallLogEntry::class],
    version = 3,
    exportSchema = false,
)
abstract class CallShieldDatabase : RoomDatabase() {
    abstract fun storedNumberDao(): StoredNumberDao
    abstract fun screenedCallLogDao(): ScreenedCallLogDao

    companion object {
        @Volatile
        private var instance: CallShieldDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `screened_call_log_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `raw_number` TEXT,
                        `normalized_number` TEXT,
                        `screened_at_epoch_millis` INTEGER NOT NULL,
                        `decision` TEXT NOT NULL,
                        `rule` TEXT NOT NULL,
                        `skip_call_log` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_screened_call_log_entries_screened_at_epoch_millis`
                    ON `screened_call_log_entries` (`screened_at_epoch_millis`)
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(StoredNumberMigrations.ADD_LABEL_COLUMN_SQL)
            }
        }

        fun getInstance(context: Context): CallShieldDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CallShieldDatabase::class.java,
                    "callshield.db",
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
    }
}
