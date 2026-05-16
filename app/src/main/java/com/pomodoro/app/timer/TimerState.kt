package com.pomodoro.app.timer

import com.pomodoro.shared.data.model.SessionType

sealed class TimerState {
    object Idle : TimerState()

    data class Running(
        val sessionType: SessionType,
        val timeRemainingSeconds: Int,
        val totalSeconds: Int,
        val taskName: String?,
        val sessionId: Long,
        val pomodoroCount: Int
    ) : TimerState()

    data class Paused(
        val sessionType: SessionType,
        val timeRemainingSeconds: Int,
        val totalSeconds: Int,
        val taskName: String?,
        val sessionId: Long,
        val pomodoroCount: Int
    ) : TimerState()

    data class Finished(
        val sessionType: SessionType,
        val pomodoroCount: Int
    ) : TimerState()
}

fun TimerState.sessionType(): SessionType? = when (this) {
    is TimerState.Running -> sessionType
    is TimerState.Paused -> sessionType
    is TimerState.Finished -> sessionType
    else -> null
}

fun TimerState.timeRemaining(): Int = when (this) {
    is TimerState.Running -> timeRemainingSeconds
    is TimerState.Paused -> timeRemainingSeconds
    else -> 0
}

fun TimerState.isActive(): Boolean = this is TimerState.Running || this is TimerState.Paused
