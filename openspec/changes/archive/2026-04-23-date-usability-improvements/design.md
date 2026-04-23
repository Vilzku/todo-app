## Context

The app has supported `activeFrom` and `deadline` date fields since the `scheduled-task-board` feature was shipped, but the date UX accumulated several usability gaps that were not part of that initial implementation:

- All user-facing labels say "Appear" — a jargon term not found in any standard calendar app.
- The date picker does not prevent a deadline from being set before the active-from date, producing a logically inconsistent schedule that the system silently accepts.
- Tasks past their deadline are visually identical to on-track tasks. Neither the task card nor the persistent notification surfaces any overdue state.
- Date labels always omit the year, making far-future dates ambiguous.
- The calendar grid's day-of-week row is hardcoded English single-characters — wrong column alignment in Monday-first locales.
- The month-back chevron is always enabled; after `improve-date-picker`'s past-date blocking lands, navigating to previous months will produce an all-greyed-out calendar with no affordance explaining why.
- When both dates are set, the DateChip renders `"Oct 24–Oct 27"` — a range notation that treats two semantically different dates (start of visibility vs. completion deadline) as equivalent interval endpoints.
- `HistoryScreen` uses `SimpleDateFormat` / `java.util.Date` while every other date-aware screen in the app uses `java.time.*`.

This change is intentionally sequenced to land after `improve-date-picker`, which handles past-date blocking, rounded range caps, the dashed deadline circle, the range fill colour fix, input bar restructure, and auto-advance. None of those concerns are revisited here.

## Goals / Non-Goals

**Goals:**
- Replace every user-facing "Appear" / "APPEAR DATE" label with "Active from" / "ACTIVE FROM".
- Block selection of a deadline that falls before the active-from date in the date picker.
- Show a three-tier deadline urgency indicator on task cards (`outline` → `tertiary` for tomorrow → `error` for today/overdue) and in the persistent notification body (with "Due tomorrow" / "Due today" / "Overdue · Due …" phrasing).
- Surface the deadline in the notification body for all tasks that have a deadline set.
- Display the year in formatted dates only when the date falls outside the current calendar year.
- Replace the hardcoded English day-of-week header row with locale-aware single-character labels.
- Disable the month-back chevron when `displayMonth == YearMonth.now()`.
- Improve the DateChip label to `"Active from Oct 24 · Due Oct 27"` (or the single-date variants) to surface semantics rather than suggest a continuous range.
- Replace `SimpleDateFormat` in `HistoryScreen` with a `java.time` equivalent.

**Non-Goals:**
- Past-date blocking on individual day cells — handled by `improve-date-picker`.
- Dashed deadline circle, rounded range caps, range fill colour fix — handled by `improve-date-picker`.
- Input bar restructure (`OutlinedTextField` → `BasicTextField`) — handled by `improve-date-picker`.
- Sorting overdue tasks to the top of the Active section.
- Adding an overdue badge to the notification icon.
- Any new DAO queries or Room schema changes.
- Deadline enforcement (blocking task creation if deadline has passed — deadline remains informational for completion tracking only).

## Decisions

### 1. Overdue detection: UI layer, not DAO

**Decision**: Compute `val isOverdue = item.deadline != null && item.deadline.isBefore(LocalDate.now())` inline inside the `TodoItemCard` composable, not in the DAO or ViewModel.

**Rationale**: Overdue state is a pure display concern that requires no database read — the data is already present in the `TodoItem` that was fetched for the card. Computing it in SQL would require a new query or a computed column; doing it in the ViewModel would add platform-date logic to a class meant for state management. The composable is recomposed on every list update (which happens at minimum on resume), so the check stays fresh across day boundaries without additional plumbing.

**Alternative considered**: A derived `StateFlow<List<OverdueTaskId>>` in the ViewModel that re-emits at midnight via a `ticker`-style coroutine. Rejected — adds complexity for no user-visible benefit in an app where the user typically resumes to the task board, triggering a recompose anyway.

### 2. Deadline urgency colours: three-tier system

