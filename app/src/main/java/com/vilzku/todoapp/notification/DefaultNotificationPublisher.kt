package com.vilzku.todoapp.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.vilzku.todoapp.MainActivity
import com.vilzku.todoapp.receiver.NotificationReceiver

const val NOTIFICATION_CHANNEL_SILENT_ID = "todo_channel_silent"

class DefaultNotificationPublisher(
    private val context: Context,
    private val notificationManager: NotificationManagerCompat =
        NotificationManagerCompat.from(context)
) : NotificationPublisher {

    override fun showNotification(id: Int, title: String, text: String) {
        ensureChannelExists()

        val contentIntent = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java).apply {
                putExtra(NotificationReceiver.EXTRA_TASK_ID, id.toLong())
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val actionIntent = PendingIntent.getBroadcast(
            context,
            id,
            Intent(context, NotificationReceiver::class.java).apply {
                action = NotificationReceiver.ACTION_COMPLETE_TASK
                putExtra(NotificationReceiver.EXTRA_TASK_ID, id.toLong())
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_SILENT_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setSound(null)
            .setContentIntent(contentIntent)
            .addAction(0, "✓ Complete", actionIntent)
            .build()

        if (ActivityCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        notificationManager.notify(id, notification)
    }

    override fun cancelNotification(id: Int) {
        notificationManager.cancel(id)
    }

    override fun getActiveNotificationIds(): Set<Int> {
        return notificationManager.activeNotifications.map { it.id }.toSet()
    }

    private fun ensureChannelExists() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_SILENT_ID,
                "Todo Reminders",
                // DEFAULT importance keeps the status bar icon visible without a
                // heads-up banner. Sound is explicitly disabled via setSound(null)
                // so the notification is always seen but never heard.
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Persistent reminders for your active tasks"
                setSound(null, null)
            }
            val systemManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            systemManager.createNotificationChannel(channel)
        }
    }
}
