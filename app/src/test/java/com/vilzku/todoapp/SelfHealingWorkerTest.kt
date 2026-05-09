package com.vilzku.todoapp

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.vilzku.todoapp.data.TodoDatabase
import com.vilzku.todoapp.data.TodoItem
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
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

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
        TodoDatabase.setInstanceForTesting(database)
        shadowOf(context.applicationContext as Application)
            .grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
    }

    @After
    fun tearDown() {
        TodoDatabase.resetForTesting()
        SelfHealingWorker.clock = Clock.systemDefaultZone()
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

    @Test
    fun `worker posts notification for task with null activeFrom`() = runTest {
        database.todoDao().insert(TodoItem(text = "No date task", activeFrom = null))

        val worker = TestListenableWorkerBuilder<SelfHealingWorker>(context).build()
        worker.doWork()

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals(1, shadow.allNotifications.size)
    }

    @Test
    fun `worker posts notification for task with past activeFrom`() = runTest {
        val yesterday = LocalDate.now().minusDays(1)
        database.todoDao().insert(TodoItem(text = "Past task", activeFrom = yesterday))

        val worker = TestListenableWorkerBuilder<SelfHealingWorker>(context).build()
        worker.doWork()

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals(1, shadow.allNotifications.size)
    }

    @Test
    fun `worker does NOT post notification for task with future activeFrom`() = runTest {
        val tomorrow = LocalDate.now().plusDays(1)
        database.todoDao().insert(TodoItem(text = "Future task", activeFrom = tomorrow))

        val worker = TestListenableWorkerBuilder<SelfHealingWorker>(context).build()
        worker.doWork()

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals(
            "Future task should not receive a notification from SelfHealingWorker",
            0,
            shadow.allNotifications.size,
        )
    }

    // --- 5 AM guard tests ---

    private fun fixedClockAt(time: LocalTime): Clock {
        val zone = ZoneId.systemDefault()
        val instant = ZonedDateTime.of(LocalDate.now(zone), time, zone).toInstant()
        return Clock.fixed(instant, zone)
    }

    @Test
    fun `worker does NOT post notification for same-day scheduled task before 5 AM`() = runTest {
        SelfHealingWorker.clock = fixedClockAt(LocalTime.of(4, 59))
        database.todoDao().insert(TodoItem(text = "Same-day task", activeFrom = LocalDate.now()))

        val worker = TestListenableWorkerBuilder<SelfHealingWorker>(context).build()
        worker.doWork()

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals(
            "Same-day task must not be notified before 05:00 — the alarm handles it",
            0,
            shadow.allNotifications.size,
        )
    }

    @Test
    fun `worker posts notification for same-day scheduled task at exactly 5 AM`() = runTest {
        SelfHealingWorker.clock = fixedClockAt(LocalTime.of(5, 0))
        database.todoDao().insert(TodoItem(text = "Same-day task", activeFrom = LocalDate.now()))

        val worker = TestListenableWorkerBuilder<SelfHealingWorker>(context).build()
        worker.doWork()

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals(
            "Same-day task should be healed at or after 05:00",
            1,
            shadow.allNotifications.size,
        )
    }

    @Test
    fun `worker posts notification for same-day scheduled task after 5 AM`() = runTest {
        SelfHealingWorker.clock = fixedClockAt(LocalTime.of(10, 0))
        database.todoDao().insert(TodoItem(text = "Same-day task", activeFrom = LocalDate.now()))

        val worker = TestListenableWorkerBuilder<SelfHealingWorker>(context).build()
        worker.doWork()

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals(
            "Same-day task should be healed after 05:00",
            1,
            shadow.allNotifications.size,
        )
    }

    @Test
    fun `worker posts notification for past activeFrom task regardless of time`() = runTest {
        SelfHealingWorker.clock = fixedClockAt(LocalTime.of(1, 0))
        val yesterday = LocalDate.now().minusDays(1)
        database.todoDao().insert(TodoItem(text = "Past task", activeFrom = yesterday))

        val worker = TestListenableWorkerBuilder<SelfHealingWorker>(context).build()
        worker.doWork()

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals(
            "Past-due task must always be healed, regardless of time of day",
            1,
            shadow.allNotifications.size,
        )
    }
}
