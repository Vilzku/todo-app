package com.vilzku.todoapp

import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val formatterNoYear = DateTimeFormatter.ofPattern("MMM d")
private val formatterWithYear = DateTimeFormatter.ofPattern("MMM d, yyyy")

/**
 * Formats a [LocalDate] for display.
 *
 * Dates in the current calendar year are formatted as `"MMM d"` (e.g. `"May 1"`).
 * Dates outside the current year are formatted as `"MMM d, yyyy"` (e.g. `"May 1, 2027"`).
 */
internal fun formatDate(date: LocalDate): String =
    if (date.year == LocalDate.now().year) {
        date.format(formatterNoYear)
    } else {
        date.format(formatterWithYear)
    }
