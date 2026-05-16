package com.pomodoro.app.widget

import android.content.Context
import android.content.Intent
import androidx.datastore.preferences.core.*
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.state.updateAppWidgetState
import com.pomodoro.app.PomodoroApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object WidgetStateKeys {
    val TIME_REMAINING  = intPreferencesKey("widget_time_remaining")
    val TOTAL_TIME      = intPreferencesKey("widget_total_time")
    val IS_RUNNING      = booleanPreferencesKey("widget_is_running")
    val SESSION_TYPE    = stringPreferencesKey("widget_session_type")
    val TASK_NAME       = stringPreferencesKey("widget_task_name")
    val POMODORO_COUNT  = intPreferencesKey("widget_pomodoro_count")
    val TIMER_STATUS    = stringPreferencesKey("widget_timer_status") // IDLE / RUNNING / PAUSED
}

class PomodoroWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = PomodoroWidget()

    private val coroutineScope = CoroutineScope(Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        when (intent.action) {
            PomodoroApp.ACTION_TICK -> {
                val timeRemaining = intent.getIntExtra(PomodoroApp.EXTRA_TIME_REMAINING, 25 * 60)
                val totalTime     = intent.getIntExtra(PomodoroApp.EXTRA_TOTAL_TIME, 25 * 60)
                val sessionType   = intent.getStringExtra(PomodoroApp.EXTRA_SESSION_TYPE) ?: "FOCUS"
                val isRunning     = intent.getBooleanExtra(PomodoroApp.EXTRA_IS_RUNNING, false)
                val taskName      = intent.getStringExtra(PomodoroApp.EXTRA_TASK_NAME) ?: ""
                val pomodoroCount = intent.getIntExtra(PomodoroApp.EXTRA_POMODORO_COUNT, 0)
                val status        = intent.getStringExtra(PomodoroApp.EXTRA_TIMER_STATUS)
                    ?: if (isRunning) PomodoroApp.TIMER_STATUS_RUNNING else PomodoroApp.TIMER_STATUS_PAUSED
                updateWidgetState(context, timeRemaining, totalTime, isRunning, status, sessionType, taskName, pomodoroCount)
            }
            PomodoroApp.ACTION_SESSION_COMPLETE -> {
                val pomodoroCount = intent.getIntExtra(PomodoroApp.EXTRA_POMODORO_COUNT, 0)
                updateWidgetState(context, 25 * 60, 25 * 60, false,
                    PomodoroApp.TIMER_STATUS_IDLE, "FOCUS", "", pomodoroCount)
            }
            PomodoroApp.ACTION_TIMER_STOPPED -> {
                val timeRemaining = intent.getIntExtra(PomodoroApp.EXTRA_TIME_REMAINING, 25 * 60)
                val pomodoroCount = intent.getIntExtra(PomodoroApp.EXTRA_POMODORO_COUNT, 0)
                updateWidgetState(context, timeRemaining, timeRemaining, false,
                    PomodoroApp.TIMER_STATUS_IDLE, "FOCUS", "", pomodoroCount)
            }
        }
    }

    private fun updateWidgetState(
        context: Context,
        timeRemaining: Int,
        totalTime: Int,
        isRunning: Boolean,
        timerStatus: String,
        sessionType: String,
        taskName: String,
        pomodoroCount: Int
    ) {
        coroutineScope.launch {
            val glanceIds = GlanceAppWidgetManager(context).getGlanceIds(PomodoroWidget::class.java)
            glanceIds.forEach { glanceId ->
                updateAppWidgetState(context, glanceId) { prefs ->
                    prefs[WidgetStateKeys.TIME_REMAINING] = timeRemaining
                    prefs[WidgetStateKeys.TOTAL_TIME]     = totalTime
                    prefs[WidgetStateKeys.IS_RUNNING]     = isRunning
                    prefs[WidgetStateKeys.TIMER_STATUS]   = timerStatus
                    prefs[WidgetStateKeys.SESSION_TYPE]   = sessionType
                    prefs[WidgetStateKeys.TASK_NAME]      = taskName
                    prefs[WidgetStateKeys.POMODORO_COUNT] = pomodoroCount
                }
                glanceAppWidget.update(context, glanceId)
            }
        }
    }
}
