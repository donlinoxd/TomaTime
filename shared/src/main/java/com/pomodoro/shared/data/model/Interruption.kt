package com.pomodoro.shared.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "interruptions")
data class Interruption(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val note: String = ""
)
