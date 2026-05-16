package com.pomodoro.shared.data.db.dao

import androidx.room.*
import com.pomodoro.shared.data.model.Interruption
import kotlinx.coroutines.flow.Flow

@Dao
interface InterruptionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(interruption: Interruption): Long

    @Delete
    suspend fun delete(interruption: Interruption)

    @Query("SELECT * FROM interruptions WHERE sessionId = :sessionId ORDER BY timestamp DESC")
    fun getForSession(sessionId: Long): Flow<List<Interruption>>

    @Query("SELECT * FROM interruptions WHERE timestamp >= :dayStart AND timestamp < :dayEnd ORDER BY timestamp DESC")
    fun getForDay(dayStart: Long, dayEnd: Long): Flow<List<Interruption>>

    @Query("SELECT COUNT(*) FROM interruptions WHERE timestamp >= :dayStart AND timestamp < :dayEnd")
    fun countForDay(dayStart: Long, dayEnd: Long): Flow<Int>

    @Query("SELECT * FROM interruptions ORDER BY timestamp DESC LIMIT :limit")
    fun getRecent(limit: Int = 50): Flow<List<Interruption>>
}
