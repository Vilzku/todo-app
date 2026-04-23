package com.vilzku.todoapp.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.vilzku.todoapp.data.TodoDatabase
import com.vilzku.todoapp.data.TodoRepository
import com.vilzku.todoapp.notification.NotificationHelper
import kotlinx.coroutines.flow.first

/**
 * Periodic WorkManager task that scans the database for currently-visible ACTIVE tasks
 * (`activeFrom IS NULL OR activeFrom <= today`) whose notifications may have been
 * dismissed, and re-emits them.
 *
 * Future scheduled tasks (`activeFrom > today`) are intentionally skipped — their
 * notification is posted by [com.vilzku.todoapp.receiver.TaskActivationReceiver] at
 * 5:00 AM on the `activeFrom` date.
 *
 * Targets a ~2-hour repeat interval — the most reliable cadence under
 * Android's battery optimization policies.
 */
class SelfHealingWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val dao = TodoDatabase.getDatabase(applicationContext).todoDao()
            val repository = TodoRepository(dao)
            val helper = NotificationHelper(applicationContext)

            // Only heal notifications for tasks that are currently visible
            val visibleTasks = repository.visibleActiveTodos.first()
            val activeNotificationIds = helper.getActiveNotificationIds()

            visibleTasks.forEach { task ->
                if (task.id.toInt() !in activeNotificationIds) {
                    helper.showNotification(task)
                }
            }

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "SelfHealingWorker"
    }
}
