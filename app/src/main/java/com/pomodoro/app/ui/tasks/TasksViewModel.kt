package com.pomodoro.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pomodoro.shared.data.model.Task
import com.pomodoro.shared.data.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val taskRepository: TaskRepository
) : ViewModel() {

    val tasks: StateFlow<List<Task>> = taskRepository.getAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _newTaskText = MutableStateFlow("")
    val newTaskText: StateFlow<String> = _newTaskText.asStateFlow()

    private val _newTaskPomodoros = MutableStateFlow(1)
    val newTaskPomodoros: StateFlow<Int> = _newTaskPomodoros.asStateFlow()

    private val _showAddDialog = MutableStateFlow(false)
    val showAddDialog: StateFlow<Boolean> = _showAddDialog.asStateFlow()

    fun onNewTaskTextChange(text: String) {
        _newTaskText.value = text
    }

    fun onNewTaskPomodorosChange(count: Int) {
        _newTaskPomodoros.value = count.coerceIn(1, 10)
    }

    fun openAddDialog() {
        _newTaskText.value = ""
        _newTaskPomodoros.value = 1
        _showAddDialog.value = true
    }

    fun dismissAddDialog() {
        _showAddDialog.value = false
    }

    fun addTask() {
        val title = _newTaskText.value.trim()
        if (title.isNotBlank()) {
            viewModelScope.launch {
                taskRepository.addTask(title, _newTaskPomodoros.value)
                _showAddDialog.value = false
                _newTaskText.value = ""
            }
        }
    }

    fun toggleComplete(task: Task) {
        viewModelScope.launch {
            if (task.isCompleted) {
                taskRepository.updateTask(task.copy(isCompleted = false, completedAt = null))
            } else {
                taskRepository.markCompleted(task.id)
            }
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            taskRepository.deleteTask(task)
        }
    }

    fun reorderTasks(from: Int, to: Int) {
        val currentTasks = tasks.value.toMutableList()
        if (from < 0 || to < 0 || from >= currentTasks.size || to >= currentTasks.size) return
        val moved = currentTasks.removeAt(from)
        currentTasks.add(to, moved)
        viewModelScope.launch {
            taskRepository.reorderTasks(currentTasks)
        }
    }

    fun clearCompleted() {
        viewModelScope.launch {
            taskRepository.clearCompleted()
        }
    }

    fun updateTask(task: Task, newTitle: String) {
        viewModelScope.launch {
            taskRepository.updateTask(task.copy(title = newTitle.trim()))
        }
    }
}
