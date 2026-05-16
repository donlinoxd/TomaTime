package com.pomodoro.shared.data.repository

import com.pomodoro.shared.data.db.dao.TaskDao
import com.pomodoro.shared.data.model.Task
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepository @Inject constructor(
    private val taskDao: TaskDao
) {

    fun getActiveTasks(): Flow<List<Task>> = taskDao.getActiveTasks()

    fun getAllTasks(): Flow<List<Task>> = taskDao.getAllTasks()

    suspend fun addTask(title: String, estimatedPomodoros: Int = 1): Long {
        val task = Task(
            title = title.trim(),
            estimatedPomodoros = estimatedPomodoros,
            sortOrder = System.currentTimeMillis().toInt()
        )
        return taskDao.insert(task)
    }

    suspend fun updateTask(task: Task) = taskDao.update(task)

    suspend fun deleteTask(task: Task) = taskDao.delete(task)

    suspend fun markCompleted(id: Long) = taskDao.markCompleted(id)

    suspend fun incrementPomodoros(id: Long) = taskDao.incrementPomodoros(id)

    suspend fun reorderTasks(tasks: List<Task>) {
        tasks.forEachIndexed { index, task ->
            taskDao.update(task.copy(sortOrder = index))
        }
    }

    suspend fun clearCompleted() = taskDao.deleteCompletedTasks()

    suspend fun getById(id: Long): Task? = taskDao.getById(id)
}
