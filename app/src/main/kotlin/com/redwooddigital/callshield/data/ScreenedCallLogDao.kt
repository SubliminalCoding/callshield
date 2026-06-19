package com.redwooddigital.callshield.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ScreenedCallLogDao {
    @Insert
    fun insert(entry: ScreenedCallLogEntry)

    @Query("SELECT * FROM screened_call_log_entries ORDER BY screened_at_epoch_millis DESC LIMIT :limit")
    fun recentEntries(limit: Int): List<ScreenedCallLogEntry>

    @Query("DELETE FROM screened_call_log_entries")
    fun deleteAll()
}
