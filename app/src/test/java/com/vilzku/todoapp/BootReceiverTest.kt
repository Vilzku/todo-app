package com.vilzku.todoapp

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vilzku.todoapp.data.TodoDatabase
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
    fun `receiver ignores intents other than BOOT_COMPLETED`() {
        // Synchronous: the action guard is the first line of onReceive, no async work is started.
        BootReceiver().onReceive(context, Intent("SOME_UNRELATED_ACTION"))

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals(0, shadow.allNotifications.size)
    }

    @Test
    fun `receiver posts no notifications when no active tasks exist`() = runTest {
        // Call the extracted suspend function directly — no Thread.sleep required.
        BootReceiver().reEmitActiveNotifications(context)

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals(0, shadow.allNotifications.size)
    }

    @Test
    fun `receiver re-emits one notification per active task`() = runTest {
        val repo = TodoRepository(database.todoDao())
        repo.addTodo("Buy groceries")
        repo.addTodo("Call dentist")

        // Call the extracted suspend function directly — no Thread.sleep required.
        BootReceiver().reEmitActiveNotifications(context)

        val shadow = shadowOf(context.getSystemService(NotificationManager::class.java))
        assertEquals(2, shadow.allNotifications.size)
    }
}
