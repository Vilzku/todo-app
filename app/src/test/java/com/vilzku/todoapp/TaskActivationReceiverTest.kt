package com.vilzku.todoapp

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vilzku.todoapp.data.TodoDatabase
import com.vilzku.todoapp.data.TodoItem
import com.vilzku.todoapp.receiver.TaskActivationReceiver
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Verifies [TaskActivationReceiver] posts notifications for tasks matching today's date
 * and reschedules the next alarm via ShadowAlarmManager.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class TaskActivationReceiverTest {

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
    }

    @Test
    fun `activateTasks posts notifications for tasks with activeFrom equal to today`() = runTest {
        val today = LocalDate.now()
        database.todoDao().insert(TodoItem(text = "Today task 1", activeFrom = today))
        database.todoDao().insert(TodoItem(text = "Today task 2", activeFrom = today))
        // A future task that must NOT be activated
        database.todoDao().insert(TodoItem(text = "Future task", activeFrom = today.plusDays(5)))

        TaskActivationReceiver().activateTasks(context)

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals("Only today's tasks should be notified", 2, shadow.allNotifications.size)
    }

    @Test
    fun `activateTasks does not post notifications when no tasks match today`() = runTest {
        val tomorrow = LocalDate.now().plusDays(1)
        database.todoDao().insert(TodoItem(text = "Tomorrow task", activeFrom = tomorrow))

        TaskActivationReceiver().activateTasks(context)

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals(0, shadow.allNotifications.size)
    }

    @Test
    fun `activateTasks reschedules the next alarm after activation`() = runTest {
        val today = LocalDate.now()
        val nextDate = today.plusDays(3)
        database.todoDao().insert(TodoItem(text = "Today task", activeFrom = today))
        database.todoDao().insert(TodoItem(text = "Future task", activeFrom = nextDate))

        TaskActivationReceiver().activateTasks(context)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = shadowOf(alarmManager)
        // After activation, a new alarm should be set for the next pending date
        assertEquals(
            "Alarm should be rescheduled for the next pending date",
            1,
            shadowAlarm.scheduledAlarms.size,
        )
    }

    @Test
    fun `activateTasks does not reschedule alarm when no future tasks remain`() = runTest {
        val today = LocalDate.now()
        database.todoDao().insert(TodoItem(text = "Only today task", activeFrom = today))

        TaskActivationReceiver().activateTasks(context)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = shadowOf(alarmManager)
        assertEquals(
            "No alarm should be set when no future tasks remain",
            0,
            shadowAlarm.scheduledAlarms.size,
        )
    }
}
