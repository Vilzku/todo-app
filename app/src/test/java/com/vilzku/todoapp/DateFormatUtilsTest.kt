package com.vilzku.todoapp

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Unit tests for [formatDate] helper (Task 1.3).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DateFormatUtilsTest {

    // -----------------------------------------------------------------------
    // Task 1.3 — formatDate returns year-less format for current-year dates
    // and year-inclusive format for dates outside the current year
    // -----------------------------------------------------------------------

    @Test
    fun `formatDate returns MMM d format for a date in the current year`() {
        val dateThisYear = LocalDate.now().withMonth(6).withDayOfMonth(15)
        val result = formatDate(dateThisYear)

        // Result should match "MMM d" pattern — no year component
        val expectedPattern = DateTimeFormatter.ofPattern("MMM d")
        val expected = dateThisYear.format(expectedPattern)
        assertTrue(
            "Expected year-less format for current year date, got: $result",
            result == expected
        )
        // Must NOT contain the 4-digit year
        assertFalse("Year should not appear for current-year date", result.contains(LocalDate.now().year.toString()))
    }

    @Test
    fun `formatDate returns MMM d yyyy format for a date one year ahead`() {
        val nextYearDate = LocalDate.now().plusYears(1)
        val result = formatDate(nextYearDate)

        // Result should contain the 4-digit year
        assertTrue(
            "Expected year to be present for next-year date, got: $result",
            result.contains(nextYearDate.year.toString())
        )

        // Verify the full expected format
        val expectedPattern = DateTimeFormatter.ofPattern("MMM d, yyyy")
        val expected = nextYearDate.format(expectedPattern)
        assertTrue(
            "Expected format 'MMM d, yyyy' for next-year date, got: $result",
            result == expected
        )
    }

    @Test
    fun `formatDate returns year-less format for January 1st of current year`() {
        val jan1 = LocalDate.of(LocalDate.now().year, 1, 1)
        val result = formatDate(jan1)

        assertFalse("Year must not appear for Jan 1 of current year", result.contains(jan1.year.toString()))
    }

    @Test
    fun `formatDate returns year-inclusive format for December 31st of next year`() {
        val dec31NextYear = LocalDate.of(LocalDate.now().year + 1, 12, 31)
        val result = formatDate(dec31NextYear)

        assertTrue("Year must appear for Dec 31 of next year", result.contains(dec31NextYear.year.toString()))
    }
}
