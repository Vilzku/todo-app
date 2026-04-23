package com.vilzku.todoapp.notification

import android.content.Context
import com.vilzku.todoapp.data.TodoItem
import com.vilzku.todoapp.formatDate
import java.time.LocalDate

/**
 * Business-logic facade for notification operations.
 *
 * Delegates all Android API calls to [NotificationPublisher], making this
 * class fully testable with plain JUnit + Mockito (no Android context needed).
 */
class NotificationHelper(
    context: Context,
    private val publisher: NotificationPublisher = DefaultNotificationPublisher(context)
) {

    fun showNotification(todoItem: TodoItem) {
        val body = buildNotificationBody(todoItem.deadline)
        publisher.showNotification(
            id = todoItem.id.toInt(),
            title = todoItem.text,
            text = body
        )
    }

    fun cancelNotification(taskId: Long) {
        publisher.cancelNotification(taskId.toInt())
    }

    fun getActiveNotificationIds(): Set<Int> =
        publisher.getActiveNotificationIds()
}

/**
 * Computes the notification body text based on [deadline] proximity to today.
 *
 * | Condition                          | Body text                      |
 * |------------------------------------|-------------------------------|
 * | deadline == null                   | ""                            |
 * | deadline < today                   | "Overdue · Due <date>"        |
 * | deadline == today                  | "Due today"                   |
 * | deadline == today + 1              | "Due tomorrow"                |
 * | deadline > today + 1              | "Due <date>"                  |
 */
internal fun buildNotificationBody(deadline: LocalDate?): String {
    if (deadline == null) return ""
    val today = LocalDate.now()
    return when {
        deadline.isBefore(today) -> "Overdue · Due ${formatDate(deadline)}"
        deadline == today -> "Due today"
        deadline == today.plusDays(1) -> "Due tomorrow"
        else -> "Due ${formatDate(deadline)}"
    }
}
