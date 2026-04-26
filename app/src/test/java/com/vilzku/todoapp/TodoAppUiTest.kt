package com.vilzku.todoapp

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.vilzku.todoapp.data.TaskStatus
import com.vilzku.todoapp.data.TodoItem
import com.vilzku.todoapp.ui.theme.TODOAppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric UI tests for [TodoAppContent].
 *
 * Tests use the pure composable overload (activeTodos / onAddTask / onCompleteTask) so
 * no ViewModel or database is needed — state is controlled directly in each test.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TodoAppUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // -----------------------------------------------------------------------
    // 7.1 — pre-populated list renders a card for each task title
    // -----------------------------------------------------------------------

    @Test
    fun `launching TodoApp with active tasks renders a card for each task title`() {
        val tasks = listOf(
            TodoItem(id = 1L, text = "Buy groceries", status = TaskStatus.ACTIVE),
            TodoItem(id = 2L, text = "Call dentist", status = TaskStatus.ACTIVE),
            TodoItem(id = 3L, text = "Read a book", status = TaskStatus.ACTIVE),
        )

        composeTestRule.setContent {
            TODOAppTheme {
                TodoAppContent(
                    activeTodos = tasks,
                    onAddTask = { _, _, _ -> },
                    onCompleteTask = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Buy groceries").assertIsDisplayed()
        composeTestRule.onNodeWithText("Call dentist").assertIsDisplayed()
        composeTestRule.onNodeWithText("Read a book").assertIsDisplayed()
    }

    // -----------------------------------------------------------------------
    // 7.2 — tapping the check_circle button calls completeTask and removes card
    // -----------------------------------------------------------------------

    @Test
    fun `tapping check circle on a task card calls completeTask and the card is no longer present`() {
        val tasks = mutableStateListOf(
            TodoItem(id = 1L, text = "Task to complete", status = TaskStatus.ACTIVE),
        )
        var completedItem: TodoItem? = null

        composeTestRule.setContent {
            TODOAppTheme {
                TodoAppContent(
                    activeTodos = tasks,
                    onAddTask = { _, _, _ -> },
                    onCompleteTask = { item ->
                        completedItem = item
                        tasks.remove(item)
                    },
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Complete task").performClick()

        assertNotNull("onCompleteTask should have been called", completedItem)
        assertEquals("Task to complete", completedItem?.text)
        composeTestRule.onNodeWithText("Task to complete").assertDoesNotExist()
    }

    // -----------------------------------------------------------------------
    // 7.3 — typing and tapping add calls onAddTask with the text and clears field
    // -----------------------------------------------------------------------

    @Test
    fun `typing a title and tapping the add button calls addTask with correct text and clears the input field`() {
        val addedTasks = mutableListOf<String>()

        composeTestRule.setContent {
            TODOAppTheme {
                TodoAppContent(
                    activeTodos = emptyList(),
                    onAddTask = { text, _, _ -> addedTasks.add(text) },
                    onCompleteTask = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Add a task...").performTextInput("Walk the dog")
        composeTestRule.onNodeWithContentDescription("Add task").performClick()

        assertEquals(listOf("Walk the dog"), addedTasks)
        // Field cleared: placeholder becomes visible again
        composeTestRule.onNodeWithText("Add a task...").assertIsDisplayed()
    }

    // -----------------------------------------------------------------------
    // 7.4 — tapping add with empty input does NOT call onAddTask
    // -----------------------------------------------------------------------

    @Test
    fun `tapping the add button with an empty input field does not call addTask`() {
        var addTaskCalled = false

        composeTestRule.setContent {
            TODOAppTheme {
                TodoAppContent(
                    activeTodos = emptyList(),
                    onAddTask = { _, _, _ -> addTaskCalled = true },
                    onCompleteTask = {},
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Add task").performClick()

        assertFalse("addTask must not be called for empty input", addTaskCalled)
    }

    // -----------------------------------------------------------------------
    // 7.5 — task board app bar contains a history icon button
    // -----------------------------------------------------------------------

    @Test
    fun `task board app bar contains a history icon button`() {
        composeTestRule.setContent {
            TODOAppTheme {
                TodoAppContent(
                    activeTodos = emptyList(),
                    onAddTask = { _, _, _ -> },
                    onCompleteTask = {},
                    onOpenHistory = {},
                )
            }
        }

        composeTestRule
            .onNodeWithContentDescription("Open history")
            .assertIsDisplayed()
    }

    // -----------------------------------------------------------------------
    // 7.6 — input bar contains a calendar icon button for scheduling
    // -----------------------------------------------------------------------

    @Test
    fun `input bar contains a calendar icon for date scheduling`() {
        composeTestRule.setContent {
            TODOAppTheme {
                TodoAppContent(
                    activeTodos = emptyList(),
                    onAddTask = { _, _, _ -> },
                    onCompleteTask = {},
                )
            }
        }

        composeTestRule
            .onAllNodes(hasContentDescription("Set date", substring = true, ignoreCase = true))
            .assertCountEquals(1)
    }

    // -----------------------------------------------------------------------
    // Upcoming section is shown when scheduled tasks exist
    // -----------------------------------------------------------------------

    @Test
    fun `Upcoming section header is shown when scheduled todos are provided`() {
        val scheduled = listOf(
            TodoItem(id = 10L, text = "Scheduled task", status = TaskStatus.ACTIVE),
        )

        composeTestRule.setContent {
            TODOAppTheme {
                TodoAppContent(
                    activeTodos = emptyList(),
                    scheduledTodos = scheduled,
                    onAddTask = { _, _, _ -> },
                    onCompleteTask = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Upcoming").assertIsDisplayed()
        composeTestRule.onNodeWithText("Scheduled task").assertIsDisplayed()
    }

    @Test
    fun `Upcoming section header is hidden when no scheduled tasks exist`() {
        composeTestRule.setContent {
            TODOAppTheme {
                TodoAppContent(
                    activeTodos = emptyList(),
                    scheduledTodos = emptyList(),
                    onAddTask = { _, _, _ -> },
                    onCompleteTask = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Upcoming").assertDoesNotExist()
    }

    // -----------------------------------------------------------------------
    // 5.1 — inset layout: TodoAppContent composes without crash and bottom bar
    // input is reachable (verifies contentWindowInsets / imePadding layout fix)
    // -----------------------------------------------------------------------

    @Test
    fun `TodoAppContent composes without crash and task input placeholder is visible`() {
        composeTestRule.setContent {
            TODOAppTheme {
                TodoAppContent(
                    activeTodos = emptyList(),
                    onAddTask = { _, _, _ -> },
                    onCompleteTask = {},
                )
            }
        }

        // The bottom bar scaffold slot is present and the input placeholder is reachable
        composeTestRule.onNodeWithText("Add a task...").assertIsDisplayed()
    }
}
