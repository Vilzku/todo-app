package com.vilzku.todoapp.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.vilzku.todoapp.data.TodoDatabase
import com.vilzku.todoapp.data.TodoRepository
import com.vilzku.todoapp.notification.NotificationHelper
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime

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
            val today = LocalDate.now(clock)
            val activationTime = LocalTime.of(5, 0)

            visibleTasks.forEach { task ->
                if (task.id.toInt() !in activeNotificationIds) {
                    // Do not race the AlarmManager alarm: skip same-day scheduled tasks
                    // before 05:00 local time. Their alarm will post the notification at 5 AM.
                    // Tasks with activeFrom in the past (or no activeFrom) are always healed.
                    if (task.activeFrom == today && LocalTime.now(clock).isBefore(activationTime)) {
                        return@forEach
                    }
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

        /**
         * Clock used to determine the current local time. Override in tests to control
         * the perceived time without changing device system time.
         */
        @Volatile
        var clock: Clock = Clock.systemDefaultZone()
    }
}
