package com.redwooddigital.callshield.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "screened_call_log_entries",
    indices = [Index("screened_at_epoch_millis")],
)
data class ScreenedCallLogEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "raw_number")
    val rawNumber: String?,
    @ColumnInfo(name = "normalized_number")
    val normalizedNumber: String?,
    @ColumnInfo(name = "screened_at_epoch_millis")
    val screenedAtEpochMillis: Long,
    @ColumnInfo(name = "decision")
    val decision: String,
    @ColumnInfo(name = "rule")
    val rule: String,
    @ColumnInfo(name = "skip_call_log")
    val skipCallLog: Boolean,
)