**Decision**: Map deadline proximity to three colour tokens, computed inline in `TodoItemCard`:

| Condition | Token | Semantic |
|-----------|-------|----------|
| `deadline > tomorrow` | `MaterialTheme.colorScheme.outline` | Normal / no urgency |
| `deadline == LocalDate.now().plusDays(1)` | `MaterialTheme.colorScheme.tertiary` | Caution — due tomorrow |
| `deadline <= LocalDate.now()` | `MaterialTheme.colorScheme.error` | Urgent — due today or overdue |

No icon is added to the metadata line in any tier.

**Rationale**: Three tiers give the user an actionable visual gradient: "fine", "heads up — tomorrow", "act now". `error` remains the right M3 token for the most urgent tier (today-or-past). `tertiary` is the most semantically appropriate caution token available in M3's colour system; it is distinct from `primary`/`secondary`/`error` and maps to a warm accent in most generated Material themes. A two-tier system (overdue / not-overdue) was the original design but failed to distinguish the "deadline is tomorrow" case, which is meaningfully different UX from "deadline is two weeks away". No icon is added to avoid clutter in the compact metadata row.

### 3. Deadline validation: picker click handler, same layer as past-date guard

**Decision**: In `DatePickerSheet`'s `onDayClick` block, enforce the `activeFrom <= deadline` invariant symmetrically in both editing modes:
- When `editingAppearDate == false` (user is selecting a deadline), check `!selectedDate.isBefore(selectedActiveFrom ?: selectedDate)`. If the check fails, do nothing.
- When `editingAppearDate == true` (user is selecting an active-from date), check `!selectedDate.isAfter(selectedDeadline ?: selectedDate)`. If the check fails, do nothing.

Both guards use silent no-op — no visual feedback beyond the day being tappable but producing no change — consistent with past-date blocking behaviour.

**Rationale**: The same `onDayClick` handler is where `improve-date-picker` adds past-date blocking. Putting both date-order validations here keeps all selection constraints in one place. The guard must be symmetric because users can switch back to appear-mode and change the active-from date after having already set a deadline; enforcing only one direction leaves a path to an inconsistent `activeFrom > deadline` state.

**Alternative considered**: Show a `SnackBar` or `Toast` explaining the conflict. Rejected — the visual state of the picker (the already-selected circles for both dates) makes the constraint self-evident; inline error text adds maintenance cost.

### 3a. Conditional auto-advance: only on first active-from selection

**Decision**: In `DatePickerSheet`'s `onDayClick` handler, after setting `selectedActiveFrom = day`, only auto-advance to deadline mode (`editingAppearDate = false`) when `selectedDeadline == null`. When a deadline is already set, the user stays in active-from editing mode.

**Rationale**: The original auto-advance was designed for the initial date-selection flow: pick active-from, then immediately pick a deadline. When the user returns to modify the active-from date (after both dates are already set), auto-advancing to deadline mode is unexpected — the user explicitly tapped the ACTIVE FROM card to edit that date and would not expect the focus to jump away after changing it. Conditioning on `selectedDeadline == null` preserves the convenient first-time flow while avoiding the mode-switch surprise on subsequent edits.

### 4. Year-conditional date format: shared helper function

**Decision**: Extract `fun formatDate(date: LocalDate): String` — returns `DateTimeFormatter.ofPattern("MMM d").format(date)` when `date.year == LocalDate.now().year`, else `DateTimeFormatter.ofPattern("MMM d, yyyy").format(date)`. Place this as a package-level private function in `MainActivity.kt` and use it everywhere the `"MMM d"` formatter was previously inlined.

**Rationale**: The same `"MMM d"` pattern is used in at least four places (`TodoItemCard`, `DateChip`, `DateHeaderCard`, `DatePickerSheet` month header sub-labels). A single helper avoids duplication and makes the year rule consistent.

**Alternative considered**: A Kotlin extension on `LocalDate`. Acceptable but adds a new file for a one-liner; a private top-level function in `MainActivity.kt` keeps the change localised.

### 5. Locale-aware day-of-week headers

