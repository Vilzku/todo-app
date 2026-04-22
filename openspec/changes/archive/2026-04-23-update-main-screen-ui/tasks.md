## 1. Color scheme

- [x] 1.1 Replace the six placeholder color vals in `Color.kt` with the full "Focused Intent" M3 color role set: `primary` (#1A237E), `onPrimary`, `primaryContainer` (#1A237E), `onPrimaryContainer`, `secondary` (#5B5E68), `onSecondary`, `secondaryContainer`, `onSecondaryContainer`, `surface` / `background` (#F9F9FB), `onSurface`, `onSurfaceVariant`, `outline` (#767683), `outlineVariant` (#C6C5D4), `surfaceContainerLowest` (#FFFFFF), `surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`, `surfaceContainerHighest`, `error`, `onError`

## 2. Theme

- [x] 2.1 Delete `DarkColorScheme`, `darkTheme` parameter, `dynamicColor` parameter, and all associated conditional branches from `Theme.kt`
- [x] 2.2 Expand `LightColorScheme` in `Theme.kt` to pass all color roles defined in task 1.1
- [x] 2.3 Simplify `TODOAppTheme` to take no theme/color parameters and apply `LightColorScheme` unconditionally

## 3. Typography

- [x] 3.1 Verify `androidx.compose.ui.text.googlefonts` is available via the Compose BOM; add `ui-text-google-fonts` artifact to `build.gradle.kts` if not already present (version managed by BOM — no explicit version in `libs.versions.toml`)
- [x] 3.2 Rewrite `Type.kt`: load Inter via `GoogleFont` provider with `FontFamily.SansSerif` as the fallback; define `bodyLarge` (16sp/400), `bodyMedium` (14sp/400), `titleLarge` (22sp/500), `titleMedium` (16sp/600), and `labelSmall` (11sp/500) roles

## 4. Top app bar

- [x] 4.1 Replace the existing `TopAppBar` in `TodoApp` with a plain white bar showing only the bold "Todo" title — no `actions` block, no icon buttons

## 5. Task cards

- [x] 5.1 Rewrite `TodoItemCard`: use `Card` with `containerColor = MaterialTheme.colorScheme.surfaceContainerLowest`, `border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)`, and `defaultElevation = 0.dp`
- [x] 5.2 Replace `Icons.Default.Check` / `IconButton` with `Icons.Outlined.CheckCircle` (28dp) tinted `MaterialTheme.colorScheme.outlineVariant`; keep the same `onComplete` callback

## 6. Bottom input bar

- [x] 6.1 Remove the `floatingActionButton` slot and the inline `OutlinedTextField` from the current `Scaffold` layout
- [x] 6.2 Add a `bottomBar` slot to `Scaffold` containing a `Surface` with a top border (`outlineVariant`, 1 dp) — this is the input bar container
- [x] 6.3 Inside the input bar, place a pill-shaped `TextField` (`RoundedCornerShape(50%)`): no label, placeholder "Add a task...", `singleLine = true`, `surfaceContainerLowest` background, `outlineVariant` unfocused border, `primary` focused border; no trailing or leading icons
- [x] 6.4 Place a circular filled `IconButton` (48dp, `primary` background, `onPrimary` icon, `Icons.Default.Add`) to the right of the text field; tapping it calls `viewModel.addTask(inputText)` and clears the field

## 7. Tests

- [x] 7.1 Add a Robolectric UI test: launching `TodoApp` with a pre-populated list of active tasks renders a card for each task title
- [x] 7.2 Add a Robolectric UI test: tapping the `check_circle` button on a task card calls `completeTask` and the card is no longer present
- [x] 7.3 Add a Robolectric UI test: typing a title and tapping the add button calls `addTask` with the correct text and clears the input field
- [x] 7.4 Add a Robolectric UI test: tapping the add button with an empty input field does not call `addTask`
- [x] 7.5 Add a Robolectric UI test: the task board layout contains no node with content description matching "History" or "history"
- [x] 7.6 Add a Robolectric UI test: the input bar contains no node with content description matching "calendar", "date", or "deadline"
