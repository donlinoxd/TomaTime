package com.pomodoro.app.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pomodoro.shared.data.model.Session
import com.pomodoro.shared.data.model.SessionStatus
import com.pomodoro.shared.data.model.SessionType
import com.pomodoro.shared.data.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import java.util.Calendar
import javax.inject.Inject

data class DayStats(
    val focusMinutes: Int,
    val completedSessions: Int,
    val interruptions: Int,
    val focusScore: Int
)

data class StatsUiState(
    val todayStats: DayStats = DayStats(0, 0, 0, 0),
    val weekSessions: List<Session> = emptyList(),
    val recentSessions: List<Session> = emptyList(),
    val weeklyFocusMinutes: Int = 0,
    val weeklyCompletedSessions: Int = 0,
    val todayInterruptions: Int = 0
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val sessionRepository: SessionRepository
) : ViewModel() {

    val uiState: StateFlow<StatsUiState> = combine(
        sessionRepository.getTodaySessions(),
        sessionRepository.getWeekSessions(),
        sessionRepository.countTodayInterruptions()
    ) { todaySessions, weekSessions, todayInterruptions ->
        val completedFocus = todaySessions.filter {
            it.type == SessionType.FOCUS && it.status == SessionStatus.COMPLETED
        }
        val focusMinutes = completedFocus.sumOf { it.durationSeconds } / 60

        // Check if user had sessions yesterday (for streak bonus)
        val yesterdayStart = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val yesterdayEnd = yesterdayStart + 86400000L
        val hadSessionsYesterday = weekSessions.any {
            it.startTime in yesterdayStart until yesterdayEnd &&
            it.type == SessionType.FOCUS && it.status == SessionStatus.COMPLETED
        }
        val focusScore = calculateFocusScore(completedFocus.size, todayInterruptions, hadSessionsYesterday)

        val weekCompletedFocus = weekSessions.filter {
            it.type == SessionType.FOCUS && it.status == SessionStatus.COMPLETED
        }
        val weeklyMinutes = weekCompletedFocus.sumOf { it.durationSeconds } / 60

        StatsUiState(
            todayStats = DayStats(
                focusMinutes = focusMinutes,
                completedSessions = completedFocus.size,
                interruptions = todayInterruptions,
                focusScore = focusScore
            ),
            weekSessions = weekSessions,
            recentSessions = todaySessions.take(10),
            weeklyFocusMinutes = weeklyMinutes,
            weeklyCompletedSessions = weekCompletedFocus.size,
            todayInterruptions = todayInterruptions
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StatsUiState())

    private fun calculateFocusScore(
        completedSessions: Int,
        interruptions: Int,
        hadSessionsYesterday: Boolean
    ): Int {
        val base              = completedSessions * 25
        val interruptionPenalty = interruptions * 5
        val streakBonus       = if (hadSessionsYesterday && completedSessions > 0) 20 else 0
        return (base - interruptionPenalty + streakBonus).coerceAtLeast(0)
    }

    fun getWeeklyData(): List<Pair<String, Int>> {
        val sessions = uiState.value.weekSessions
        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        return days.mapIndexed { index, dayLabel ->
            val dayStart = cal.timeInMillis + index * 86400000L
            val dayEnd = dayStart + 86400000L
            val daySessions = sessions.filter { s ->
                s.startTime >= dayStart && s.startTime < dayEnd &&
                        s.type == SessionType.FOCUS && s.status == SessionStatus.COMPLETED
            }
            val minutes = daySessions.sumOf { it.durationSeconds } / 60
            dayLabel to minutes
        }
    }
}
