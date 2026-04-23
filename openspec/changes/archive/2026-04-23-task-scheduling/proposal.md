## Why

Tasks currently surface as active the moment they are created, with no way to schedule them for a future date. Users need to create tasks ahead of time and have them appear — notification in the shade, card on the board — automatically on a chosen start date, with an optional deadline for awareness of when the work is due.

## What Changes

- Tasks gain two optional date fields: `activeFrom` (the date the task becomes visible and its notification fires) and `deadline` (informational due date).
- Tasks with a future `activeFrom` are stored immediately but held in a separate **Upcoming** section on the main board; they do not trigger a notification at creation.
- On the `activeFrom` date at **5:00 AM**, an exact alarm fires a new `TaskActivationReceiver` which posts the task's persistent notification and transitions it to the Active section.
- A new `AlarmScheduler` helper manages a single pending `AlarmManager` alarm, always pointed at the next date that has tasks to activate.
- `BootReceiver` is extended to reschedule the pending alarm after device reboot.
- `SelfHealingWorker` is extended to activate any tasks whose `activeFrom` has arrived but whose notification was missed (~2h safety net).
- The input bar gains a calendar **trailing icon** inside the text field that opens a **`DatePickerSheet`** bottom sheet for selecting an appear date and optional deadline.
- When dates are selected, a compact chip appears as the **leading element** inside the text field showing the chosen range (e.g., `Oct 24 – Oct 27`).
- Task cards display date metadata below the task text: `Appear: <date>` and/or `Due: <date>` when set.
- Room database schema is bumped from version 2 to 3 with a migration adding `activeFrom` and `deadline` as nullable TEXT columns.
- New manifest permissions: `USE_EXACT_ALARM` (API 33+, auto-granted); runtime check of `canScheduleExactAlarms()` on API 31–32.

## Capabilities

### New Capabilities

- `task-scheduling`: Tasks can be assigned an `activeFrom` date and an optional `deadline` date. Notification delivery is guaranteed at 5 AM on the `activeFrom` date via `AlarmManager.setExactAndAllowWhileIdle()`. Covers the data model changes (Room migration 2→3), `AlarmScheduler`, `TaskActivationReceiver`, alarm rescheduling on boot, and `SelfHealingWorker` extension.
- `scheduled-task-board`: UI surfaces scheduled tasks in a dedicated **Upcoming** section below the Active list, ordered by `activeFrom` ascending. Task cards show date metadata. The input bar provides a `DatePickerSheet` date-range picker (calendar trailing icon inside the text field, date chip as leading element when set) to assign dates at task creation time.

### Modified Capabilities

- `persistent-notifications`: For tasks with a future `activeFrom`, the notification is **not** posted at task creation; it is posted by `TaskActivationReceiver` at 5 AM on the `activeFrom` date. Tasks without `activeFrom` retain existing behavior (notification posted immediately on creation).
- `task-lifecycle`: Tasks with a future `activeFrom` exist in a **Scheduled** state — `status` remains `ACTIVE` in the database, but the task is filtered into the Upcoming section and has no active notification yet. The transition from Scheduled → Active occurs automatically on the `activeFrom` date.

## Impact

**Data layer**: `TodoItem`, `Converters`, `TodoDao`, `TodoRepository`, `TodoDatabase` (migration 2→3), exported Room schema JSON.

**Scheduling layer**: new `AlarmScheduler`, new `TaskActivationReceiver`; modified `BootReceiver`, `SelfHealingWorker`.

**UI layer**: `MainActivity` (two-section board, `DatePickerSheet`, updated `TodoItemCard`), `TodoViewModel` (new `scheduledTodos` StateFlow, updated `addTask` signature).

**Manifest**: `USE_EXACT_ALARM` permission, `TaskActivationReceiver` registration.

**Tests**: `MigrationTest` (MIGRATION_2_3), `TodoDaoTest` (new query coverage), new `TaskActivationReceiverTest`, updated `BootReceiverTest`.

**Dependencies**: No new external libraries required. `AlarmManager` and `java.time.LocalDate` (available from API 26; core library desugaring covers API 24–25) are used from the Android SDK.
