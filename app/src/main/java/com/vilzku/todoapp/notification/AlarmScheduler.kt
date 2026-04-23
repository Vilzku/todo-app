package com.vilzku.todoapp.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.vilzku.todoapp.data.TodoDatabase
import com.vilzku.todoapp.data.TodoRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Manages a single pending [AlarmManager] alarm for task activation.
 *
 * Always points at the earliest future `activeFrom` date in the database.
 * When the alarm fires, [com.vilzku.todoapp.receiver.TaskActivationReceiver]
 * activates all tasks for that date and calls [scheduleNextAlarm] to roll
 * the alarm forward to the next pending date.
 */
object AlarmScheduler {

    const val ACTION_ACTIVATE_TASKS = "com.vilzku.todoapp.ACTION_ACTIVATE_TASKS"
    private const val REQUEST_CODE = 1001
    private const val TAG = "AlarmScheduler"

    /**
     * Queries the database for the next activation date, cancels any existing
     * alarm, and sets a new exact alarm at 5:00 AM on that date.
     *
     * Safe to call from a background coroutine; must NOT be called on the main thread.
     */
    suspend fun scheduleNextAlarm(context: Context) {
        val dao = TodoDatabase.getDatabase(context).todoDao()
        val repository = TodoRepository(dao)
        val nextDate = repository.getNextActivationDate()

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context)

        // Cancel any existing alarm first
        alarmManager.cancel(pendingIntent)

        if (nextDate == null) {
            Log.d(TAG, "No future scheduled tasks — alarm cancelled")
            return
        }

        // Check permission on API 31–32
        if (Build.VERSION.SDK_INT in 31..32) {
            if (!alarmManager.canScheduleExactAlarms()) {
                Log.w(TAG, "Cannot schedule exact alarms on API ${Build.VERSION.SDK_INT} — permission not granted")
                return
            }
        }

        val triggerAtMillis = LocalDateTime
            .of(LocalDate.parse(nextDate), java.time.LocalTime.of(5, 0))
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent,
        )

        Log.d(TAG, "Alarm scheduled for $nextDate at 05:00")
    }

    /** Convenience overload that launches [scheduleNextAlarm] in the given scope. */
    fun scheduleNextAlarm(context: Context, scope: CoroutineScope) {
        scope.launch(Dispatchers.IO) {
            scheduleNextAlarm(context)
        }
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, com.vilzku.todoapp.receiver.TaskActivationReceiver::class.java).apply {
            action = ACTION_ACTIVATE_TASKS
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
