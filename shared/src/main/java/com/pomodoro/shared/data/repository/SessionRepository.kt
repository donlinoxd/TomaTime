package com.pomodoro.shared.data.repository

import com.pomodoro.shared.data.db.dao.InterruptionDao
import com.pomodoro.shared.data.db.dao.SessionDao
import com.pomodoro.shared.data.model.Interruption
import com.pomodoro.shared.data.model.Session
import com.pomodoro.shared.data.model.SessionType
import kotlinx.coroutines.flow.Flow
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionRepository @Inject constructor(
    private val sessionDao: SessionDao,
    private val interruptionDao: InterruptionDao
) {

    fun getAllSessions(): Flow<List<Session>> = sessionDao.getAllSessions()

    fun getTodaySessions(): Flow<List<Session>> {
        val (start, end) = todayRange()
        return sessionDao.getSessionsForDay(start, end)
    }

    fun getWeekSessions(): Flow<List<Session>> {
        val weekStart = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return sessionDao.getSessionsForWeek(weekStart)
    }

    fun countCompletedFocusToday(): Flow<Int> {
        val (start, end) = todayRange()
        return sessionDao.countCompletedFocusToday(SessionType.FOCUS, start, end)
    }

    suspend fun saveSession(session: Session): Long = sessionDao.insert(session)

    suspend fun updateSession(session: Session) = sessionDao.update(session)

    suspend fun logInterruption(sessionId: Long, note: String = "") {
        interruptionDao.insert(Interruption(sessionId = sessionId, note = note))
    }

    fun getTodayInterruptions(): Flow<List<Interruption>> {
        val (start, end) = todayRange()
        return interruptionDao.getForDay(start, end)
    }

    fun countTodayInterruptions(): Flow<Int> {
        val (start, end) = todayRange()
        return interruptionDao.countForDay(start, end)
    }

    fun getSessionInterruptions(sessionId: Long): Flow<List<Interruption>> =
        interruptionDao.getForSession(sessionId)

    private fun todayRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        val end = start + 24 * 60 * 60 * 1000L
        return start to end
    }
}
