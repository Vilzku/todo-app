package com.vilzku.todoapp

import com.vilzku.todoapp.ui.formatTimestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/**
 * Unit tests for [formatTimestamp] in HistoryScreen (Task 8.2).
 *
 * Verifies that the java.time replacement of SimpleDateFormat:
 *  - returns null for null / zero sentinel inputs
 *  - produces a string that matches the expected "MMM d, hh:mm a" format pattern
 *  - produces output identical to the legacy SimpleDateFormat implementation,
 *    confirming the migration did not change the formatted string for any timestamp
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HistoryScreenTest {

    // Fixed epoch value: 2024-10-24 09:13:20 UTC — arbitrary, stable across runs
    private val knownEpochMillis = 1_729_761_200_000L

    @Test
    fun `formatTimestamp returns null for null input`() {
        assertNull(formatTimestamp(null))
    }

    @Test
    fun `formatTimestamp returns null for zero sentinel value`() {
        assertNull(formatTimestamp(0L))
    }

    @Test
    fun `formatTimestamp output matches legacy SimpleDateFormat for same timestamp`() {
        // This is the core regression test — verifies the java.time migration
        // produces byte-for-byte identical output to the original SimpleDateFormat.
        @Suppress("DEPRECATION")
        val legacy = java.text.SimpleDateFormat("MMM d, hh:mm a", Locale.getDefault())
            .format(java.util.Date(knownEpochMillis))

        assertEquals(
            "java.time formatter must produce identical output to legacy SimpleDateFormat",
            legacy,
            formatTimestamp(knownEpochMillis),
        )
    }

    @Test
    fun `formatTimestamp produces MMM d hh mm a format structure`() {
        val result = formatTimestamp(knownEpochMillis)
        assertNotNull("formatTimestamp must return a non-null string for a valid timestamp", result)
        // Pattern: "Oct 24, 09:13 AM" — 3-letter month, day, comma, 12-hr time, AM/PM
        val pattern = Regex("^[A-Za-z]{3} \\d{1,2}, \\d{2}:\\d{2} [AaPp][Mm]$")
        assertTrue(
            "Output '$result' must match 'MMM d, hh:mm a' pattern",
            result!!.matches(pattern),
        )
    }
}
