## Why

The app has no way to review completed tasks. Users have no visibility into what they've accomplished — the task board only shows active tasks, and completed tasks vanish with no record. Adding a History screen provides a permanent, timestamped log of completed work accessible from the task board.

## What Changes

- A `history` icon button is added to the top-right of the task board app bar as the entry point to the History screen
- A new History screen lists all `DONE` tasks in reverse-chronological order, showing each task's title plus its creation and completion timestamps
- `TodoItem` gains `createdAt` and `completedAt` timestamp fields to power the history display
- The existing `main-screen-ui` prohibition on history navigation is removed and replaced with a requirement that the history icon is present

## Capabilities

### New Capabilities
- `task-history`: History screen navigation entry point, the history list screen UI, and data requirements for per-task creation and completion timestamps

### Modified Capabilities
- `main-screen-ui`: Replace "history navigation absent" prohibition with a requirement that a `history` icon is present in the trailing slot of the task board app bar

## Impact

- `data/TodoItem.kt` — add `createdAt: Long` and `completedAt: Long?` columns; Room schema migration required
- `data/TodoDao.kt` — new query returning `DONE` tasks ordered by `completedAt DESC`
- `data/TodoRepository.kt` — expose new `getDoneTasksFlow()` / suspend query
- `ui/TodoViewModel.kt` — new `StateFlow` for the completed-task list
- New Compose screen (e.g., `ui/HistoryScreen.kt`)
- `MainActivity.kt` — navigation wiring between task board and history screen
