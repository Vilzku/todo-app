package com.vilzku.todoapp.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.vilzku.todoapp.data.TodoDatabase
import com.vilzku.todoapp.data.TodoRepository
import com.vilzku.todoapp.notification.NotificationHelper

/**
 * Periodic WorkManager task that scans the database for ACTIVE tasks whose
 * notifications may have been dismissed, and re-emits them.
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

            val activeTasks = repository.getActiveTodos()
            val activeNotificationIds = helper.getActiveNotificationIds()

            activeTasks.forEach { task ->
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
