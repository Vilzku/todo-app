package com.vilzku.todoapp.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {

    @Query("SELECT * FROM todo_items WHERE status = 'ACTIVE' ORDER BY id DESC")
    fun getActiveTodosFlow(): Flow<List<TodoItem>>

    @Query("SELECT * FROM todo_items WHERE status = 'DONE' ORDER BY completedAt DESC")
    fun getDoneTasksFlow(): Flow<List<TodoItem>>

    @Query("SELECT * FROM todo_items WHERE status = :status ORDER BY id DESC")
    suspend fun getTodosByStatus(status: TaskStatus): List<TodoItem>

    @Insert
    suspend fun insert(todoItem: TodoItem): Long

    @Update
    suspend fun update(todoItem: TodoItem)

    @Query("UPDATE todo_items SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: TaskStatus)

    @Query("UPDATE todo_items SET status = 'DONE', completedAt = :completedAt WHERE id = :id")
    suspend fun markDone(id: Long, completedAt: Long)
}

