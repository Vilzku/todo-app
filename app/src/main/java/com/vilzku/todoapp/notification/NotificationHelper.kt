package com.vilzku.todoapp.notification

import android.content.Context
import com.vilzku.todoapp.data.TodoItem
import java.time.format.DateTimeFormatter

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
        val formatter = DateTimeFormatter.ofPattern("MMM d")
        val body = todoItem.deadline?.let { "Due: ${it.format(formatter)}" } ?: ""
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
