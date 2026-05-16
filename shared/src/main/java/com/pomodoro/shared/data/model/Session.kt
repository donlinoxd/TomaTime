package com.pomodoro.shared.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class SessionType { FOCUS, SHORT_BREAK, LONG_BREAK }
enum class SessionStatus { COMPLETED, INTERRUPTED, SKIPPED }

@Entity(tableName = "sessions")
data class Session(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: SessionType,
    val status: SessionStatus,
    val durationSeconds: Int,
    val startTime: Long,
    val endTime: Long,
    val taskId: Long? = null,
    val interruptions: Int = 0
)
