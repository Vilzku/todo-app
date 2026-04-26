## Why

The app calls `enableEdgeToEdge()` to draw behind system bars, but the task input bar never applies the corresponding inset adjustments - so it physically overlaps the navigation buttons and, when the software keyboard opens, it stays pinned at the bottom of the screen rather than reflowing above the keyboard.

## What Changes

- Add `navigationBarsPadding()` to the bottom bar so it clears the system navigation buttons.
- Add `imePadding()` to the bottom bar (or its Scaffold wrapper) so the layout shifts upward when the software keyboard appears.
- Verify the `LazyColumn` content area continues to scroll correctly once the bottom bar gains dynamic height from `imePadding()` - `innerPadding` from `Scaffold` should propagate without an explicit override.
- Confirm `android:windowSoftInputMode` in `AndroidManifest.xml` is compatible with the Compose IME animation (edge-to-edge requires `adjustResize` or the Compose-handled approach via `WindowCompat`).

## Capabilities

### New Capabilities
*(none)*

### Modified Capabilities
- `main-screen-ui`: Add requirements that the task input bar SHALL be positioned above the system navigation bar at all times, and SHALL remain fully visible above the software keyboard when it is open.

## Impact

- **`app/src/main/java/com/vilzku/todoapp/MainActivity.kt`** - `TodoAppContent` Scaffold `bottomBar` modifier, and verification that `innerPadding` is propagated correctly to the content `Box` / `LazyColumn`.
- **`app/src/main/AndroidManifest.xml`** - review `windowSoftInputMode` for the `MainActivity` declaration.
- No changes to data, notification, receiver, or worker layers.
