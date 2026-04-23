package com.vilzku.todoapp

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.vilzku.todoapp.data.TodoDatabase
import com.vilzku.todoapp.data.TodoRepository
import com.vilzku.todoapp.worker.SelfHealingWorker
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@Config(sdk = [35])
@RunWith(RobolectricTestRunner::class)
class SelfHealingWorkerTest {

    private lateinit var context: Context
    private lateinit var database: TodoDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, TodoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        // Wire the in-memory DB into the singleton so the worker picks it up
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

    @Test
    fun `worker returns success when no tasks exist`() = runTest {
        val worker = TestListenableWorkerBuilder<SelfHealingWorker>(context).build()

        val result = worker.doWork()

        assertEquals(ListenableWorker.Result.success(), result)
    }

    @Test
    fun `worker returns success when active tasks exist`() = runTest {
        val dao = database.todoDao()
        val repo = TodoRepository(dao)
        repo.addTodo("Task 1")
        repo.addTodo("Task 2")

        val worker = TestListenableWorkerBuilder<SelfHealingWorker>(context).build()
        val result = worker.doWork()

        assertEquals(ListenableWorker.Result.success(), result)
    }

    @Test
    fun `worker posts notification for active task that has no active notification`() = runTest {
        val repo = TodoRepository(database.todoDao())
        repo.addTodo("Orphaned task")

        val worker = TestListenableWorkerBuilder<SelfHealingWorker>(context).build()
        worker.doWork()

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals(1, shadow.allNotifications.size)
    }

    @Test
    fun `worker posts one notification per active task that lacks an active notification`() = runTest {
        val repo = TodoRepository(database.todoDao())
        repo.addTodo("Task A")
        repo.addTodo("Task B")
        repo.addTodo("Task C")

        val worker = TestListenableWorkerBuilder<SelfHealingWorker>(context).build()
        worker.doWork()

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals(3, shadow.allNotifications.size)
    }
}
