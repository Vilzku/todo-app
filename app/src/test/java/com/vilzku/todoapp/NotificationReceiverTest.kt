package com.vilzku.todoapp

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vilzku.todoapp.data.TaskStatus
import com.vilzku.todoapp.data.TodoDatabase
import com.vilzku.todoapp.data.TodoRepository
import com.vilzku.todoapp.notification.NotificationHelper
import com.vilzku.todoapp.receiver.NotificationReceiver
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Robolectric tests for [NotificationReceiver], covering the
 * "Completing a task" scenario from task-lifecycle/spec.md:
 *   WHEN the user clicks "Complete" on a notification
 *   THEN the task status is updated to DONE in the database
 *   THEN the associated notification is removed
 */
@Config(sdk = [35])
@RunWith(RobolectricTestRunner::class)
class NotificationReceiverTest {

    private lateinit var context: Context
    private lateinit var database: TodoDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, TodoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        TodoDatabase.setInstanceForTesting(database)
        // POST_NOTIFICATIONS is a runtime permission on API 33+; grant it so
        // DefaultNotificationPublisher.showNotification() doesn't return early.
        shadowOf(context.applicationContext as Application)
            .grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
    }

    @After
    fun tearDown() {
        TodoDatabase.resetForTesting()
    }

    // ── Spec scenario: "Completing a task" ────────────────────────────────────

    @Test
    fun `completeTask transitions task status to DONE`() = runTest {
        val repo = TodoRepository(database.todoDao())
        val taskId = repo.addTodo("Write unit tests")

        NotificationReceiver().completeTask(context, taskId)

        val activeTasks = repo.getActiveTodos()
        assertTrue("Task should no longer appear in ACTIVE list", activeTasks.isEmpty())

        val doneTasks = database.todoDao().getTodosByStatus(TaskStatus.DONE)
        assertEquals(1, doneTasks.size)
        assertEquals(TaskStatus.DONE, doneTasks[0].status)
    }

    @Test
    fun `completeTask cancels the associated notification`() = runTest {
        val repo = TodoRepository(database.todoDao())
        val taskId = repo.addTodo("Walk the dog")

        // Post the notification first, simulating the state when a user sees the task.
        val item = repo.getActiveTodos().first()
        NotificationHelper(context).showNotification(item)

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals("Notification should exist before completing", 1, shadow.allNotifications.size)

        NotificationReceiver().completeTask(context, taskId)

        assertEquals("Notification should be cancelled after completing", 0, shadow.allNotifications.size)
    }

    @Test
    fun `completeTask only cancels the target notification, leaving others intact`() = runTest {
        val repo = TodoRepository(database.todoDao())
        val helper = NotificationHelper(context)

        val id1 = repo.addTodo("Task A")
        val id2 = repo.addTodo("Task B")
        repo.getActiveTodos().forEach { helper.showNotification(it) }

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals(2, shadow.allNotifications.size)

        NotificationReceiver().completeTask(context, id1)

        assertEquals("Only the completed task's notification should be removed", 1, shadow.allNotifications.size)
        // id1's notification must be gone; id2's must still be present.
        assertNull("Completed task notification should be cancelled", shadow.getNotification(id1.toInt()))
        assertNotNull("Other task notification should remain", shadow.getNotification(id2.toInt()))
    }

    // ── Guard / edge-case tests ────────────────────────────────────────────────

    @Test
    fun `receiver ignores unknown actions`() {
        // Synchronous: action guard is the first line, no async work is started.
        NotificationReceiver().onReceive(context, Intent("UNKNOWN_ACTION").apply {
            putExtra(NotificationReceiver.EXTRA_TASK_ID, 1L)
        })

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals(0, shadow.allNotifications.size)
    }

    @Test
    fun `receiver ignores intents missing a task id`() {
        // Should not crash — the -1 sentinel guard must be in place.
        NotificationReceiver().onReceive(
            context,
            Intent(NotificationReceiver.ACTION_COMPLETE_TASK) // no EXTRA_TASK_ID
        )
    }
}
