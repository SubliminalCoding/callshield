package com.redwooddigital.callshield.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "stored_number_entries",
    primaryKeys = ["list_type", "normalized_number"],
    indices = [Index("list_type")],
)
data class StoredNumberEntry(
    @ColumnInfo(name = "list_type")
    val listType: String,
    @ColumnInfo(name = "normalized_number")
    val normalizedNumber: String,
    @ColumnInfo(name = "display_number")
    val displayNumber: String,
    @ColumnInfo(name = "created_at_epoch_millis")
    val createdAtEpochMillis: Long,
    @ColumnInfo(name = "label")
    val label: String? = null,
)
