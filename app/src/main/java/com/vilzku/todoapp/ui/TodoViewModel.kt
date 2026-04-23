package com.vilzku.todoapp.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vilzku.todoapp.data.TodoDatabase
import com.vilzku.todoapp.data.TodoItem
import com.vilzku.todoapp.data.TodoRepository
import com.vilzku.todoapp.notification.NotificationHelper
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TodoViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TodoRepository
    private val notificationHelper: NotificationHelper

    val activeTodos: StateFlow<List<TodoItem>>
    val doneTasksFlow: StateFlow<List<TodoItem>>

    init {
        val dao = TodoDatabase.getDatabase(application).todoDao()
        repository = TodoRepository(dao)
        notificationHelper = NotificationHelper(application)

        activeTodos = repository.activeTodos
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

        doneTasksFlow = repository.doneTodos
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    }

    fun addTask(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val id = repository.addTodo(text.trim())
            val item = TodoItem(id = id, text = text.trim())
            notificationHelper.showNotification(item)
        }
    }

    fun completeTask(item: TodoItem) {
        viewModelScope.launch {
            repository.completeTask(item.id)
            notificationHelper.cancelNotification(item.id)
        }
    }

    /** Re-emits notifications for all active tasks (called on app open). */
    fun syncNotifications() {
        viewModelScope.launch {
            val activeTasks = repository.getActiveTodos()
            val activeIds = notificationHelper.getActiveNotificationIds()
            activeTasks.forEach { task ->
                if (task.id.toInt() !in activeIds) {
                    notificationHelper.showNotification(task)
                }
            }
        }
    }
}

