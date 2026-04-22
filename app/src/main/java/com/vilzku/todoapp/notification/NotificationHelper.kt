package com.vilzku.todoapp.notification

import android.content.Context
import com.vilzku.todoapp.data.TodoItem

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
        publisher.showNotification(
            id = todoItem.id.toInt(),
            title = todoItem.text,
            text = "Tap ✓ Complete to resolve this task"
        )
    }

    fun cancelNotification(taskId: Long) {
        publisher.cancelNotification(taskId.toInt())
    }

    fun getActiveNotificationIds(): Set<Int> =
        publisher.getActiveNotificationIds()
}
