## Context

The date-picker UI (`DatePickerSheet`, `CalendarGrid`, `DateChip` in `MainActivity.kt`) and the notification layer (`NotificationHelper` + `DefaultNotificationPublisher`) need five targeted improvements. The current implementation has no guard against past-date selection, requires the user to manually tap the "DEADLINE" header card after choosing an appear date, uses a flat rectangular strip to visualise the inter-date range, renders the input chip in a slightly awkward position, and always posts notifications with an empty body string—discarding the deadline information already stored in the database.

All changes are confined to the UI layer (`MainActivity.kt`) and the domain layer (`NotificationHelper`). The data model, Room schema, WorkManager, and alarm scheduling are untouched.

## Goals / Non-Goals

**Goals:**
- Past calendar days are visually dimmed and non-interactive.
- Selecting the appear date automatically advances focus to the deadline card.
- The range fill between selected dates uses rounded (pill) end-caps, not a flat rectangle.
- The `DateChip` inside the task-input bar is vertically centred, has appropriate padding, and uses a consistent pill shape.
- The persistent notification body text shows `"Due: <MMM d>"` when a deadline is set; stays empty when no deadline is set.

**Non-Goals:**
- No changes to `TodoItem` data model, Room migrations, or DAO queries.
- No changes to `AlarmScheduler`, `TaskActivationReceiver`, `SelfHealingWorker`, or `BootReceiver`.
- No changes to the `NotificationPublisher` interface or `DefaultNotificationPublisher` signature.
- No minimum-date enforcement on `appear date` relative to `deadline` (user can still set appear > deadline; this is an informational tool, not a strict constraint).
- No animation or transition work.

## Decisions

### D1: Past-date blocking via `today` guard in `CalendarGrid`

`CalendarGrid` already receives `yearMonth` and renders individual `LocalDate` objects. The cleanest approach is to compute `today = LocalDate.now()` inside the composable and pass a flag `isPast = date.isBefore(today)` to each cell. Past cells receive:
- Text color: `onSurface.copy(alpha = 0.30f)` (follows Material3 disabled convention)
- Click: suppressed (`if (!isPast) onDayClick(date)`)

**Alternative considered — block at `DatePickerSheet` level**: Would require threading an extra parameter down and repeating the guard in multiple places. Rejected; the grid already owns per-cell rendering.

**Alternative considered — disable month-back navigation**: Would prevent navigating to months with no valid dates. Rejected as out of scope; the proposal does not require it.

### D2: Auto-advance to deadline after appear-date selection

After the user taps a non-past day while `editingAppearDate == true`, the `onDayClick` handler in `DatePickerSheet` sets `selectedActiveFrom = day` and then immediately sets `editingAppearDate = false`. This is a single state transition requiring no new state variable.

**Alternative considered — no auto-advance**: User would have to manually tap the DEADLINE card. This breaks the "one press for the other date" UX goal. Rejected.

**Alternative considered — coroutine delay before advance**: Could feel more "animated" but adds complexity and makes testing harder. Rejected; instant advance is correct.

### D3: Fix range strip colour token

One bug exists in the current range rendering:

**Bug A — wrong colour token for the range fill.** The variable named `primaryFixedDim` in `CalendarGrid` is actually set to `MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)`. `primaryContainer` is `#1a237e` (dark indigo), whereas the Stitch design uses `bg-primary-fixed-dim/30` — i.e. `MaterialTheme.colorScheme.primaryFixedDim` (`#bdc2ff`, light lavender) at 30% opacity. Fix: rename and reassign the variable to `MaterialTheme.colorScheme.primaryFixedDim.copy(alpha = 0.3f)`.

Summary of all range cells:
- **Start cap**: right-aligned `Box`, `fillMaxWidth(0.5f)`, `height(36.dp)`, fill `primaryFixedDim.copy(alpha = 0.3f)`, no rounding — the date circle provides the natural visual boundary.
- **Middle cells**: full-width `Box`, `height(36.dp)`, fill `primaryFixedDim.copy(alpha = 0.3f)`, no rounding.
- **End cap**: left-aligned `Box`, `fillMaxWidth(0.5f)`, `height(36.dp)`, fill `primaryFixedDim.copy(alpha = 0.3f)`, no rounding — the date circle provides the natural visual boundary.

**Note — no clip on end-caps**: Adding `.clip(RoundedCornerShape(...))` to the half-width start/end cap boxes rounds the edge that abuts the adjacent middle-strip cell, breaking the seamless connection. The date circles at each selected date already provide the visual "rounded cap" appearance. No clipping should be applied to the strip boxes.

**Alternative considered — Canvas drawing**: Could draw the strip as a single path per row. Rejected; the per-cell Box approach works and only needs the colour fix.

### D3b: Dashed border on the deadline circle

The current deadline cell uses `Modifier.border(BorderStroke(1.5.dp, primary), CircleShape)`, which renders a **solid** ring. The Stitch design specifies `border-dashed rounded-full` — a **dashed** circle.

Compose's `Modifier.border` does not support dash patterns. The fix is to replace the `Modifier.border` approach on the deadline cell with a `Canvas` drawn on top of (or behind) the text, using `drawCircle` with a `Stroke` that has a `PathEffect.dashPathEffect`:

