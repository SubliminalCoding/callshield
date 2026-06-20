package com.redwooddigital.callshield.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface StoredNumberDao {
    @Query("SELECT * FROM stored_number_entries")
    fun allEntries(): List<StoredNumberEntry>

    @Query("SELECT * FROM stored_number_entries WHERE list_type = :listType ORDER BY normalized_number")
    fun entriesForList(listType: String): List<StoredNumberEntry>

    @Query("SELECT normalized_number FROM stored_number_entries WHERE list_type = :listType")
    fun normalizedNumbersForList(listType: String): List<String>

    @Upsert
    fun upsert(entry: StoredNumberEntry)

    @Delete
    fun delete(entry: StoredNumberEntry)

    @Query("DELETE FROM stored_number_entries WHERE list_type = :listType AND normalized_number = :normalizedNumber")
    fun deleteByNumber(listType: String, normalizedNumber: String)
}
