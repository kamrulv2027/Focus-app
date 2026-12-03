package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val focusMinutes: Int,
    val wastedMinutes: Int,
    val distractionCount: Int,
    val dayIndex: Int,      // 0 = Sun .. 6 = Sat
    val weekOffset: Int,    // 0 = This Week, -1 = Last Week
    val isToday: Boolean,
    val createdAtMillis: Long = System.currentTimeMillis()
)
