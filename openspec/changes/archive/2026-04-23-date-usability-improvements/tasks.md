## 1. Shared date format helper

- [x] 1.1 Extract `fun formatDate(date: LocalDate): String` as a package-level private function in `MainActivity.kt` — returns `"MMM d"` for dates in the current year, `"MMM d, yyyy"` otherwise
- [x] 1.2 Replace all four inline `DateTimeFormatter.ofPattern("MMM d")` usages in `MainActivity.kt` (`TodoItemCard`, `DateChip`, `DateHeaderCard`, and the month sub-label in `DatePickerSheet`) with calls to `formatDate()`
- [x] 1.3 Write a Robolectric unit test verifying `formatDate` returns the year-less format for a date in the current year and the year-inclusive format for a date one year ahead

## 2. Terminology — "Appear" → "Active from"

- [x] 2.1 Rename the `"Appear:"` prefix in the `TodoItemCard` metadata line to `"Active from:"`
- [x] 2.2 Rename the `"APPEAR DATE"` header card label in `DatePickerSheet` to `"ACTIVE FROM"`
- [x] 2.3 Rename the `"Appear: <date>"` label in `DateHeaderCard` (the picker's selection summary card) to `"Active from: <date>"`
- [x] 2.4 Update the `DateChip` label variants: `"Active from <date> · Due <date>"` (both), `"Active from <date>"` (active-from only), `"Due <date>"` (deadline only)
- [x] 2.5 Update the `scheduled-task-board` spec scenarios that contain the string `"Appear:"` — verify spec and code are consistent (no code change needed if 2.1–2.4 are done)

## 3. Date validation in the date picker

- [x] 3.1 In `DatePickerSheet`'s `onDayClick` handler (the block that sets `selectedDeadline`), add a guard: if the tapped date is before `selectedActiveFrom`, return without updating `selectedDeadline`
- [x] 3.2 Write a Robolectric UI test (or unit test of the picker state logic) that selects an active-from date, then taps a day before it as the deadline, and asserts the deadline remains null
- [x] 3.3 In `DatePickerSheet`'s `onDayClick` handler (the block that sets `selectedActiveFrom`), add a symmetric guard: if the tapped date is after `selectedDeadline`, return without updating `selectedActiveFrom`
- [x] 3.4 Write Robolectric unit tests that: (a) set a deadline, then tap a date after it as active-from, and assert active-from remains null; (b) set a deadline, then tap the same date as active-from, and assert active-from is accepted; (c) set a deadline, then tap a date before it as active-from, and assert active-from is accepted
- [x] 3.5 In `DatePickerSheet`'s `onDayClick` handler, make auto-advance from active-from to deadline mode conditional: only set `editingAppearDate = false` when `selectedDeadline == null`
- [x] 3.6 Write Robolectric unit tests that: (a) with no deadline set, selecting an active-from date auto-advances to deadline mode; (b) with a deadline already set, selecting an active-from date stays in active-from mode

## 4. Month navigation floor

- [x] 4.1 In `DatePickerSheet`, set `enabled = displayMonth > YearMonth.now()` on the back-chevron `IconButton`
- [x] 4.2 Write a test asserting that when the picker opens at the current month, the back-chevron `IconButton` is disabled

## 5. Locale-aware day-of-week headers

- [x] 5.1 In `CalendarGrid`, derive the first day of week from `WeekFields.of(Locale.getDefault()).firstDayOfWeek` and build the 7 header labels using `DayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())` cycling from that first day
- [x] 5.2 Update the `startOffset` calculation to use the same locale-derived first day of week (currently hardcodes Sunday as column 0 via `dayOfWeek.value % 7`)
- [x] 5.3 Write a Robolectric test that sets a Monday-first locale and asserts the first header label corresponds to Monday and `startOffset` is computed correctly for a month starting on, e.g., Wednesday

## 6. Deadline urgency indicator on task cards

- [x] 6.1 In `TodoItemCard`, compute the three urgency variables:
  - `val today = LocalDate.now()`
  - `val isUrgent = item.deadline != null && !item.deadline.isAfter(today)` (today or past)
  - `val isDueTomorrow = item.deadline != null && item.deadline == today.plusDays(1)`
- [x] 6.2 Apply a three-way colour to the `"Due: <date>"` `Text` composable:
  ```
  color = when {
      isUrgent      -> MaterialTheme.colorScheme.error
      isDueTomorrow -> MaterialTheme.colorScheme.tertiary
      else          -> MaterialTheme.colorScheme.outline
  }
  ```
- [x] 6.3 Write Robolectric/Compose tests asserting:
  - (a) past-deadline card → `"Due: …"` text uses `error` colour
  - (b) today-deadline card → `"Due: …"` text uses `error` colour
  - (c) tomorrow-deadline card → `"Due: …"` text uses `tertiary` colour
  - (d) future-deadline card (>1 day) → `"Due: …"` text uses `outline` colour

## 7. Deadline in persistent notification body

- [x] 7.1 Make the `formatDate` helper accessible from `NotificationHelper` (move to a shared `DateFormatUtils.kt` file or pass the formatted string from the call site)
- [x] 7.2 In `NotificationHelper.showNotification(item: TodoItem)`, compute the body text using a five-way branch against `today = LocalDate.now()`:
  - `deadline == null` → `""`
  - `deadline < today` → `"Overdue · Due ${formatDate(deadline)}"`
  - `deadline == today` → `"Due today"`
  - `deadline == today.plusDays(1)` → `"Due tomorrow"`
  - `deadline > today.plusDays(1)` → `"Due ${formatDate(deadline)}"`
- [x] 7.3 Pass the computed text to `publisher.showNotification(id, title, text)`
- [x] 7.4 Write a Robolectric unit test using a mock `NotificationPublisher` that verifies:
  - (a) no deadline → empty body
  - (b) deadline 5 days away → `"Due …"` body
  - (c) deadline tomorrow → `"Due tomorrow"` body
  - (d) deadline today → `"Due today"` body
  - (e) deadline yesterday (past) → `"Overdue · Due …"` body

## 8. `SimpleDateFormat` → `java.time` in HistoryScreen

- [x] 8.1 In `HistoryScreen.kt`, replace `SimpleDateFormat("MMM d, hh:mm a", Locale.getDefault())` and `Date(timestamp)` with `DateTimeFormatter.ofPattern("MMM d, hh:mm a", Locale.getDefault())` applied to `Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDateTime()`
- [x] 8.2 Verify the formatted output is identical to the previous format for a known timestamp (manual check or unit test)

## 9. Deselect on re-tap

- [x] 9.1 In `DatePickerSheet`'s `onDayClick` handler, add deselect logic before the normal assignment: if `editingAppearDate == true` and `day == selectedActiveFrom`, set `selectedActiveFrom = null` and return without auto-advancing; if `editingAppearDate == false` and `day == selectedDeadline`, set `selectedDeadline = null` and return
- [x] 9.2 Write tests verifying: (a) tapping the already-selected appear date while in appear mode clears it and does not advance to deadline mode; (b) tapping the already-selected deadline date while in deadline mode clears it; (c) tapping a date that is selected in the *other* mode behaves as a normal selection (no deselect)

## 10. Same-date visual treatment in CalendarGrid

- [x] 10.1 In `CalendarGrid`, derive `val isBoth = isAppear && isDeadline`
- [x] 10.2 In the day cell `Box`, when `isBoth`, draw a `Canvas` dashed ring in `MaterialTheme.colorScheme.onPrimary` at `radius = (size.minDimension / 2) - 4.dp.toPx()` with stroke 1.5 dp and `PathEffect.dashPathEffect(floatArrayOf(6f, 4f))` — placed after the existing deadline dashed circle block (which is now guarded by `isDeadline && !isBoth`)
- [x] 10.3 Write a Compose/Robolectric test asserting that a `CalendarGrid` rendered with `selectedActiveFrom == selectedDeadline` does not crash and produces the primary-filled circle base

## 11. Same-date label collapse

- [x] 11.1 In `DateChip`, add a same-date branch (before the existing `when` cases): when `activeFrom != null && deadline != null && activeFrom == deadline`, set label to `"Active & due ${formatDate(activeFrom)}"` — depends on Task 1.1
- [x] 11.2 In `TodoItemCard`, when `item.activeFrom != null && item.deadline != null && item.activeFrom == item.deadline`, render the metadata string as `"Active & due: ${formatDate(item.activeFrom)}"` instead of the normal two-part expansion — depends on Task 1.1
- [x] 11.3 Write a unit test verifying `DateChip` produces `"Active & due <date>"` when both dates are equal, and the full expanded form when they differ
