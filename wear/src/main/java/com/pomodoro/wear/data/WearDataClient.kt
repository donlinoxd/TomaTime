package com.pomodoro.wear.data

import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class WearTimerState(
    val timeRemainingSeconds: Int = 25 * 60,
    val status: String = STATUS_IDLE,   // IDLE / RUNNING / PAUSED
    val sessionType: String = "FOCUS",
    val taskName: String = "",
    val pomodoroCount: Int = 0
) {
    val isRunning: Boolean get() = status == STATUS_RUNNING
    val isPaused: Boolean  get() = status == STATUS_PAUSED
    val isIdle: Boolean    get() = status == STATUS_IDLE

    companion object {
        const val STATUS_IDLE    = "IDLE"
        const val STATUS_RUNNING = "RUNNING"
        const val STATUS_PAUSED  = "PAUSED"
    }
}

class WearDataClient : WearableListenerService() {

    companion object {
        const val PATH_TIMER_STATE   = "/pomodoro/timer_state"
        const val PATH_COMMAND       = "/pomodoro/command"

        const val KEY_TIME_REMAINING = "time_remaining"
        const val KEY_IS_RUNNING     = "is_running"
        const val KEY_SESSION_TYPE   = "session_type"
        const val KEY_TASK_NAME      = "task_name"
        const val KEY_POMODORO_COUNT = "pomodoro_count"
        const val KEY_STATUS         = "status"

        const val CMD_PAUSE  = "pause"
        const val CMD_RESUME = "resume"
        const val CMD_SKIP   = "skip"
        const val CMD_START  = "start"
        const val CMD_STOP   = "stop"

        private val _timerState = MutableStateFlow(WearTimerState())
        val timerState: StateFlow<WearTimerState> = _timerState.asStateFlow()
    }

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        dataEvents.forEach { event ->
            if (event.dataItem.uri.path == PATH_TIMER_STATE) {
                val dataMap = com.google.android.gms.wearable.DataMapItem
                    .fromDataItem(event.dataItem).dataMap

                val isRunning = dataMap.getBoolean(KEY_IS_RUNNING, false)
                // Prefer explicit status; fall back to isRunning flag for older phone builds
                val status = dataMap.getString(KEY_STATUS, "")
                    .takeIf { it.isNotBlank() }
                    ?: if (isRunning) WearTimerState.STATUS_RUNNING else WearTimerState.STATUS_IDLE

                _timerState.value = WearTimerState(
                    timeRemainingSeconds = dataMap.getInt(KEY_TIME_REMAINING, 25 * 60),
                    status               = status,
                    sessionType          = dataMap.getString(KEY_SESSION_TYPE, "FOCUS") ?: "FOCUS",
                    taskName             = dataMap.getString(KEY_TASK_NAME, "") ?: "",
                    pomodoroCount        = dataMap.getInt(KEY_POMODORO_COUNT, 0)
                )
            }
        }
    }

    override fun onMessageReceived(messageEvent: MessageEvent) {
        // Handle direct messages from phone if needed
    }
}