**Decision**: Use `WeekFields.of(Locale.getDefault()).firstDayOfWeek` to determine which `DayOfWeek` sits in column 0, then populate the 7 header labels with `DayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())` cycling from the first day of the week. The `startOffset` calculation in `CalendarGrid` must use the same locale-derived first-day to remain aligned.

**Rationale**: `java.time.format.TextStyle.NARROW` gives the shortest locale-appropriate label (one or two characters). `WeekFields` is the standard `java.time` API for locale week structure and is available from API 26 — within the app's min SDK 24 range only via desugaring, which is already enabled in this project via core library desugaring.

**Alternative considered**: Hardcode `"Mo Tu We Th Fr Sa Su"` for Monday-first and detect locale. Rejected — fragile and unmaintainable.

### 6. Month navigation floor

**Decision**: Wrap the leading chevron `IconButton` as `enabled = displayMonth > YearMonth.now()`. When disabled, the icon renders at reduced alpha (Material3 default disabled state) with no click handler.

**Rationale**: After `improve-date-picker` lands, every day in a past month is blocked. Disabling the chevron itself removes the confusion of an interactive control that navigates to an entirely un-selectable state. `YearMonth.now()` is called at composition time; any recompose triggered by the user navigating forward will update the enabled state correctly.

### 7. DateChip label format

**Decision**: Change the DateChip label from `"Oct 24–Oct 27"` / `"Oct 24"` / `"Due: Oct 27"` to:
- Both dates: `"Active from Oct 24 · Due Oct 27"`
- Active-from only: `"Active from Oct 24"`
- Deadline only: `"Due Oct 27"`

**Rationale**: The range dash (`–`) is visually identical to any date-range control and implies the two dates are symmetric endpoints of the same kind. Making the role of each date explicit matches the terminology used in the card metadata line and picker headers.

**Alternative considered**: `"Oct 24 → Due Oct 27"` (arrow). Rejected — on small screens the arrow glyph was harder to read at chip text size than the centred-dot separator.

### 8. Notification deadline text: four-case body

**Decision**: In `NotificationHelper.showNotification(item: TodoItem)`, compute the body text as follows (all comparisons against `today = LocalDate.now()` evaluated at call time):

| Condition | Body text |
|-----------|-----------|
| `deadline == null` | `""` (empty) |
| `deadline < today` | `"Overdue · Due ${formatDate(deadline)}"` |
| `deadline == today` | `"Due today"` |
| `deadline == today.plusDays(1)` | `"Due tomorrow"` |
| `deadline > today.plusDays(1)` | `"Due ${formatDate(deadline)}"` |

The `formatDate` helper from decision 4 is extracted to a shared location accessible from `NotificationHelper`.

**Rationale**: The notification body is the only urgency signal available in the notification shade (text colour cannot be set on notification body text). Surfacing distinct phrasing for "tomorrow" and "today" makes the urgency legible without visual styling. The "Due today" and "Due tomorrow" special cases mirror common calendar app conventions and are immediately understood without a date to parse. `NotificationHelper` is the domain facade that constructs notification content; adding all four cases here keeps the logic in one place and avoids coupling `DefaultNotificationPublisher` to date logic. The `NotificationPublisher` interface already accepts `text: String`, so no interface change is required.

**Note on overlap with `improve-date-picker` task 5**: That task also targets `NotificationHelper` to surface deadline text. If `improve-date-picker` is implemented first, this change extends its work to add the overdue prefix and the tomorrow/today special cases. If this change lands first, it subsumes task 5. Either ordering is safe; the final state is the same.

### 9. `SimpleDateFormat` → `java.time` in `HistoryScreen`

**Decision**: Replace `SimpleDateFormat("MMM d, hh:mm a", Locale.getDefault())` and the `.format(Date(timestamp))` calls with `DateTimeFormatter.ofPattern("MMM d, hh:mm a", Locale.getDefault())` operating on `Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDateTime()`.

**Rationale**: Purely a technical consistency fix. `SimpleDateFormat` is not thread-safe, though the current usage happens to be safe since a new instance is created each recompose. The `java.time` API is the project standard and handles timezone semantics more explicitly.

