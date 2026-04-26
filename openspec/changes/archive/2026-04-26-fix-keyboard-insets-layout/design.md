## Context

The app calls `enableEdgeToEdge()` in `MainActivity.onCreate`, which internally calls `WindowCompat.setDecorFitsSystemWindows(window, false)`. This opts the app into full edge-to-edge rendering: the layout draws behind the status bar, navigation bar, and the IME (software keyboard). The app is then responsible for applying inset modifiers so interactive content stays clear of system chrome.

`TodoAppContent` uses a Material3 `Scaffold` with a `bottomBar` that hosts the task input row. The `Scaffold` is created with its default `contentWindowInsets = ScaffoldDefaults.contentWindowInsets` (resolves to `WindowInsets.systemBars`). The `bottomBar` Surface and its inner Row have no inset modifiers at all. This produces two distinct bugs:

1. **Nav bar overlap**: The bar draws behind the gesture-navigation stripe or 3-button nav row because nothing applies `navigationBarsPadding()` to it.
2. **Keyboard overlap**: When the IME appears, no modifier shifts the bar upward, so the input row stays hidden behind the keyboard.

Only `MainActivity.kt` is affected. No data, notification, receiver, or worker changes are required.

## Goals / Non-Goals

**Goals:**
- The task input bar is always visually clear of system navigation buttons.
- The task input bar moves above the software keyboard when it opens.
- The `LazyColumn` content list correctly shrinks its bottom padding when bar height changes dynamically (i.e. `innerPadding` from Scaffold reflects the new bar height automatically).

**Non-Goals:**
- Smooth animated IME slide (standard inset recomposition is sufficient).
- Changes to `HistoryScreen` layout (separate screen; its insets are out of scope).
- Any visual redesign of the bottom bar, input field, or task cards.
- Changes outside `MainActivity.kt`.

## Decisions

### Decision 1: Zero out Scaffold's contentWindowInsets

**Choice**: Set `contentWindowInsets = WindowInsets(0, 0, 0, 0)` on the `Scaffold`.

**Why**: By default, `ScaffoldDefaults.contentWindowInsets` propagates `WindowInsets.systemBars` into `innerPadding.calculateBottomPadding()`. If we also apply `navigationBarsPadding()` inside the `bottomBar`, the nav-bar height is counted twice (once from `contentWindowInsets`, once from the modifier inside the bar). Zeroing out `contentWindowInsets` keeps the accounting in one place: the bar itself.

**Alternative considered**: Leave `contentWindowInsets` at default and rely on it for the nav bar, skipping `navigationBarsPadding()` inside the bar. Rejected - the bar's background `Surface` would still draw over the nav buttons; the row content would be correct but the `HorizontalDivider` and `surfaceContainerLowest` fill would visually underlap the nav bar.

### Decision 2: Apply imePadding() to the bottomBar Surface

**Choice**: Add `Modifier.imePadding()` to the outer `Surface` in `bottomBar`.

**Why**: `imePadding()` on the Surface adds bottom padding equal to the current IME inset height. Because the Surface now has dynamic height, Scaffold re-measures the `bottomBar` on each IME transition and updates `innerPadding.calculateBottomPadding()` automatically. The `LazyColumn` content area shrinks to fit without any additional modifier in the content lambda.

**Alternative considered**: Add `imePadding()` to a wrapper around the entire `Scaffold`. This also shifts content upward but leaves the Scaffold itself occupying only the non-IME portion of the screen, which causes visible layout jumps during keyboard animation. Rejected.

**Alternative considered**: Set `contentWindowInsets = WindowInsets.ime.union(WindowInsets.systemBars)`. This propagates IME height through `innerPadding` to the content, but does NOT move the `bottomBar` - the bar stays pinned behind the keyboard. Rejected.

### Decision 3: Apply navigationBarsPadding() to the inner Row

**Choice**: Add `Modifier.navigationBarsPadding()` to the `Row` inside the `bottomBar` Column, not to the outer Surface.

**Why**: Applying it to the inner Row (not the Surface) lets the Surface background extend to the physical screen edge - the `HorizontalDivider` and `surfaceContainerLowest` fill bleed into the nav bar zone. This is standard Material3 bottom-bar visual treatment (full-bleed background, padded content). Applying it to the outer Surface would leave a visually jarring gap between the bar background and the screen bottom edge.

### Decision 4: No windowSoftInputMode change

**Choice**: Do not add or modify `android:windowSoftInputMode` in `AndroidManifest.xml`.

**Why**: `enableEdgeToEdge()` already disables legacy window resizing by setting `setDecorFitsSystemWindows(false)`. Compose handles IME reflow entirely through `WindowInsets.ime`. Setting `adjustResize` or `adjustPan` conflicts with edge-to-edge inset handling on API 30+ and would reintroduce the visual bugs being fixed here.

## Risks / Trade-offs

- **Risk**: Zeroing `contentWindowInsets` means horizontal insets (left/right for foldables or landscape display cutouts) are no longer handled automatically.
  - **Mitigation**: Acceptable for a portrait-first layout. If landscape or foldable support is added, horizontal insets should be revisited at that point.

- **Risk**: On API 24-29 there is no gesture navigation; the 3-button nav bar is always present and typically taller. `navigationBarsPadding()` adapts at runtime to the reported nav bar height, so no special handling is needed.

- **Risk**: If a future screen embeds `TodoAppContent` inside another composable that also applies inset modifiers, insets could be double-applied.
  - **Mitigation**: Document clearly that all system insets for the main screen are handled inside `TodoAppContent`'s own `Scaffold`.
