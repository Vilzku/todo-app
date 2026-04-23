## Why

The date-picker UI has several usability and visual polish gaps: past dates can be selected (creating confusing state), the selection flow requires manual switching between appear/deadline tabs, the range strip between dates is a flat rectangle that looks out of place on a rounded calendar, the date chip inside the task-input bar is misaligned and visually inconsistent, and notifications show only the task name while the deadline—which defines urgency—is invisible to the user outside the app.

## What Changes

- **Past-date blocking**: Days before today are rendered dimmed and are non-interactive in the calendar grid.
- **Auto-advance focus**: After the user picks the appear date, the active selection automatically advances to the deadline card.
- **Rounded range strip**: The background fill connecting two selected dates uses a pill/capsule shape (fully rounded on the end caps) instead of a plain rectangle.
- **Input chip polish**: The `DateChip` shown inside the task-input bar is repositioned and restyled to match the design system — proper pill shape, correct vertical alignment, and adequate tap target.
- **Deadline in notification**: The persistent notification body text is populated with the deadline date when one is set (e.g. `"Due: Dec 31"`), replacing the current empty string.

## Capabilities

### New Capabilities
<!-- none — all changes are improvements to existing capabilities -->

### Modified Capabilities
- `task-scheduling`: Date-picker interaction rules change — past dates are no longer selectable, appear-date selection auto-advances to deadline mode. The UI contract for the date picker changes but the underlying data model and scheduling logic are unaffected.
- `persistent-notifications`: Notification content changes — the body text SHALL now display the deadline date when present, instead of always being empty.
- `main-screen-ui`: The date chip in the task-input bar changes shape/position, and the calendar range visualisation changes from rectangular to rounded.

## Impact

- **`MainActivity.kt`**: `CalendarGrid` — past-date dimming and click guard; range-strip `Modifier` updated to rounded ends. `DatePickerSheet` — auto-advance logic after appear-date tap. `DateChip` — styling and alignment fixes.
- **`NotificationHelper.kt`**: `showNotification` — pass deadline as the notification body text.
- **`DefaultNotificationPublisher.kt`** / **`NotificationPublisher`** interface: `text` parameter is already threaded through; no interface change needed.
- **Tests**: `NotificationHelperTest` — add scenario for deadline-in-notification text. New unit tests for past-date blocking and auto-advance logic if testable in isolation.
