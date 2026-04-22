package com.vilzku.todoapp.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.vilzku.todoapp.data.TodoDatabase
import com.vilzku.todoapp.data.TodoRepository
import com.vilzku.todoapp.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Receives the "Complete" action from a task notification.
 * Marks the task as DONE in the database and cancels its notification.
 */
class NotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_COMPLETE_TASK) return

        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        if (taskId == -1L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                completeTask(context, taskId)
            } finally {
                pendingResult.finish()
            }
        }
    }

    /**
     * Core business logic — extracted so tests can call it directly via
     * [runTest] without needing to deal with [goAsync] or [Thread.sleep].
     */
    internal suspend fun completeTask(context: Context, taskId: Long) {
        val dao = TodoDatabase.getDatabase(context).todoDao()
        val repository = TodoRepository(dao)
        repository.completeTask(taskId)

        val helper = NotificationHelper(context)
        helper.cancelNotification(taskId)
    }

    companion object {
        const val ACTION_COMPLETE_TASK = "com.vilzku.todoapp.ACTION_COMPLETE_TASK"
        const val EXTRA_TASK_ID = "extra_task_id"
    }
}
