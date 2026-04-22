## Why

The current `MainActivity` uses an unstyled, placeholder-grade Compose layout that does not reflect the product's visual identity. A polished design exists in Stitch ("Persistent Task Notifications" project) and should be implemented to give the app a coherent, production-quality UI. This change implements only the primary task board screen — task input and task cards — deferring calendar views, history, and other unbuilt features to later changes.

## What Changes

- Replace the existing Compose layout in `MainActivity` with a new task-board design matching the Stitch "Task Board (Refined)" screen.
- **Top app bar**: fixed white header with bold "Todo" title (Deep Indigo). The history icon present in the Stitch design MUST NOT be rendered — history is not yet implemented and must not appear in the UI at all (not even as a disabled/greyed element).
- **Task cards**: each active task rendered as a card (`surface-container-lowest` bg, `outline-variant` border, `rounded-lg` corners, subtle shadow) showing the task title and a `check_circle` completion button on the trailing edge.
- **Bottom input bar**: fixed bar at the bottom of the screen containing a pill-shaped `TextField` and a round `primary`-filled FAB that submits the new task. The calendar icon present in the Stitch design MUST NOT be rendered — date/deadline input is not yet implemented and must not appear in the UI at all (not even as a disabled/greyed element). Similarly, the date chip shown in the active-input state of the Stitch design MUST NOT be rendered.
- **Design-system tokens**: update the app's Material3 theme to match the Stitch design system — Deep Indigo primary (`#1A237E`), off-white surface (`#f9f9fb`), Inter typeface, 8 dp corner radius.
- **General rule**: any UI element in the Stitch design that belongs to a feature not yet implemented MUST be entirely absent from the rendered layout. Disabled or hidden-but-present states are not acceptable.

## Capabilities

### New Capabilities
- `main-screen-ui`: Visual design and layout spec for the primary task-board screen (top app bar, task card component, bottom input bar).

### Modified Capabilities
- `task-lifecycle`: The task completion action is now also available directly from the in-app task card (the `check_circle` button), not only from the persistent notification. The requirement must be broadened to cover both interaction points.

## Impact

- `app/src/main/java/com/vilzku/todoapp/MainActivity.kt` — entire Compose layout replaced.
- `app/src/main/java/com/vilzku/todoapp/ui/theme/` — `Color.kt` and `Theme.kt` updated to match Stitch design-system tokens (primary, surface, typography).
- `app/src/main/java/com/vilzku/todoapp/ui/TodoViewModel.kt` — `completeTask` already exists; no new logic needed, only new call sites from the UI.
- No data-layer or notification-layer changes required.
