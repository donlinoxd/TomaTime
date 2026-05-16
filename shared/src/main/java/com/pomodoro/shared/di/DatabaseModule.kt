package com.pomodoro.shared.di

import android.content.Context
import androidx.room.Room
import com.pomodoro.shared.data.db.AppDatabase
import com.pomodoro.shared.data.db.dao.InterruptionDao
import com.pomodoro.shared.data.db.dao.SessionDao
import com.pomodoro.shared.data.db.dao.TaskDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        ).build()
    }

    @Provides
    fun provideSessionDao(db: AppDatabase): SessionDao = db.sessionDao()

    @Provides
    fun provideTaskDao(db: AppDatabase): TaskDao = db.taskDao()

    @Provides
    fun provideInterruptionDao(db: AppDatabase): InterruptionDao = db.interruptionDao()
}
