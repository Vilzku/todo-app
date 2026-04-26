## 1. Scaffold Inset Configuration

- [x] 1.1 Add `contentWindowInsets = WindowInsets(0, 0, 0, 0)` parameter to the `Scaffold` in `TodoAppContent` to opt out of automatic system-inset propagation and prevent double-counting the nav bar height

## 2. Bottom Bar Inset Modifiers

- [x] 2.1 Add `Modifier.imePadding()` to the outer `Surface` in the `bottomBar` lambda so the bar lifts above the software keyboard when it opens
- [x] 2.2 Add `Modifier.navigationBarsPadding()` to the inner `Row` (the one containing the text field and add button) so the row content clears the system navigation bar while the Surface background bleeds to the screen edge
- [x] 2.3 Verify the `HorizontalDivider` sits above the nav bar area (it is inside the `Surface` above the `Row`, so it should be correct once the inner `Row` carries `navigationBarsPadding()`)

## 3. Content Area Verification

- [x] 3.1 Confirm `innerPadding` is passed unchanged to the content `Box` and `LazyColumn` - no additional manual `imePadding()` or `navigationBarsPadding()` should be needed in the content lambda since Scaffold re-measures the bottomBar and updates `innerPadding.calculateBottomPadding()` automatically

## 4. Imports

- [x] 4.1 Add any missing imports in `MainActivity.kt`: `androidx.compose.foundation.layout.WindowInsets`, `androidx.compose.foundation.layout.imePadding`, `androidx.compose.foundation.layout.navigationBarsPadding`

## 5. Tests

- [x] 5.1 Add a Robolectric test in `TodoAppContentTest` (or a new `MainActivityInsetTest`) that asserts `TodoAppContent` composes without crash and that the `Scaffold` bottom bar is present - use `composeTestRule.onNodeWithText("Add a task...")` to confirm the input is reachable
- [x] 5.2 Verify existing UI tests still pass (`./gradlew test`) - the inset changes should not affect any existing test assertions
