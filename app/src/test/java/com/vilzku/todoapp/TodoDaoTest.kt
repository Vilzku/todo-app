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
import org.junit.Assert.assertNotNull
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

    // -----------------------------------------------------------------------
    // 7.2 — getDoneTasksFlow returns only DONE tasks ordered by completedAt DESC
    // -----------------------------------------------------------------------

    @Test
    fun `getDoneTasksFlow returns only DONE tasks ordered by completedAt DESC`() = runTest {
        // Insert two tasks with specific completedAt timestamps via markDone
        val id1 = dao.insert(TodoItem(text = "Task A", createdAt = 1000L))
        val id2 = dao.insert(TodoItem(text = "Task B", createdAt = 2000L))
        val id3 = dao.insert(TodoItem(text = "Task C (active)"))

        dao.markDone(id1, completedAt = 5000L)
        dao.markDone(id2, completedAt = 8000L) // completed later → should appear first

        val doneTasks = dao.getDoneTasksFlow().first()

        // Only DONE tasks returned, not the active one
        assertEquals(2, doneTasks.size)
        doneTasks.forEach { assertEquals(TaskStatus.DONE, it.status) }

        // Ordered completedAt DESC: Task B (8000) before Task A (5000)
        assertEquals("Task B", doneTasks[0].text)
        assertEquals("Task A", doneTasks[1].text)

        // Active task not included
        assertTrue(doneTasks.none { it.id == id3 })
    }

    // -----------------------------------------------------------------------
    // 7.3 — inserting a task sets a non-zero createdAt
    // -----------------------------------------------------------------------

    @Test
    fun `inserting a task sets a non-zero createdAt`() = runTest {
        val before = System.currentTimeMillis()
        val id = dao.insert(TodoItem(text = "Track creation time"))
        val after = System.currentTimeMillis()

        val tasks = dao.getTodosByStatus(TaskStatus.ACTIVE)
        val task = tasks.first { it.id == id }

        assertTrue("createdAt should be > 0", task.createdAt > 0L)
        assertTrue("createdAt should be within test window", task.createdAt in before..after)
    }

    // -----------------------------------------------------------------------
    // 7.4 — marking a task DONE sets a non-null completedAt
    // -----------------------------------------------------------------------

    @Test
    fun `marking a task DONE sets a non-null completedAt`() = runTest {
        val id = dao.insert(TodoItem(text = "Finish project"))

        val before = System.currentTimeMillis()
        dao.markDone(id, System.currentTimeMillis())
        val after = System.currentTimeMillis()

        val doneTasks = dao.getTodosByStatus(TaskStatus.DONE)
        val task = doneTasks.first { it.id == id }

        assertNotNull("completedAt should not be null after markDone", task.completedAt)
        assertTrue("completedAt should be within test window", task.completedAt!! in before..after)
    }
}
