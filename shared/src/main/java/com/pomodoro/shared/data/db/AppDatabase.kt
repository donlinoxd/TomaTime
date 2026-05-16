package com.pomodoro.shared.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.pomodoro.shared.data.db.dao.InterruptionDao
import com.pomodoro.shared.data.db.dao.SessionDao
import com.pomodoro.shared.data.db.dao.TaskDao
import com.pomodoro.shared.data.model.Interruption
import com.pomodoro.shared.data.model.Session
import com.pomodoro.shared.data.model.Task

@Database(
    entities = [Session::class, Task::class, Interruption::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    abstract fun taskDao(): TaskDao
    abstract fun interruptionDao(): InterruptionDao

    companion object {
        const val DATABASE_NAME = "pomodoro_db"
    }
}
