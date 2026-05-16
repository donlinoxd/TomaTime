package com.pomodoro.app.ui.home

import android.app.Application
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pomodoro.app.PomodoroApp
import com.pomodoro.app.timer.TimerService
import com.pomodoro.app.timer.TimerState
import com.pomodoro.shared.data.model.Task
import com.pomodoro.shared.data.repository.SessionRepository
import com.pomodoro.shared.data.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    application: Application,
    private val sessionRepository: SessionRepository,
    private val taskRepository: TaskRepository,
    private val dataStore: DataStore<Preferences>
) : AndroidViewModel(application) {

    private val context = application.applicationContext

    private val _timerState = MutableStateFlow<TimerState>(TimerState.Idle)
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    val activeTasks: StateFlow<List<Task>> = taskRepository.getActiveTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pomodorosToday: StateFlow<Int> = sessionRepository.countCompletedFocusToday()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val todayInterruptions: StateFlow<Int> = sessionRepository.countTodayInterruptions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _selectedTaskId = MutableStateFlow<Long?>(null)
    val selectedTaskId: StateFlow<Long?> = _selectedTaskId.asStateFlow()

    private var timerService: TimerService? = null
    private var serviceBound = false

    private val FOCUS_DURATION_KEY = intPreferencesKey("focus_duration")
    private val SHORT_BREAK_KEY = intPreferencesKey("short_break_duration")
    private val LONG_BREAK_KEY = intPreferencesKey("long_break_duration")
    private val DND_ENABLED_KEY = booleanPreferencesKey("dnd_enabled")

    val focusDurationSeconds: StateFlow<Int> = dataStore.data
        .map { prefs -> prefs[FOCUS_DURATION_KEY] ?: (25 * 60) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 25 * 60)

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as TimerService.LocalBinder
            timerService = binder.getService()
            serviceBound = true
            viewModelScope.launch {
                timerService?.timerState?.collect { state ->
                    _timerState.value = state
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            timerService = null
            serviceBound = false
        }
    }

    init {
        bindTimerService()
    }

    private fun bindTimerService() {
        val intent = Intent(context, TimerService::class.java)
        context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    fun startTimer() {
        viewModelScope.launch {
            val prefs = dataStore.data.first()
            val focusDuration = prefs[FOCUS_DURATION_KEY] ?: 25 * 60
            val shortBreak = prefs[SHORT_BREAK_KEY] ?: 5 * 60
            val longBreak = prefs[LONG_BREAK_KEY] ?: 15 * 60
            val dndEnabled = prefs[DND_ENABLED_KEY] ?: false

            val selectedTask = selectedTaskId.value?.let { taskRepository.getById(it) }

            if (dndEnabled) {
                enableDnd()
            }

            val intent = Intent(context, TimerService::class.java).apply {
                action = PomodoroApp.ACTION_START
                putExtra("task_id", selectedTask?.id ?: -1L)
                putExtra("task_name", selectedTask?.title)
                putExtra("focus_duration", focusDuration)
                putExtra("short_break", shortBreak)
                putExtra("long_break", longBreak)
            }
            context.startForegroundService(intent)
        }
    }

    fun pauseTimer() {
        if (serviceBound) {
            timerService?.pauseTimer()
        } else {
            val intent = Intent(context, TimerService::class.java).apply {
                action = PomodoroApp.ACTION_PAUSE
            }
            context.startService(intent)
        }
    }

    fun resumeTimer() {
        if (serviceBound) {
            timerService?.resumeTimer()
        } else {
            val intent = Intent(context, TimerService::class.java).apply {
                action = PomodoroApp.ACTION_RESUME
            }
            context.startService(intent)
        }
    }

    fun skipSession() {
        if (serviceBound) {
            timerService?.skipSession()
        } else {
            val intent = Intent(context, TimerService::class.java).apply {
                action = PomodoroApp.ACTION_SKIP
            }
            context.startService(intent)
        }
    }

    fun stopTimer() {
        disableDnd()
        if (serviceBound) {
            timerService?.stopTimer()
        } else {
            val intent = Intent(context, TimerService::class.java).apply {
                action = PomodoroApp.ACTION_STOP
            }
            context.startService(intent)
        }
    }

    fun logInterruption() {
        timerService?.logInterruption()
    }

    fun selectTask(taskId: Long?) {
        _selectedTaskId.value = taskId
        timerService?.let { service ->
            viewModelScope.launch {
                val task = taskId?.let { taskRepository.getById(it) }
                service.updateTaskInfo(task?.id, task?.title)
            }
        }
    }

    private fun enableDnd() {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.isNotificationPolicyAccessGranted) {
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        }
    }

    private fun disableDnd() {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.isNotificationPolicyAccessGranted) {
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
        }
    }

    override fun onCleared() {
        super.onCleared()
        if (serviceBound) {
            context.unbindService(serviceConnection)
            serviceBound = false
        }
    }
}
