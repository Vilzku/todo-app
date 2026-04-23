## Context

The app is a single-screen Compose application (`MainActivity`) backed by an MVVM stack: `TodoViewModel` → `TodoRepository` → `TodoDao` → Room DB (version 1). `TodoItem` currently has three fields: `id`, `text`, and `status` (`ACTIVE`/`DONE`). There are no timestamps. The task board lists only `ACTIVE` tasks; completed tasks are retained in the DB with `DONE` status but are never surfaced in the UI. The `main-screen-ui` spec currently _prohibits_ a history navigation element.

## Goals / Non-Goals

**Goals:**
- Add `createdAt` and `completedAt` timestamp columns to `TodoItem` with a Room migration (v1 → v2)
- Expose a `getDoneTasksFlow()` query in the DAO/repository ordered by `completedAt DESC`
- Add a `history` icon button to the task board app bar as the navigation entry point
- Implement a `HistoryScreen` Compose screen that lists completed tasks with formatted timestamps
- Wire navigation in `MainActivity` using a simple boolean state flag (no Navigation component)
- Extend `TodoViewModel` to expose a `doneTasksFlow` StateFlow alongside the existing active-tasks flow

**Non-Goals:**
- Deleting or clearing history
- Filtering, searching, or sorting the history list
- Pagination (the list is expected to be small)
- Per-task detail view from history
- Editing or re-activating tasks from history

## Decisions

### 1. Navigation: state flag vs. Compose Navigation

**Decision**: Toggle between task board and history screen using a `Boolean` state variable in `MainActivity` (`showHistory`) rather than adding the Compose Navigation component.

**Rationale**: The app has exactly two screens with a simple push/pop relationship. Adding `androidx.navigation:navigation-compose` for a two-screen app introduces dependency weight, a `NavController`, and a route string system that are all unnecessary here. A state toggle keeps the code flat, predictable, and consistent with the app's existing single-Activity, no-navigation-library architecture.

**Alternative considered**: Compose Navigation — rejected due to overhead for a two-screen app.

### 2. Timestamp storage: epoch millis as `Long`

**Decision**: Store `createdAt: Long` (non-null, default `System.currentTimeMillis()`) and `completedAt: Long?` (nullable, set to `null` on insert, set to `System.currentTimeMillis()` on completion).

**Rationale**: Epoch millis are natively supported by Room without a TypeConverter, are unambiguous across time zones, and are easily formatted by `java.text.SimpleDateFormat`. The nullable `completedAt` cleanly represents "not yet completed."

**Alternative considered**: `Instant` / `java.util.Date` with a TypeConverter — rejected to avoid adding a converter for a simple two-field requirement.

### 3. Room migration: destructive fallback disabled, explicit migration provided

**Decision**: Provide an explicit `Migration(1, 2)` that adds the two new columns with defaults (`createdAt DEFAULT 0`, `completedAt DEFAULT NULL`). Pre-existing `DONE` rows will have `createdAt = 0` and `completedAt = null`, which the UI treats as "unknown" and omits the timestamp label.

**Rationale**: Keeping user data across upgrades is table-stakes for a to-do app. Pre-existing rows getting sentinel values is acceptable — there will be few if any in practice.

**Alternative considered**: `fallbackToDestructiveMigration()` — rejected; it deletes all user data.

### 4. ViewModel scope: single ViewModel, new StateFlow

**Decision**: Add `doneTasksFlow: StateFlow<List<TodoItem>>` to the existing `TodoViewModel` rather than creating a separate `HistoryViewModel`.

**Rationale**: The history screen is read-only and shares the same `TodoRepository` already injected into `TodoViewModel`. Splitting view models for a read-only derived view adds boilerplate without benefit at this scale.

### 5. Timestamp display format

**Decision**: Format timestamps as `"MMM d, hh:mm a"` (e.g., "Oct 24, 09:15 AM") using `SimpleDateFormat` with the device's default locale. Rows with `createdAt == 0L` or `completedAt == null` omit the respective label.

## Risks / Trade-offs

- **Migration regression** → Covered by running the existing Robolectric DAO tests against the migrated schema. A `MigrationTestHelper` test should be added.
- **Pre-existing DONE tasks show no timestamps** → Acceptable given the sentinel-value approach; the UI simply hides the timestamp labels for those rows.
- **No back gesture handling with state-flag approach** → `BackHandler` Compose API must be used inside `HistoryScreen` to intercept the system back press and set `showHistory = false`, otherwise the back button will close the app.
- **Large history lists** → Not addressed (non-goal). If the list grows very large in future, lazy paging can be introduced later without changing the spec.
