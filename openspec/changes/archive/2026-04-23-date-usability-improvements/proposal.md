## Why

Date fields exist throughout the app but carry several usability gaps: the "Appear" label is jargon users must guess at, overdue tasks are visually indistinguishable from on-track ones, the date picker allows logically invalid date combinations (deadline before active-from), and minor inconsistencies in date formatting reduce clarity. Addressing these together produces a coherent, polished date experience without requiring structural changes.

## What Changes

- Rename all user-facing "Appear" / "APPEAR DATE" labels to "Active from" to match natural language and align with the underlying field name.
- Add validation to the date picker: the deadline date must be on or after the active-from date; selecting an earlier deadline is blocked.
- Add a visual overdue indicator to task cards and notifications when a task's deadline has passed without completion.
- Show the year in date labels (`MMM d, yyyy`) when the date falls outside the current calendar year; omit it when the year matches today to keep labels concise.
- Make day-of-week column headers in the calendar grid locale-aware instead of hardcoded English single characters.
- Prevent backward month navigation past the current month in the date picker (all days in past months are blocked anyway).
- Clarify the date-range chip label when both an active-from and a deadline are set; the current `"Oct 24–Oct 27"` range notation treats two semantically different dates as equivalent endpoints.
- Replace `SimpleDateFormat` usage in `HistoryScreen` with `java.time` APIs for consistency and correctness.
- Allow a selected date in the date picker to be deselected by tapping it again (mode-aware: only the date belonging to the currently active header card is deselectable by re-tap; tapping the other date still moves the current selection there).
- When both `activeFrom` and `deadline` fall on the same date, render the calendar cell with a visible dashed `onPrimary` inner ring inside the primary fill to signal both roles; and collapse the `DateChip` label and task-card metadata to `"Active & due <date>"` instead of repeating the date twice.

## Capabilities

### New Capabilities

- `overdue-task-display`: Visual and notification treatment for tasks whose deadline has passed without completion — distinct styling on the task card metadata line, and deadline surfaced in the persistent notification body.

### Modified Capabilities

- `scheduled-task-board`: Update all user-facing "Appear" labels to "Active from"; add date-format rules (year shown only when outside current year); add locale-aware day-of-week headers; add month navigation floor at the current month; clarify date-range chip label semantics; and add history screen date format consistency requirement.
- `task-scheduling`: Add a requirement that `deadline` must be on or after `activeFrom` when both are provided; the picker SHALL block selection of an invalid combination.

## Impact

- `MainActivity.kt` — `DatePickerSheet`, `CalendarGrid`, `DateChip`, `TodoItemCard`, `DateHeaderCard`: label renames, validation guard, locale headers, month nav floor, chip label, overdue styling, deselect-on-re-tap, same-date visual and label collapse.
- `notification/NotificationHelper.kt`: surface deadline in notification body text for overdue (or imminently due) tasks.
- `ui/HistoryScreen.kt`: replace `SimpleDateFormat` with `java.time` formatter.
- `openspec/specs/scheduled-task-board/spec.md`: delta spec for label, format, and picker-constraint changes.
- `openspec/specs/task-scheduling/spec.md`: delta spec for deadline ≥ active-from validation.
- No new dependencies, no database schema changes, no new permissions.
