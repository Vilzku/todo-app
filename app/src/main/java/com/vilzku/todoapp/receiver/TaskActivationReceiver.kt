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
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * BroadcastReceiver that fires at 5:00 AM on each scheduled task's `activeFrom` date.
 *
 * Queries the database for all tasks whose `activeFrom` equals today, posts a
 * persistent notification for each one, then reschedules the alarm for the next
 * pending activation date (if any).
 */
class TaskActivationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AlarmScheduler.ACTION_ACTIVATE_TASKS) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                activateTasks(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    /**
     * Core business logic — extracted so tests can call it directly via
     * [runTest] without needing to deal with [goAsync].
     */
    internal suspend fun activateTasks(context: Context) {
        val dao = TodoDatabase.getDatabase(context).todoDao()
        val repository = TodoRepository(dao)
        val helper = NotificationHelper(context)

        val today = LocalDate.now().toString()
        val tasksToActivate = repository.getTasksForActivationOnDate(today)

        tasksToActivate.forEach { task ->
            helper.showNotification(task)
        }

        // Reschedule the alarm for the next pending date
        AlarmScheduler.scheduleNextAlarm(context)
    }
}