```kotlin
Canvas(modifier = Modifier.size(36.dp)) {
    val strokePx = 1.5.dp.toPx()
    val radius = (size.minDimension / 2) - strokePx / 2
    drawCircle(
        color = primary,
        radius = radius,
        style = Stroke(
            width = strokePx,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
        )
    )
}
```

The `Box` for the deadline cell becomes a `Box` containing both the `Canvas` (for the dashed ring) and the `Text` centred on top, instead of relying on `Modifier.border`.

**Alternative considered — keep solid border**: Simpler, but does not match the design. Rejected. — `Column` container replacing `OutlinedTextField` with `leadingIcon`

The Stitch design ("Task Board - Active Input State") shows the input area as a **`Column`-shaped container**, not a text field with a leading icon. The structure is:

```
When dates are set:
┌──────────────────────────────────────────────┐  ← rounded-2xl (16dp), border-primary when focused
│  Add a task...                               │  ← text input row (Row 1)
│  [⟳ Oct 24 - Oct 27]           [📅]         │  ← metadata row (Row 2), only when dates are set
└──────────────────────────────────────────────┘

When no dates are set:
┌──────────────────────────────────────────────┐
│  Add a task...                    [📅]       │  ← calendar icon inline in Row 1; no Row 2
└──────────────────────────────────────────────┘
```

The current `OutlinedTextField` with `leadingIcon = { DateChip(...) }` must be replaced with a custom container:

- **Outer container**: `Column`, `Modifier.border(borderWidth, borderColor, RoundedCornerShape(16.dp))`, clipped, `background(surfaceContainerLowest)`, `padding(horizontal = 16.dp, vertical = 8.dp)`. Border color tracks focus: `primary` when focused, `outlineVariant` when idle. Track focus via `Modifier.onFocusChanged`.
- **Row 1 (text)**: `BasicTextField` with `singleLine = true` and a `decorationBox` that renders the placeholder when the value is empty. Uses `bodyMedium` text style. When **no dates are set**, the calendar `IconButton` is rendered inline as a trailing element of this row (right-aligned).
- **Row 2 (metadata)**: Rendered **only when at least one date is set**. `Row` with `Arrangement.SpaceBetween`. Left side: `DateChip`. Right side: calendar `IconButton`. When no dates are set this row is omitted entirely — the calendar icon is already visible inline in Row 1.
- **`DateChip` redesign**: Pill shape (`RoundedCornerShape(50)`), background `MaterialTheme.colorScheme.primaryFixed`, text/icon color `MaterialTheme.colorScheme.onPrimaryFixedVariant`, thin border `MaterialTheme.colorScheme.primaryFixedDim`. Prepend a small calendar-repeat icon (use the closest available Material icon, e.g. `Icons.Default.DateRange` or `Icons.Outlined.EventRepeat` if available). Internal padding `horizontal = 8.dp, vertical = 4.dp`, gap `4.dp` between icon and text.

**Alternative considered — keep `OutlinedTextField` with `leadingIcon`**: Simpler code change, but cannot produce a second row below the text. Rejected; it does not match the Stitch design.

**Alternative considered — `OutlinedTextField` with `decorationBox` second row injected via `trailingIcon`**: M3's `OutlinedTextField` slot model does not support injecting a full-width row below the input text. Rejected.

**Focus border on a custom container**: Because `BasicTextField` does not draw its own border, focus state must be tracked manually with `var isFocused by remember { mutableStateOf(false) }` and `Modifier.onFocusChanged { isFocused = it.isFocused }` on the `BasicTextField`.

### D5: Deadline in notification body text

`NotificationHelper.showNotification(todoItem)` currently passes `text = ""`. The fix: compute the body text inside `showNotification`:

```kotlin
val formatter = DateTimeFormatter.ofPattern("MMM d")
val body = todoItem.deadline?.let { "Due: ${it.format(formatter)}" } ?: ""
publisher.showNotification(id = todoItem.id.toInt(), title = todoItem.text, text = body)
```

`DefaultNotificationPublisher.showNotification` already accepts and uses the `text` parameter for `setContentText`; no interface or publisher changes are needed.

**Note — pre-API 26**: `setContentText` is available across all API levels (it is part of `NotificationCompat.Builder`). No special fallback required.

## Risks / Trade-offs

- **Past-date blocking + `displayMonth` navigation**: If the user opens the picker in the current month, all days before today are blocked. If they navigate back to a previous month, all days will be blocked. This is intentional and correct; but if month-back navigation is not separately restricted (non-goal), the user can still navigate to a grey month. This is acceptable UX for the current scope.
- **Auto-advance UX mismatch**: If the user only wants to set an appear date without a deadline, the auto-advance means they now have to tap back to the APPEAR DATE card to confirm they are done. Mitigation: the DEADLINE card is optional — the user can simply tap "Confirm Schedule" immediately after the auto-advance without selecting a deadline date.
- **`NotificationHelper` deadline format coupling**: The notification body format (`"Due: MMM d"`) is now baked into `NotificationHelper`. If the display format needs to change globally, it must be changed here too. Low risk for this scope.
