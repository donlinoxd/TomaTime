package com.pomodoro.shared.data.db.dao

import androidx.room.*
import com.pomodoro.shared.data.model.Session
import com.pomodoro.shared.data.model.SessionType
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: Session): Long

    @Update
    suspend fun update(session: Session)

    @Delete
    suspend fun delete(session: Session)

    @Query("SELECT * FROM sessions ORDER BY startTime DESC")
    fun getAllSessions(): Flow<List<Session>>

    @Query("SELECT * FROM sessions WHERE startTime >= :dayStart AND startTime < :dayEnd ORDER BY startTime DESC")
    fun getSessionsForDay(dayStart: Long, dayEnd: Long): Flow<List<Session>>

    @Query("SELECT * FROM sessions WHERE startTime >= :weekStart ORDER BY startTime DESC")
    fun getSessionsForWeek(weekStart: Long): Flow<List<Session>>

    @Query("SELECT COUNT(*) FROM sessions WHERE type = :type AND startTime >= :dayStart AND startTime < :dayEnd")
    fun countCompletedFocusToday(type: SessionType, dayStart: Long, dayEnd: Long): Flow<Int>

    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun getById(id: Long): Session?

    @Query("DELETE FROM sessions WHERE startTime < :before")
    suspend fun deleteOlderThan(before: Long)
}
