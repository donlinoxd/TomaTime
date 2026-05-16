package com.pomodoro.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class PomodoroApp : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val timerChannel = NotificationChannel(
            CHANNEL_TIMER,
            "Pomodoro Timer",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows the current timer state"
            setShowBadge(false)
        }

        val alertChannel = NotificationChannel(
            CHANNEL_ALERTS,
            "Pomodoro Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Session complete and work boundary alerts"
        }

        val summaryChannel = NotificationChannel(
            CHANNEL_SUMMARY,
            "Daily Summary",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "End-of-day focus summary"
        }

        notificationManager.createNotificationChannels(
            listOf(timerChannel, alertChannel, summaryChannel)
        )
    }

    companion object {
        const val CHANNEL_TIMER = "pomodoro_timer"
        const val CHANNEL_ALERTS = "pomodoro_alerts"
        const val CHANNEL_SUMMARY = "pomodoro_summary"

        const val ACTION_START = "com.pomodoro.app.ACTION_START"
        const val ACTION_PAUSE = "com.pomodoro.app.ACTION_PAUSE"
        const val ACTION_RESUME = "com.pomodoro.app.ACTION_RESUME"
        const val ACTION_SKIP = "com.pomodoro.app.ACTION_SKIP"
        const val ACTION_STOP = "com.pomodoro.app.ACTION_STOP"
        const val ACTION_TICK = "com.pomodoro.app.ACTION_TICK"
        const val ACTION_SESSION_COMPLETE = "com.pomodoro.app.ACTION_SESSION_COMPLETE"
        const val ACTION_START_SHORT_BREAK = "com.pomodoro.app.ACTION_START_SHORT_BREAK"
        const val ACTION_START_LONG_BREAK  = "com.pomodoro.app.ACTION_START_LONG_BREAK"
        const val ACTION_START_FOCUS       = "com.pomodoro.app.ACTION_START_FOCUS"
        const val ACTION_TIMER_STOPPED     = "com.pomodoro.app.ACTION_TIMER_STOPPED"

        const val EXTRA_TIMER_STATUS       = "extra_timer_status"
        const val TIMER_STATUS_IDLE        = "IDLE"
        const val TIMER_STATUS_RUNNING     = "RUNNING"
        const val TIMER_STATUS_PAUSED      = "PAUSED"

        const val EXTRA_TIME_REMAINING = "extra_time_remaining"
        const val EXTRA_TOTAL_TIME     = "extra_total_time"
        const val EXTRA_SESSION_TYPE   = "extra_session_type"
        const val EXTRA_IS_RUNNING     = "extra_is_running"
        const val EXTRA_TASK_NAME      = "extra_task_name"
        const val EXTRA_POMODORO_COUNT = "extra_pomodoro_count"

        const val NOTIFICATION_ID_TIMER = 1001
        const val NOTIFICATION_ID_ALERT = 1002
        const val NOTIFICATION_ID_SUMMARY = 1003
    }
}
