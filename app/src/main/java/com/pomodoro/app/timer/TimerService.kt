package com.pomodoro.app.timer

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.pomodoro.app.MainActivity
import com.pomodoro.app.PomodoroApp
import com.pomodoro.app.R
import com.pomodoro.shared.data.model.Session
import com.pomodoro.shared.data.model.SessionStatus
import com.pomodoro.shared.data.model.SessionType
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import com.pomodoro.shared.data.repository.SessionRepository
import com.pomodoro.shared.data.repository.TaskRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

@AndroidEntryPoint
class TimerService : Service() {

    @Inject lateinit var sessionRepository: SessionRepository
    @Inject lateinit var taskRepository: TaskRepository
    @Inject lateinit var dataStore: DataStore<Preferences>

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val _timerState = MutableStateFlow<TimerState>(TimerState.Idle)
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private var countdownJob: Job? = null
    private var currentSessionId: Long = -1
    private var pomodoroCount: Int = 0
    private var focusDurationSeconds: Int = 25 * 60
    private var shortBreakSeconds: Int = 5 * 60
    private var longBreakSeconds: Int = 15 * 60
    private var currentTaskId: Long? = null
    private var currentTaskName: String? = null
    private var sessionStartTime: Long = 0L

    private lateinit var notificationManager: NotificationManager
    private lateinit var dataClient: DataClient

    inner class LocalBinder : Binder() {
        fun getService(): TimerService = this@TimerService
    }

