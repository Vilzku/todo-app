package com.vilzku.todoapp

import android.content.Context
import com.vilzku.todoapp.data.TaskStatus
import com.vilzku.todoapp.data.TodoItem
import com.vilzku.todoapp.notification.NotificationHelper
import com.vilzku.todoapp.notification.NotificationPublisher
import com.vilzku.todoapp.notification.buildNotificationBody
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoMoreInteractions
import java.time.LocalDate

/**
 * Unit tests for [NotificationHelper] business logic.
 *
 * No Android context or Robolectric required — [NotificationPublisher] is mocked
 * so only the mapping logic inside [NotificationHelper] is exercised.
 */
class NotificationHelperTest {

    private lateinit var mockContext: Context
    private lateinit var mockPublisher: NotificationPublisher
    private lateinit var helper: NotificationHelper

    @Before
    fun setUp() {
        mockContext = mock()
        mockPublisher = mock()
        helper = NotificationHelper(mockContext, mockPublisher)
    }

    @Test
    fun `showNotification maps task id to notification id`() {
        val item = TodoItem(id = 42L, text = "Buy milk", status = TaskStatus.ACTIVE)

        helper.showNotification(item)

        val idCaptor = argumentCaptor<Int>()
        verify(mockPublisher).showNotification(
            id = idCaptor.capture(),
            title = org.mockito.kotlin.any(),
            text = org.mockito.kotlin.any()
        )
        assertEquals(42, idCaptor.firstValue)
    }

    @Test
    fun `showNotification passes task text as title`() {
        val item = TodoItem(id = 1L, text = "Call dentist", status = TaskStatus.ACTIVE)

        helper.showNotification(item)

        val titleCaptor = argumentCaptor<String>()
        verify(mockPublisher).showNotification(
            id = org.mockito.kotlin.any(),
            title = titleCaptor.capture(),
            text = org.mockito.kotlin.any()
        )
        assertEquals("Call dentist", titleCaptor.firstValue)
    }

    @Test
    fun `showNotification passes empty string as body text when deadline is null`() {
        val item = TodoItem(id = 1L, text = "Task", status = TaskStatus.ACTIVE)

        helper.showNotification(item)

        val textCaptor = argumentCaptor<String>()
        verify(mockPublisher).showNotification(
            id = org.mockito.kotlin.any(),
            title = org.mockito.kotlin.any(),
            text = textCaptor.capture()
        )
        assertEquals("", textCaptor.firstValue)
    }

    @Test
    fun `showNotification with deadline more than one day away includes Due date in body`() {
        val deadline = LocalDate.now().plusDays(5)
        val expectedBody = "Due ${formatDate(deadline)}"
        val item = TodoItem(id = 5L, text = "File taxes", status = TaskStatus.ACTIVE, deadline = deadline)

        helper.showNotification(item)

        val textCaptor = argumentCaptor<String>()
        verify(mockPublisher).showNotification(
            id = org.mockito.kotlin.any(),
            title = org.mockito.kotlin.any(),
            text = textCaptor.capture()
        )
        assertEquals(expectedBody, textCaptor.firstValue)
    }

    @Test
    fun `showNotification with null deadline passes empty string as body text`() {
        val item = TodoItem(id = 6L, text = "No deadline task", status = TaskStatus.ACTIVE, deadline = null)

        helper.showNotification(item)

        val textCaptor = argumentCaptor<String>()
        verify(mockPublisher).showNotification(
            id = org.mockito.kotlin.any(),
            title = org.mockito.kotlin.any(),
            text = textCaptor.capture()
        )
        assertEquals("", textCaptor.firstValue)
    }

    @Test
    fun `cancelNotification delegates with correct id`() {
        helper.cancelNotification(taskId = 7L)

        verify(mockPublisher).cancelNotification(7)
        verifyNoMoreInteractions(mockPublisher)
    }

    @Test
    fun `cancelNotification converts long id to int`() {
        helper.cancelNotification(taskId = 255L)

        verify(mockPublisher).cancelNotification(255)
    }

    // -----------------------------------------------------------------------
    // Task 7.4 — buildNotificationBody five-way branch (tests a-e)
    // -----------------------------------------------------------------------

    @Test
    fun `buildNotificationBody with null deadline returns empty string`() {
        assertEquals("", buildNotificationBody(null))
    }

    @Test
    fun `buildNotificationBody with deadline 5 days away returns Due date string`() {
        val deadline = LocalDate.now().plusDays(5)
        val expected = "Due ${formatDate(deadline)}"
        assertEquals(expected, buildNotificationBody(deadline))
    }

    @Test
    fun `buildNotificationBody with deadline tomorrow returns Due tomorrow`() {
        val tomorrow = LocalDate.now().plusDays(1)
        assertEquals("Due tomorrow", buildNotificationBody(tomorrow))
    }

    @Test
    fun `buildNotificationBody with deadline today returns Due today`() {
        val today = LocalDate.now()
        assertEquals("Due today", buildNotificationBody(today))
    }

    @Test
    fun `buildNotificationBody with overdue deadline returns Overdue Due date string`() {
        val yesterday = LocalDate.now().minusDays(1)
        val expected = "Overdue · Due ${formatDate(yesterday)}"
        assertEquals(expected, buildNotificationBody(yesterday))
    }
}
