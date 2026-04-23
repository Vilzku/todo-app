package com.vilzku.todoapp.data

import kotlinx.coroutines.flow.Flow

class TodoRepository(private val dao: TodoDao) {

    val activeTodos: Flow<List<TodoItem>> = dao.getActiveTodosFlow()

    val doneTodos: Flow<List<TodoItem>> = dao.getDoneTasksFlow()

    suspend fun getActiveTodos(): List<TodoItem> =
        dao.getTodosByStatus(TaskStatus.ACTIVE)

    suspend fun addTodo(text: String): Long =
        dao.insert(TodoItem(text = text))

    suspend fun completeTask(id: Long) =
        dao.markDone(id, System.currentTimeMillis())
}

