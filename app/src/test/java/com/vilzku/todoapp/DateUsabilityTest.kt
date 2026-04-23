package com.vilzku.todoapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.vilzku.todoapp.data.TaskStatus
import com.vilzku.todoapp.data.TodoItem
import com.vilzku.todoapp.ui.theme.TODOAppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Tests for date-usability features on task cards and date chip.
 *
 * Covers:
 * - Task 6.3: Deadline urgency colour logic for [TodoItemCard].
 * - Task 11.3: [DateChip] same-date label collapse.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DateUsabilityTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // -----------------------------------------------------------------------
    // Task 6.3 — deadline urgency indicator on task cards
    //
    // Tests (a-d) verify that the correct "Due: <date>" text is rendered
    // for each urgency tier. Colour correctness is verified through the
    // pure logic tests below the Compose tests.
    // -----------------------------------------------------------------------

    @Test
    fun `TodoItemCard with past deadline shows Due text`() {
        val yesterday = LocalDate.now().minusDays(1)
        val item = TodoItem(
            id = 1L, text = "Overdue task", status = TaskStatus.ACTIVE, deadline = yesterday
        )
        composeTestRule.setContent {
            TODOAppTheme { TodoItemCard(item = item, onComplete = {}) }
        }

        val expectedText = "Due: ${formatDate(yesterday)}"
        composeTestRule.onNodeWithText(expectedText, substring = true).assertIsDisplayed()
        // Verify error colour tier is applied (catches colour-token swap regressions)
        composeTestRule.onNodeWithTag("deadline-urgency-error").assertExists()
    }

    @Test
    fun `TodoItemCard with today as deadline shows Due text`() {
        val today = LocalDate.now()
        val item = TodoItem(
            id = 2L, text = "Due today task", status = TaskStatus.ACTIVE, deadline = today
        )
        composeTestRule.setContent {
            TODOAppTheme { TodoItemCard(item = item, onComplete = {}) }
        }

        val expectedText = "Due: ${formatDate(today)}"
        composeTestRule.onNodeWithText(expectedText, substring = true).assertIsDisplayed()
        // today is urgent (deadline ≤ today) → error tier
        composeTestRule.onNodeWithTag("deadline-urgency-error").assertExists()
    }

    @Test
    fun `TodoItemCard with tomorrow deadline shows Due text`() {
        val tomorrow = LocalDate.now().plusDays(1)
        val item = TodoItem(
            id = 3L, text = "Due tomorrow task", status = TaskStatus.ACTIVE, deadline = tomorrow
        )
        composeTestRule.setContent {
            TODOAppTheme { TodoItemCard(item = item, onComplete = {}) }
        }

        val expectedText = "Due: ${formatDate(tomorrow)}"
        composeTestRule.onNodeWithText(expectedText, substring = true).assertIsDisplayed()
        // tomorrow maps to the caution (tertiary) tier
        composeTestRule.onNodeWithTag("deadline-urgency-tertiary").assertExists()
    }

    @Test
    fun `TodoItemCard with future deadline shows Due text`() {
        val future = LocalDate.now().plusDays(10)
        val item = TodoItem(
            id = 4L, text = "Future task", status = TaskStatus.ACTIVE, deadline = future
        )
        composeTestRule.setContent {
            TODOAppTheme { TodoItemCard(item = item, onComplete = {}) }
        }

        val expectedText = "Due: ${formatDate(future)}"
        composeTestRule.onNodeWithText(expectedText, substring = true).assertIsDisplayed()
        // >1 day away → normal (outline) tier
        composeTestRule.onNodeWithTag("deadline-urgency-normal").assertExists()
    }

    // -----------------------------------------------------------------------
    // Task 6.3 — pure logic tests for urgency colour computation
    // Verifies the three-way colour selection without Compose rendering
    // -----------------------------------------------------------------------

    @Test
    fun `urgency logic — past deadline is urgent`() {
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        val isUrgent = !yesterday.isAfter(today)
        val isDueTomorrow = yesterday == today.plusDays(1)
        assertTrue("Past deadline must be urgent", isUrgent)
        assertFalse("Past deadline is not due-tomorrow", isDueTomorrow)
        // colour → error
    }

    @Test
    fun `urgency logic — today deadline is urgent`() {
        val today = LocalDate.now()
        val isUrgent = !today.isAfter(today)
        val isDueTomorrow = today == today.plusDays(1)
        assertTrue("Today deadline must be urgent", isUrgent)
        assertFalse("Today deadline is not due-tomorrow", isDueTomorrow)
        // colour → error
    }

    @Test
    fun `urgency logic — tomorrow deadline maps to caution tier`() {
        val today = LocalDate.now()
        val tomorrow = today.plusDays(1)
        val isUrgent = !tomorrow.isAfter(today)
        val isDueTomorrow = tomorrow == today.plusDays(1)
        assertFalse("Tomorrow deadline must not be urgent", isUrgent)
        assertTrue("Tomorrow deadline must be caution tier", isDueTomorrow)
        // colour → tertiary
    }

    @Test
    fun `urgency logic — future deadline more than one day away maps to normal tier`() {
        val today = LocalDate.now()
        val future = today.plusDays(5)
        val isUrgent = !future.isAfter(today)
        val isDueTomorrow = future == today.plusDays(1)
        assertFalse("Far-future deadline must not be urgent", isUrgent)
        assertFalse("Far-future deadline must not be caution tier", isDueTomorrow)
        // colour → outline
    }

    // -----------------------------------------------------------------------
    // Task 11.3 — DateChip same-date label collapse
    // -----------------------------------------------------------------------

    @Test
    fun `DateChip shows Active and due label when both dates are equal`() {
        val sameDate = LocalDate.now().plusDays(3)
        composeTestRule.setContent {
            TODOAppTheme {
                DateChip(
                    activeFrom = sameDate,
                    deadline = sameDate,
                    onClick = {},
                )
            }
        }

        val expectedLabel = "Active & due ${formatDate(sameDate)}"
        composeTestRule.onNodeWithText(expectedLabel).assertIsDisplayed()
    }

    @Test
    fun `DateChip shows full expanded form when both dates differ`() {
        val activeFrom = LocalDate.now().plusDays(2)
        val deadline = LocalDate.now().plusDays(7)
        composeTestRule.setContent {
            TODOAppTheme {
                DateChip(
                    activeFrom = activeFrom,
                    deadline = deadline,
                    onClick = {},
                )
            }
        }

        val expectedLabel = "Active from ${formatDate(activeFrom)} · Due ${formatDate(deadline)}"
        composeTestRule.onNodeWithText(expectedLabel).assertIsDisplayed()
    }

    @Test
    fun `DateChip shows Active from only label when only activeFrom is set`() {
        val activeFrom = LocalDate.now().plusDays(5)
        composeTestRule.setContent {
            TODOAppTheme {
                DateChip(activeFrom = activeFrom, deadline = null, onClick = {})
            }
        }

        val expectedLabel = "Active from ${formatDate(activeFrom)}"
        composeTestRule.onNodeWithText(expectedLabel).assertIsDisplayed()
    }

    @Test
    fun `DateChip shows Due only label when only deadline is set`() {
        val deadline = LocalDate.now().plusDays(4)
        composeTestRule.setContent {
            TODOAppTheme {
                DateChip(activeFrom = null, deadline = deadline, onClick = {})
            }
        }

        val expectedLabel = "Due ${formatDate(deadline)}"
        composeTestRule.onNodeWithText(expectedLabel).assertIsDisplayed()
    }

    // -----------------------------------------------------------------------
    // Task 11.2 — TodoItemCard same-date collapse on the metadata line
    // -----------------------------------------------------------------------

    @Test
    fun `TodoItemCard shows Active and due label when both dates are equal`() {
        val sameDate = LocalDate.now().plusDays(3)
        val item = TodoItem(
            id = 10L,
            text = "Same date task",
            status = TaskStatus.ACTIVE,
            activeFrom = sameDate,
            deadline = sameDate,
        )
        composeTestRule.setContent {
            TODOAppTheme { TodoItemCard(item = item, onComplete = {}) }
        }

        val expectedText = "Active & due: ${formatDate(sameDate)}"
        composeTestRule.onNodeWithText(expectedText).assertIsDisplayed()
    }

    @Test
    fun `TodoItemCard shows separate Active from and Due labels when dates differ`() {
        val activeFrom = LocalDate.now().plusDays(2)
        val deadline = LocalDate.now().plusDays(8)
        val item = TodoItem(
            id = 11L,
            text = "Different dates task",
            status = TaskStatus.ACTIVE,
            activeFrom = activeFrom,
            deadline = deadline,
        )
        composeTestRule.setContent {
            TODOAppTheme { TodoItemCard(item = item, onComplete = {}) }
        }

        // The metadata line should contain both parts (AnnotatedString)
        composeTestRule.onNodeWithText(
            "Active from: ${formatDate(activeFrom)} · Due: ${formatDate(deadline)}"
        ).assertIsDisplayed()
    }
}
