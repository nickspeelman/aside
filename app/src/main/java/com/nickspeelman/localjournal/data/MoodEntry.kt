package com.nickspeelman.localjournal.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@Entity(tableName = "mood_entries")
data class MoodEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val rating: Int?,
    val note: String,
    val hashtags: String, // Comma separated
    val timestamp: Long = System.currentTimeMillis(),
    val utcOffsetSeconds: Int? = null,
    @ColumnInfo(defaultValue = "1") val utcOffsetEstimated: Boolean = true
) {
    fun localDateTime(fallbackZone: ZoneId) =
        Instant.ofEpochMilli(timestamp)
            .atZone(utcOffsetSeconds?.let(ZoneOffset::ofTotalSeconds) ?: fallbackZone)
            .toLocalDateTime()
}
