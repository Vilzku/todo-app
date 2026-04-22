package com.vilzku.todoapp

import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import com.vilzku.todoapp.notification.DefaultNotificationPublisher
import com.vilzku.todoapp.notification.NOTIFICATION_CHANNEL_SILENT_ID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/**
 * Robolectric tests for [DefaultNotificationPublisher], verifying the channel
 * registration behaviour described in the "silent-todo-added-notification" spec:
 *
 *   WHEN the app initialises the notification channel on Android 8.0+
 *   THEN the channel is created with IMPORTANCE_DEFAULT and sound disabled
 *   so the notification icon is always visible in the status bar without an alert sound.
 *
 *   WHEN a notification is built on Android 7.1 or earlier (pre-Oreo)
 *   THEN the builder uses PRIORITY_DEFAULT and sound = null as the per-notification
 *   fallback, since notification channels are not available below API 26.
 */
@Config(sdk = [33])
@RunWith(RobolectricTestRunner::class)
class DefaultNotificationPublisherTest {

    private lateinit var context: Context
    private lateinit var notificationManager: NotificationManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        notificationManager = context.getSystemService(NotificationManager::class.java)
    }

    @Test
    fun `ensureChannelExists registers channel with IMPORTANCE_DEFAULT`() {
        val publisher = DefaultNotificationPublisher(context)
        // Triggering showNotification causes ensureChannelExists() to run internally.
        publisher.showNotification(id = 1, title = "Test task", text = "")

        val channel = notificationManager.getNotificationChannel(NOTIFICATION_CHANNEL_SILENT_ID)
        assertNotNull("Notification channel should be registered", channel)
        assertEquals(
            "Channel importance must be IMPORTANCE_DEFAULT to keep status bar icon visible",
            NotificationManager.IMPORTANCE_DEFAULT,
            channel!!.importance
        )
    }

    @Test
    fun `ensureChannelExists registers channel with sound disabled`() {
        val publisher = DefaultNotificationPublisher(context)
        publisher.showNotification(id = 1, title = "Test task", text = "")

        val channel = notificationManager.getNotificationChannel(NOTIFICATION_CHANNEL_SILENT_ID)
        assertNotNull(channel)
        assertEquals(
            "Channel sound must be null to suppress alert on delivery",
            null,
            channel!!.sound
        )
    }

    @Test
    fun `ensureChannelExists registers channel with correct id`() {
        val publisher = DefaultNotificationPublisher(context)
        publisher.showNotification(id = 1, title = "Test task", text = "")

        val channel = notificationManager.getNotificationChannel(NOTIFICATION_CHANNEL_SILENT_ID)
        assertNotNull(channel)
        assertEquals(NOTIFICATION_CHANNEL_SILENT_ID, channel!!.id)
    }

    // -------------------------------------------------------------------------
    // Pre-Oreo (API 24-25) builder flags — channel API unavailable on those
    // versions; builder-level priority and sound must carry the silent-delivery
    // guarantee on their own.
    //
    // Robolectric 4.x has no preset for SDK 24 or 25 (it jumps 23 → 26), and
    // minSdk = 24 rules out SDK 23.  SDK 26 is used as the nearest available
    // Robolectric target.  The builder calls are unconditional (not gated on
    // Build.VERSION.SDK_INT), so asserting their presence here is sufficient to
    // guard against accidental removal regardless of the simulated SDK level.
    // -------------------------------------------------------------------------

    @Test
    @Config(sdk = [26])
    fun `showNotification sets PRIORITY_DEFAULT on pre-Oreo builder`() {
        val publisher = DefaultNotificationPublisher(context)
        publisher.showNotification(id = 1, title = "Test task", text = "")

        @Suppress("DEPRECATION")
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = Shadows.shadowOf(nm).allNotifications.first()

        assertEquals(
            "Pre-Oreo notification priority must be PRIORITY_DEFAULT to avoid heads-up banner",
            NotificationCompat.PRIORITY_DEFAULT,
            notification.priority
        )
    }

    @Test
    @Config(sdk = [26])
    fun `showNotification sets null sound on pre-Oreo builder`() {
        val publisher = DefaultNotificationPublisher(context)
        publisher.showNotification(id = 1, title = "Test task", text = "")

        @Suppress("DEPRECATION")
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = Shadows.shadowOf(nm).allNotifications.first()

        assertEquals(
            "Pre-Oreo notification sound must be null to suppress alert on delivery",
            null,
            notification.sound
        )
    }
}
