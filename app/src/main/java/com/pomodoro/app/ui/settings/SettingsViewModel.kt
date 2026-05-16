package com.pomodoro.app.ui.settings

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsState(
    val focusDurationMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val dndEnabled: Boolean = false,
    val workEndHour: Int = 18,
    val workEndMinute: Int = 0,
    val workBoundaryEnabled: Boolean = false,
    val peakStartHour: Int = 9,
    val peakEndHour: Int = 12,
    val autoStartBreaks: Boolean = false,
    val autoStartPomodoros: Boolean = false,
    val longBreakInterval: Int = 4
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    application: Application,
    private val dataStore: DataStore<Preferences>
) : AndroidViewModel(application) {

    private val context = application.applicationContext

    companion object {
        val FOCUS_DURATION = intPreferencesKey("focus_duration")
        val SHORT_BREAK = intPreferencesKey("short_break_duration")
        val LONG_BREAK = intPreferencesKey("long_break_duration")
        val DND_ENABLED = booleanPreferencesKey("dnd_enabled")
        val WORK_END_HOUR = intPreferencesKey("work_end_hour")
        val WORK_END_MINUTE = intPreferencesKey("work_end_minute")
        val WORK_BOUNDARY_ENABLED = booleanPreferencesKey("work_boundary_enabled")
        val PEAK_START_HOUR = intPreferencesKey("peak_start_hour")
        val PEAK_END_HOUR = intPreferencesKey("peak_end_hour")
        val AUTO_START_BREAKS = booleanPreferencesKey("auto_start_breaks")
        val AUTO_START_POMODOROS = booleanPreferencesKey("auto_start_pomodoros")
        val LONG_BREAK_INTERVAL = intPreferencesKey("long_break_interval")
    }

    val settings: StateFlow<SettingsState> = dataStore.data.map { prefs ->
        SettingsState(
            focusDurationMinutes = (prefs[FOCUS_DURATION] ?: 25 * 60) / 60,
            shortBreakMinutes = (prefs[SHORT_BREAK] ?: 5 * 60) / 60,
            longBreakMinutes = (prefs[LONG_BREAK] ?: 15 * 60) / 60,
            dndEnabled = prefs[DND_ENABLED] ?: false,
            workEndHour = prefs[WORK_END_HOUR] ?: 18,
            workEndMinute = prefs[WORK_END_MINUTE] ?: 0,
            workBoundaryEnabled = prefs[WORK_BOUNDARY_ENABLED] ?: false,
            peakStartHour = prefs[PEAK_START_HOUR] ?: 9,
            peakEndHour = prefs[PEAK_END_HOUR] ?: 12,
            autoStartBreaks = prefs[AUTO_START_BREAKS] ?: false,
            autoStartPomodoros = prefs[AUTO_START_POMODOROS] ?: false,
            longBreakInterval = prefs[LONG_BREAK_INTERVAL] ?: 4
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsState())

    fun setFocusDuration(minutes: Int) {
        viewModelScope.launch {
            dataStore.edit { it[FOCUS_DURATION] = minutes * 60 }
        }
    }

    fun setShortBreak(minutes: Int) {
        viewModelScope.launch {
            dataStore.edit { it[SHORT_BREAK] = minutes * 60 }
        }
    }

    fun setLongBreak(minutes: Int) {
        viewModelScope.launch {
            dataStore.edit { it[LONG_BREAK] = minutes * 60 }
        }
    }

    fun setDndEnabled(enabled: Boolean) {
        viewModelScope.launch {
            dataStore.edit { it[DND_ENABLED] = enabled }
        }
    }

    fun setWorkEndTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            dataStore.edit {
                it[WORK_END_HOUR] = hour
                it[WORK_END_MINUTE] = minute
            }
        }
    }

    fun setWorkBoundaryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            dataStore.edit { it[WORK_BOUNDARY_ENABLED] = enabled }
        }
    }

    fun setPeakHours(startHour: Int, endHour: Int) {
        viewModelScope.launch {
            dataStore.edit {
                it[PEAK_START_HOUR] = startHour
                it[PEAK_END_HOUR] = endHour
            }
        }
    }

    fun setAutoStartBreaks(enabled: Boolean) {
        viewModelScope.launch {
            dataStore.edit { it[AUTO_START_BREAKS] = enabled }
        }
    }

    fun setAutoStartPomodoros(enabled: Boolean) {
        viewModelScope.launch {
            dataStore.edit { it[AUTO_START_POMODOROS] = enabled }
        }
    }

    fun setLongBreakInterval(interval: Int) {
        viewModelScope.launch {
            dataStore.edit { it[LONG_BREAK_INTERVAL] = interval.coerceIn(2, 8) }
        }
    }

    fun hasDndPermission(): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return nm.isNotificationPolicyAccessGranted
    }

    fun openDndSettings() {
        context.startActivity(
            Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