    private val binder = LocalBinder()

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        dataClient = Wearable.getDataClient(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            PomodoroApp.ACTION_START -> {
                val taskId    = intent.getLongExtra("task_id", -1L).takeIf { it != -1L }
                val taskName  = intent.getStringExtra("task_name")
                val focusDur  = intent.getIntExtra("focus_duration", -1)
                if (focusDur == -1) {
                    // Widget or Wear triggered — read configured durations from DataStore
                    serviceScope.launch {
                        val prefs = dataStore.data.first()
                        val fd = prefs[intPreferencesKey("focus_duration")]       ?: (25 * 60)
                        val sb = prefs[intPreferencesKey("short_break_duration")] ?: (5 * 60)
                        val lb = prefs[intPreferencesKey("long_break_duration")]  ?: (15 * 60)
                        startFocusSession(taskId, taskName, fd, sb, lb)
                    }
                } else {
                    val shortBreak = intent.getIntExtra("short_break", 5 * 60)
                    val longBreak  = intent.getIntExtra("long_break", 15 * 60)
                    startFocusSession(taskId, taskName, focusDur, shortBreak, longBreak)
                }
            }
            PomodoroApp.ACTION_PAUSE -> pauseTimer()
            PomodoroApp.ACTION_RESUME -> resumeTimer()
            PomodoroApp.ACTION_SKIP -> skipSession()
            PomodoroApp.ACTION_STOP -> stopTimer()
            PomodoroApp.ACTION_START_SHORT_BREAK -> startSession(SessionType.SHORT_BREAK, shortBreakSeconds)
            PomodoroApp.ACTION_START_LONG_BREAK -> startSession(SessionType.LONG_BREAK, longBreakSeconds)
            PomodoroApp.ACTION_START_FOCUS -> startSession(SessionType.FOCUS, focusDurationSeconds)
        }
        return START_STICKY
    }

    fun startFocusSession(
        taskId: Long?,
        taskName: String?,
        focusDuration: Int = 25 * 60,
        shortBreak: Int = 5 * 60,
        longBreak: Int = 15 * 60
    ) {
        focusDurationSeconds = focusDuration
        shortBreakSeconds = shortBreak
        longBreakSeconds = longBreak
        currentTaskId = taskId
        currentTaskName = taskName
        startSession(SessionType.FOCUS, focusDurationSeconds)
    }

    private fun startSession(type: SessionType, durationSeconds: Int) {
        countdownJob?.cancel()
        sessionStartTime = System.currentTimeMillis()
        val state = TimerState.Running(
            sessionType = type,
            timeRemainingSeconds = durationSeconds,
            totalSeconds = durationSeconds,
            taskName = currentTaskName,
            sessionId = -1,
            pomodoroCount = pomodoroCount
        )
        _timerState.value = state
        startForeground(PomodoroApp.NOTIFICATION_ID_TIMER, buildNotification(state))

        serviceScope.launch {
            val session = Session(
                type = type,
                status = SessionStatus.COMPLETED,
                durationSeconds = durationSeconds,
                startTime = sessionStartTime,
                endTime = 0L,
                taskId = currentTaskId
            )
            currentSessionId = sessionRepository.saveSession(session)
            _timerState.value = state.copy(sessionId = currentSessionId)
        }

        beginCountdown(durationSeconds, type)
    }

    private fun beginCountdown(durationSeconds: Int, type: SessionType) {
        countdownJob?.cancel()
        countdownJob = serviceScope.launch {
            var remaining = durationSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining--
                val current = _timerState.value
                if (current is TimerState.Running) {
                    val updated = current.copy(timeRemainingSeconds = remaining)
                    _timerState.value = updated
                    updateNotification(updated)
                    broadcastTick(remaining, type, current.taskName, true)
                } else {
                    break
                }
            }
            if (remaining == 0) {
                onSessionComplete(type)
            }
        }
    }

    private suspend fun onSessionComplete(type: SessionType) {
        val endTime = System.currentTimeMillis()
        if (currentSessionId != -1L) {
            sessionRepository.updateSession(
                Session(
                    id = currentSessionId,
                    type = type,
                    status = SessionStatus.COMPLETED,
                    durationSeconds = when (type) {
                        SessionType.FOCUS -> focusDurationSeconds
                        SessionType.SHORT_BREAK -> shortBreakSeconds
                        SessionType.LONG_BREAK -> longBreakSeconds
                    },
                    startTime = sessionStartTime,
                    endTime = endTime,
                    taskId = currentTaskId
                )
            )
        }

        if (type == SessionType.FOCUS) {
            pomodoroCount++
            currentTaskId?.let { taskRepository.incrementPomodoros(it) }
        }

        val nextType = when {
            type != SessionType.FOCUS -> SessionType.FOCUS
            pomodoroCount % 4 == 0 -> SessionType.LONG_BREAK
            else -> SessionType.SHORT_BREAK
        }

        _timerState.value = TimerState.Finished(type, pomodoroCount)
        broadcastSessionComplete(type)
        showSessionCompleteNotification(type, nextType)
    }

    fun pauseTimer() {
        val current = _timerState.value as? TimerState.Running ?: return
        countdownJob?.cancel()
        _timerState.value = TimerState.Paused(
            sessionType = current.sessionType,
            timeRemainingSeconds = current.timeRemainingSeconds,
            totalSeconds = current.totalSeconds,
            taskName = current.taskName,
            sessionId = current.sessionId,
            pomodoroCount = current.pomodoroCount
        )
        broadcastTick(current.timeRemainingSeconds, current.sessionType, current.taskName, false)
    }

    fun resumeTimer() {
        val current = _timerState.value as? TimerState.Paused ?: return
        val running = TimerState.Running(
            sessionType = current.sessionType,
            timeRemainingSeconds = current.timeRemainingSeconds,
            totalSeconds = current.totalSeconds,
            taskName = current.taskName,
            sessionId = current.sessionId,
            pomodoroCount = current.pomodoroCount
        )
        _timerState.value = running
        beginCountdown(current.timeRemainingSeconds, current.sessionType)
    }

    fun skipSession() {
        countdownJob?.cancel()
        val current = _timerState.value
        val type = when (current) {
            is TimerState.Running -> current.sessionType
            is TimerState.Paused -> current.sessionType
            else -> SessionType.FOCUS
        }
        serviceScope.launch {
            if (currentSessionId != -1L) {
                sessionRepository.updateSession(
                    Session(
                        id = currentSessionId,
                        type = type,
                        status = SessionStatus.SKIPPED,
                        durationSeconds = when (type) {
                            SessionType.FOCUS -> focusDurationSeconds
                            SessionType.SHORT_BREAK -> shortBreakSeconds
                            SessionType.LONG_BREAK -> longBreakSeconds
                        },
                        startTime = sessionStartTime,
                        endTime = System.currentTimeMillis(),
                        taskId = currentTaskId
                    )
                )
            }
            val nextType = when (type) {
                SessionType.FOCUS -> if (pomodoroCount % 4 == 0) SessionType.LONG_BREAK else SessionType.SHORT_BREAK
                else -> SessionType.FOCUS
            }
            val nextDuration = when (nextType) {
                SessionType.FOCUS -> focusDurationSeconds
                SessionType.SHORT_BREAK -> shortBreakSeconds
                SessionType.LONG_BREAK -> longBreakSeconds
            }
            startSession(nextType, nextDuration)
        }
    }

    fun stopTimer() {
        countdownJob?.cancel()
        _timerState.value = TimerState.Idle
        stopForeground(STOP_FOREGROUND_REMOVE)
        broadcastTimerStopped()
        stopSelf()
    }

    private fun broadcastTimerStopped() {
        sendBroadcast(Intent(PomodoroApp.ACTION_TIMER_STOPPED).apply {
            putExtra(PomodoroApp.EXTRA_TIME_REMAINING, focusDurationSeconds)
            putExtra(PomodoroApp.EXTRA_TOTAL_TIME, focusDurationSeconds)
            putExtra(PomodoroApp.EXTRA_POMODORO_COUNT, pomodoroCount)
        })
        syncToWear(focusDurationSeconds, SessionType.FOCUS, false, null,
            PomodoroApp.TIMER_STATUS_IDLE)
    }

    fun logInterruption() {
        if (currentSessionId != -1L) {
            serviceScope.launch {
                sessionRepository.logInterruption(currentSessionId)
            }
        }
    }

    fun updateTaskInfo(taskId: Long?, taskName: String?) {
        currentTaskId = taskId
        currentTaskName = taskName
        val current = _timerState.value
        if (current is TimerState.Running) {
            _timerState.value = current.copy(taskName = taskName)
        } else if (current is TimerState.Paused) {
            _timerState.value = current.copy(taskName = taskName)
        }
    }

    private fun broadcastTick(
        remaining: Int,
        type: SessionType,
        taskName: String?,
        isRunning: Boolean
    ) {
        val total = when (type) {
            SessionType.FOCUS       -> focusDurationSeconds
            SessionType.SHORT_BREAK -> shortBreakSeconds
            SessionType.LONG_BREAK  -> longBreakSeconds
        }
        val status = if (isRunning) PomodoroApp.TIMER_STATUS_RUNNING
                     else PomodoroApp.TIMER_STATUS_PAUSED
        val intent = Intent(PomodoroApp.ACTION_TICK).apply {
            putExtra(PomodoroApp.EXTRA_TIME_REMAINING, remaining)
            putExtra(PomodoroApp.EXTRA_TOTAL_TIME, total)
            putExtra(PomodoroApp.EXTRA_SESSION_TYPE, type.name)
            putExtra(PomodoroApp.EXTRA_IS_RUNNING, isRunning)
            putExtra(PomodoroApp.EXTRA_TASK_NAME, taskName)
            putExtra(PomodoroApp.EXTRA_POMODORO_COUNT, pomodoroCount)
            putExtra(PomodoroApp.EXTRA_TIMER_STATUS, status)
        }
        sendBroadcast(intent)
        syncToWear(remaining, type, isRunning, taskName, status)
    }

    private fun syncToWear(
        remaining: Int,
        type: SessionType,
        isRunning: Boolean,
        taskName: String?,
        status: String = if (isRunning) PomodoroApp.TIMER_STATUS_RUNNING
                         else PomodoroApp.TIMER_STATUS_PAUSED
    ) {
        serviceScope.launch {
            try {
                val request = PutDataMapRequest.create("/pomodoro/timer_state").apply {
                    dataMap.putInt("time_remaining", remaining)
                    dataMap.putBoolean("is_running", isRunning)
                    dataMap.putString("session_type", type.name)
                    dataMap.putString("task_name", taskName ?: "")
                    dataMap.putInt("pomodoro_count", pomodoroCount)
                    dataMap.putString("status", status)
                    dataMap.putLong("timestamp", System.currentTimeMillis())
                }.asPutDataRequest().setUrgent()
                dataClient.putDataItem(request).await()
            } catch (e: Exception) {
                // Wear OS not connected — ignore silently
            }
        }
    }

    private fun broadcastSessionComplete(type: SessionType) {
        val intent = Intent(PomodoroApp.ACTION_SESSION_COMPLETE).apply {
            putExtra(PomodoroApp.EXTRA_SESSION_TYPE, type.name)
            putExtra(PomodoroApp.EXTRA_POMODORO_COUNT, pomodoroCount)
        }
        sendBroadcast(intent)
    }

    private fun buildNotification(state: TimerState.Running): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val pauseIntent = PendingIntent.getService(
            this, 1,
            Intent(this, TimerService::class.java).apply { action = PomodoroApp.ACTION_PAUSE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val skipIntent = PendingIntent.getService(
            this, 2,
            Intent(this, TimerService::class.java).apply { action = PomodoroApp.ACTION_SKIP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val minutes = state.timeRemainingSeconds / 60
        val seconds = state.timeRemainingSeconds % 60
        val label = when (state.sessionType) {
            SessionType.FOCUS -> "Focus"
            SessionType.SHORT_BREAK -> "Short Break"
            SessionType.LONG_BREAK -> "Long Break"
        }

        return NotificationCompat.Builder(this, PomodoroApp.CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle("$label: %02d:%02d".format(minutes, seconds))
            .setContentText(state.taskName ?: "Stay focused!")
            .setContentIntent(openIntent)
            .addAction(R.drawable.ic_timer_notification, "Pause", pauseIntent)
            .addAction(R.drawable.ic_timer_notification, "Skip", skipIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun updateNotification(state: TimerState.Running) {
        notificationManager.notify(PomodoroApp.NOTIFICATION_ID_TIMER, buildNotification(state))
    }

    private fun showSessionCompleteNotification(completedType: SessionType, nextType: SessionType) {
        val openIntent = PendingIntent.getActivity(
            this, 10,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val (title, message) = when (completedType) {
            SessionType.FOCUS -> "Focus session complete!" to "Great work! Ready for a break?"
            SessionType.SHORT_BREAK -> "Break over!" to "Ready to get back to it?"
            SessionType.LONG_BREAK -> "Long break over!" to "Recharged? Let's focus again."
        }

        val actionLabel: String
        val actionIntent: PendingIntent

        when (nextType) {
            SessionType.SHORT_BREAK -> {
                actionLabel = "Start Short Break"
                actionIntent = PendingIntent.getService(
                    this, 11,
                    Intent(this, TimerService::class.java).apply {
                        action = PomodoroApp.ACTION_START_SHORT_BREAK
                    },
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            }
            SessionType.LONG_BREAK -> {
                actionLabel = "Start Long Break"
                actionIntent = PendingIntent.getService(
                    this, 12,
                    Intent(this, TimerService::class.java).apply {
                        action = PomodoroApp.ACTION_START_LONG_BREAK
                    },
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            }
            SessionType.FOCUS -> {
                actionLabel = "Start Focus"
                actionIntent = PendingIntent.getService(
                    this, 13,
                    Intent(this, TimerService::class.java).apply {
                        action = PomodoroApp.ACTION_START_FOCUS
                    },
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            }
        }

        val skipIntent = PendingIntent.getService(
            this, 14,
            Intent(this, TimerService::class.java).apply { action = PomodoroApp.ACTION_SKIP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, PomodoroApp.CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setContentIntent(openIntent)
            .addAction(R.drawable.ic_timer_notification, actionLabel, actionIntent)
            .addAction(R.drawable.ic_timer_notification, "Skip", skipIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        notificationManager.notify(PomodoroApp.NOTIFICATION_ID_ALERT, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        countdownJob?.cancel()
        serviceScope.cancel()
    }
}
