package com.vilzku.todoapp

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vilzku.todoapp.data.TaskStatus
import com.vilzku.todoapp.data.TodoDao
import com.vilzku.todoapp.data.TodoDatabase
import com.vilzku.todoapp.data.TodoItem
import com.vilzku.todoapp.data.TodoRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(sdk = [35])
@RunWith(RobolectricTestRunner::class)
class TodoDaoTest {

    private lateinit var database: TodoDatabase
    private lateinit var dao: TodoDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, TodoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.todoDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `insert task and retrieve it as ACTIVE`() = runTest {
        val item = TodoItem(text = "Buy groceries")
        dao.insert(item)

        val activeTasks = dao.getTodosByStatus(TaskStatus.ACTIVE)

        assertEquals(1, activeTasks.size)
        assertEquals("Buy groceries", activeTasks[0].text)
        assertEquals(TaskStatus.ACTIVE, activeTasks[0].status)
    }

    @Test
    fun `inserted task gets an auto-generated id greater than zero`() = runTest {
        val id = dao.insert(TodoItem(text = "Task with auto id"))

        assertTrue(id > 0)
    }

    @Test
    fun `completing a task removes it from ACTIVE list`() = runTest {
        val id = dao.insert(TodoItem(text = "Finish report"))
        dao.updateStatus(id, TaskStatus.DONE)

        val activeTasks = dao.getTodosByStatus(TaskStatus.ACTIVE)

        assertTrue(activeTasks.isEmpty())
    }

    @Test
    fun `completed task appears in DONE list`() = runTest {
        val id = dao.insert(TodoItem(text = "Walk the dog"))
        dao.updateStatus(id, TaskStatus.DONE)

        val doneTasks = dao.getTodosByStatus(TaskStatus.DONE)

        assertEquals(1, doneTasks.size)
        assertEquals(TaskStatus.DONE, doneTasks[0].status)
    }

    @Test
    fun `active todos Flow emits only ACTIVE tasks`() = runTest {
        dao.insert(TodoItem(text = "Active task"))
        val doneId = dao.insert(TodoItem(text = "Done task"))
        dao.updateStatus(doneId, TaskStatus.DONE)

        val activeTasks = dao.getActiveTodosFlow().first()

        assertEquals(1, activeTasks.size)
        assertEquals("Active task", activeTasks[0].text)
    }

    @Test
    fun `repository addTodo persists task and returns valid id`() = runTest {
        val repo = TodoRepository(dao)

        val id = repo.addTodo("Call the doctor")

        assertTrue(id > 0)
        val active = repo.getActiveTodos()
        assertEquals(1, active.size)
        assertEquals("Call the doctor", active[0].text)
    }

    @Test
    fun `repository completeTask transitions status to DONE`() = runTest {
        val repo = TodoRepository(dao)
        val id = repo.addTodo("Submit tax return")

        repo.completeTask(id)

        val active = repo.getActiveTodos()
        assertTrue(active.isEmpty())
    }
}
