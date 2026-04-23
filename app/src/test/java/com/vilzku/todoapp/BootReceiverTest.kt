package com.vilzku.todoapp

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vilzku.todoapp.data.TodoDatabase
import com.vilzku.todoapp.data.TodoItem
import com.vilzku.todoapp.data.TodoRepository
import com.vilzku.todoapp.receiver.BootReceiver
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

@Config(sdk = [35])
@RunWith(RobolectricTestRunner::class)
class BootReceiverTest {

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
    fun `receiver ignores intents other than BOOT_COMPLETED`() {
        BootReceiver().onReceive(context, Intent("SOME_UNRELATED_ACTION"))

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals(0, shadow.allNotifications.size)
    }

    @Test
    fun `receiver posts no notifications when no active tasks exist`() = runTest {
        BootReceiver().reEmitActiveNotifications(context)

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals(0, shadow.allNotifications.size)
    }

    @Test
    fun `receiver re-emits one notification per active task`() = runTest {
        val repo = TodoRepository(database.todoDao())
        repo.addTodo("Buy groceries")
        repo.addTodo("Call dentist")

        BootReceiver().reEmitActiveNotifications(context)

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals(2, shadow.allNotifications.size)
    }

    @Test
    fun `receiver does NOT post notifications for tasks with a future activeFrom`() = runTest {
        val tomorrow = LocalDate.now().plusDays(1)
        database.todoDao().insert(TodoItem(text = "Future task", activeFrom = tomorrow))
        database.todoDao().insert(TodoItem(text = "Current task", activeFrom = null))

        BootReceiver().reEmitActiveNotifications(context)

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        // Only the current task (no activeFrom) gets notified, not the future one
        assertEquals(1, shadow.allNotifications.size)
    }

    @Test
    fun `receiver schedules alarm when future scheduled tasks exist after reboot`() = runTest {
        val futureDate = LocalDate.now().plusDays(5)
        database.todoDao().insert(TodoItem(text = "Scheduled task", activeFrom = futureDate))

        BootReceiver().reEmitActiveNotifications(context)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = shadowOf(alarmManager)
        assertEquals(
            "Alarm should be scheduled for future task after reboot",
            1,
            shadowAlarm.scheduledAlarms.size,
        )
    }

    @Test
    fun `receiver does not schedule alarm when no future tasks exist`() = runTest {
        database.todoDao().insert(TodoItem(text = "Current task", activeFrom = null))

        BootReceiver().reEmitActiveNotifications(context)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = shadowOf(alarmManager)
        assertEquals(
            "No alarm should be set when there are no future tasks",
            0,
            shadowAlarm.scheduledAlarms.size,
        )
    }
}
