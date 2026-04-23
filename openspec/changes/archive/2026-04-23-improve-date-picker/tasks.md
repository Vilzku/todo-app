## 1. Past-Date Blocking in CalendarGrid

- [x] 1.1 In `CalendarGrid`, compute `val today = LocalDate.now()` inside the composable
- [x] 1.2 For each day cell, derive `val isPast = date.isBefore(today)` and pass it into the cell rendering
- [x] 1.3 Apply `color = onSurface.copy(alpha = 0.30f)` to the day number text when `isPast` is true
- [x] 1.4 Guard the `onDayClick` lambda: only invoke it when `!isPast`
- [x] 1.5 Write a Robolectric test in a new or existing test class verifying that `CalendarGrid` (or the click handler) does not invoke `onDayClick` for a date that is before today

## 2. Auto-Advance to Deadline After Appear-Date Selection

- [x] 2.1 In `DatePickerSheet`, update the `onDayClick` lambda: after setting `selectedActiveFrom = day`, immediately set `editingAppearDate = false`
- [x] 2.2 Write a unit test (or UI assertion) verifying that after selecting a valid appear date, the deadline card becomes the active editing target

## 3. Fix Range Strip Colour

- [x] 3.1 In `CalendarGrid`, fix the misnamed variable: change `MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)` to `MaterialTheme.colorScheme.primaryFixedDim.copy(alpha = 0.3f)` and rename the local val to `rangeColor` to avoid future confusion
- [x] 3.2 Confirm the middle-cell strip `Box` (full width) has no rounding so it connects seamlessly to the caps
- [x] 3.3 Confirm the start and end cap `Box`es have no `.clip()` applied — the date circles at each end provide the natural visual boundary; clipping rounds the edge that abuts the adjacent middle cell and breaks the seamless bar

## 3b. Dashed Border on Deadline Circle

- [x] 3b.1 Remove the `Modifier.border(BorderStroke(...), CircleShape)` from the deadline cell's `Box`
- [x] 3b.2 Replace with a `Canvas(modifier = Modifier.size(36.dp))` that draws a dashed circle using `drawCircle(..., style = Stroke(pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))))`
- [x] 3b.3 Layer the `Text` centred on top of the `Canvas` inside the same parent `Box`
- [x] 3b.4 Verify visually on emulator that the deadline shows a dashed ring, appear date shows a solid filled circle, and the range fill uses a light lavender tint

## 4. Restructure Input Bar (Column Container + Chip Below Text)

- [x] 4.1 Remove the `OutlinedTextField` from the bottom bar and replace it with a custom `Column` container: `Modifier.border(borderWidth, borderColor, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(surfaceContainerLowest).padding(horizontal = 16.dp, vertical = 8.dp)`
- [x] 4.2 Add a `var isFocused by remember { mutableStateOf(false) }` state; drive the border color (`primary` when focused, `outlineVariant` when idle) and border width (`2.dp` / `1.dp`) from it
- [x] 4.3 Place a `BasicTextField` as the first child of the column; attach `Modifier.onFocusChanged { isFocused = it.isFocused }`; use a `decorationBox` to render the placeholder text when the input is empty
- [x] 4.4 Add a second `Row(Arrangement.SpaceBetween)` below the `BasicTextField` as the metadata row: left side renders `DateChip` when dates are set, right side renders the calendar `IconButton` (always visible)
- [x] 4.5 Redesign `DateChip`: pill shape `RoundedCornerShape(50)`, background `primaryFixed`, text+icon color `onPrimaryFixedVariant`, border `primaryFixedDim`; prepend a small icon (use `Icons.Outlined.EventRepeat` if available, else `Icons.Default.DateRange`); gap `4.dp` between icon and label
- [x] 4.6 Remove the old `leadingIcon` and `trailingIcon` parameters from any remaining `OutlinedTextField` usage in the bottom bar

## 5. Deadline in Notification Body

- [x] 5.1 In `NotificationHelper.showNotification`, compute `val body = todoItem.deadline?.let { "Due: ${it.format(DateTimeFormatter.ofPattern("MMM d"))}" } ?: ""`
- [x] 5.2 Pass `text = body` to `publisher.showNotification(...)` instead of the hardcoded `text = ""`
- [x] 5.3 Add a Robolectric test in `NotificationHelperTest` (or equivalent): verify that when a `TodoItem` with a non-null deadline is passed to `showNotification`, the posted notification's `contentText` equals `"Due: <MMM d>"`
- [x] 5.4 Add a Robolectric test verifying that when `deadline` is null, the notification `contentText` is empty

## 6. Verification

- [x] 6.1 Run `./gradlew test` and confirm all tests pass with no regressions
- [x] 6.2 Run `./gradlew lint` and resolve any new lint warnings introduced by this change

