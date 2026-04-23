package com.vilzku.todoapp.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.vilzku.todoapp.data.TodoDatabase
import com.vilzku.todoapp.data.TodoRepository
import com.vilzku.todoapp.notification.AlarmScheduler
import com.vilzku.todoapp.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Listens for BOOT_COMPLETED and re-emits notifications for all currently-visible
 * ACTIVE tasks (i.e. `activeFrom IS NULL OR activeFrom <= today`), then reschedules
 * the next activation alarm for any future scheduled tasks.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                reEmitActiveNotifications(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    /**
     * Core business logic — extracted so tests can call it directly via
     * [runTest] without needing to deal with [goAsync] or [Thread.sleep].
     */
    internal suspend fun reEmitActiveNotifications(context: Context) {
        val dao = TodoDatabase.getDatabase(context).todoDao()
        val repository = TodoRepository(dao)
        val helper = NotificationHelper(context)

        // Only re-notify tasks that are currently visible (activeFrom IS NULL OR <= today)
        val visibleTasks = repository.visibleActiveTodos.first()
        visibleTasks.forEach { task ->
            helper.showNotification(task)
        }

        // Reschedule the next alarm for any future scheduled tasks
        AlarmScheduler.scheduleNextAlarm(context)
    }
}
