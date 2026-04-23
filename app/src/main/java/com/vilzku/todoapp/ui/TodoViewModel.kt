package com.vilzku.todoapp.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vilzku.todoapp.data.TodoDatabase
import com.vilzku.todoapp.data.TodoItem
import com.vilzku.todoapp.data.TodoRepository
import com.vilzku.todoapp.notification.AlarmScheduler
import com.vilzku.todoapp.notification.NotificationHelper
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class TodoViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TodoRepository
    private val notificationHelper: NotificationHelper

    /** Tasks that are currently visible: activeFrom IS NULL OR activeFrom <= today. */
    val activeTodos: StateFlow<List<TodoItem>>

    /** Tasks with a future activeFrom — shown in the Upcoming section. */
    val scheduledTodos: StateFlow<List<TodoItem>>

    val doneTasksFlow: StateFlow<List<TodoItem>>

    init {
        val dao = TodoDatabase.getDatabase(application).todoDao()
        repository = TodoRepository(dao)
        notificationHelper = NotificationHelper(application)

        activeTodos = repository.visibleActiveTodos
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

        scheduledTodos = repository.scheduledTodos
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

        doneTasksFlow = repository.doneTodos
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    }

    fun addTask(
        text: String,
        activeFrom: LocalDate? = null,
        deadline: LocalDate? = null,
    ) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val id = repository.addTodo(text.trim(), activeFrom = activeFrom, deadline = deadline)
            val today = LocalDate.now()
            val isFuture = activeFrom != null && activeFrom.isAfter(today)
            if (!isFuture) {
                // Only post the notification immediately if the task is visible today
                val item = TodoItem(
                    id = id,
                    text = text.trim(),
                    activeFrom = activeFrom,
                    deadline = deadline,
                )
                notificationHelper.showNotification(item)
            } else {
                // Schedule the alarm for the future activation date
                AlarmScheduler.scheduleNextAlarm(getApplication(), viewModelScope)
            }
        }
    }

    fun completeTask(item: TodoItem) {
        viewModelScope.launch {
            repository.completeTask(item.id)
            notificationHelper.cancelNotification(item.id)
            // Recalculate the next alarm in case the completed task had a future activeFrom
            AlarmScheduler.scheduleNextAlarm(getApplication(), viewModelScope)
        }
    }

    /** Re-emits notifications for all currently-visible active tasks (called on app open). */
    fun syncNotifications() {
        viewModelScope.launch {
            val visibleTasks = repository.getVisibleActiveTodos()
            val activeIds = notificationHelper.getActiveNotificationIds()
            visibleTasks.forEach { task ->
                if (task.id.toInt() !in activeIds) {
                    notificationHelper.showNotification(task)
                }
            }
        }
    }
}
