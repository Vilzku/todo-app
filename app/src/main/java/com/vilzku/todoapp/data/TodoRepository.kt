package com.vilzku.todoapp.data

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class TodoRepository(private val dao: TodoDao) {

    private val today: String get() = LocalDate.now().toString()

    val activeTodos: Flow<List<TodoItem>> = dao.getActiveTodosFlow()

    val visibleActiveTodos: Flow<List<TodoItem>> get() = dao.getVisibleActiveTodosFlow(today)

    val scheduledTodos: Flow<List<TodoItem>> get() = dao.getScheduledTodosFlow(today)

    val doneTodos: Flow<List<TodoItem>> = dao.getDoneTasksFlow()

    suspend fun getActiveTodos(): List<TodoItem> =
        dao.getTodosByStatus(TaskStatus.ACTIVE)

    suspend fun getVisibleActiveTodos(): List<TodoItem> =
        dao.getVisibleActiveTodosFlow(today).first()

    suspend fun getNextActivationDate(): String? = dao.getNextActivationDate(today)

    suspend fun getTasksForActivationOnDate(date: String): List<TodoItem> =
        dao.getTasksForActivationOnDate(date)

    suspend fun addTodo(
        text: String,
        activeFrom: LocalDate? = null,
        deadline: LocalDate? = null,
    ): Long = dao.insert(TodoItem(text = text, activeFrom = activeFrom, deadline = deadline))

    suspend fun completeTask(id: Long) =
        dao.markDone(id, System.currentTimeMillis())
}