### 10. Deselect on re-tap: mode-aware only

**Decision**: In `DatePickerSheet`'s `onDayClick` handler, add a deselect check before the normal assignment: if `editingAppearDate == true` and `day == selectedActiveFrom`, clear `selectedActiveFrom` and return without auto-advancing; if `editingAppearDate == false` and `day == selectedDeadline`, clear `selectedDeadline` and return. In both deselect paths the user remains in the current editing mode.

**Rationale**: Mode-aware deselect is the minimal and predictable contract. Tapping the *other* mode's selected date is a valid action (move the current selection there) and must not be hijacked. Auto-advance fires only on new selection; deselecting implies the user wants to pick a different date, so staying in the current mode is correct.

**Alternative considered**: Global deselect — tapping any currently-selected date deselects it regardless of mode. Rejected: tapping the appear date while in deadline mode is a valid "set deadline = appear date" action; intercepting it would be surprising.

### 11. Same-date visual: dashed onPrimary inner ring

**Decision**: When `isAppear && isDeadline` (both dates coincide), render the cell with the same solid primary fill as a normal appear date, then draw a `Canvas` dashed ring in `MaterialTheme.colorScheme.onPrimary` at a radius inset by approximately 4 dp from the cell edge (`(size.minDimension / 2) - 4.dp.toPx()`), using the same dash parameters as the existing deadline circle (`floatArrayOf(6f, 4f)`, stroke 1.5 dp). Day number text remains `onPrimary`.

**Rationale**: Layering the dashed ring in `onPrimary` (white in light theme) against the primary fill creates strong contrast without changing cell size or layout. It reuses the established dashed-circle language (dashed = deadline) adapted for the overlay case — the signal is learnable without explanation. The cell geometry is unchanged because the ring sits inside the existing 36 dp circle.

**Alternative considered**: Outer dashed halo — scale the solid fill to ~28 dp and draw the dashed ring at full 36 dp radius. Rejected: alters the apparent size of same-date cells relative to their neighbours, making some dates look visually larger.

### 12. Same-date label collapse

**Decision**: When `activeFrom == deadline` (same non-null date):
- `DateChip` label: `"Active & due ${formatDate(date)}"` — replaces the normal two-part form.
- `TodoItemCard` metadata line: `"Active & due: ${formatDate(date)}"` — replaces the separate `"Active from: … · Due: …"` expansion.

Both paths depend on the `formatDate` helper from Decision 4 being in place.

**Rationale**: The expanded form `"Active from Oct 24 · Due Oct 24"` repeats the same date twice, which reads as redundant at best and as two distinct dates at worst. A collapsed label makes the same-day semantics unambiguous.

**Alternative considered**: Keep the expanded form with a parenthetical `"(same day)"`. Rejected — adds noise rather than reducing it.

## Risks / Trade-offs

- **[Risk] `improve-date-picker` timeline overlap** — If both changes are implemented concurrently, the `NotificationHelper` deadline text (this change, decision 8) and the `improve-date-picker` task 5 will touch the same line. → Mitigation: implement this change after `improve-date-picker` is archived, or explicitly note during code review that task 5 is superseded.

- **[Risk] Locale-aware day labels produce two-character strings in some locales** — `TextStyle.NARROW` returns a single character in English but may return two characters in others (e.g. some CJK locales use full characters). → Mitigation: the grid cell width is already sized to fit the day number; a slightly wider header label is cosmetically acceptable.

- **[Risk] `WeekFields` + desugaring edge case on API 24** — `WeekFields.of(Locale)` is part of `java.time` which requires core library desugaring on API < 26. The project already enables desugaring. → No mitigation needed beyond verifying `coreLibraryDesugaringEnabled = true` in `build.gradle.kts`.

- **[Trade-off] Silent no-op for invalid deadline selection** — A user tapping a deadline day before the active-from date sees nothing happen. This is consistent but could be surprising. The mitigating factor is that the visual state of the picker (the active-from circle clearly visible) makes the constraint implicit.
