package com.vilzku.todoapp.notification

/**
 * Abstraction over Android's notification APIs.
 * Allows NotificationHelper logic to be tested with plain JUnit + Mockito
 * without requiring an Android context or Robolectric.
 */
interface NotificationPublisher {
    fun showNotification(id: Int, title: String, text: String)
    fun cancelNotification(id: Int)
    fun getActiveNotificationIds(): Set<Int>
}
