## Context

The app currently posts a persistent notification for every task at the moment of creation, and `TodoItem` has no concept of dates beyond `createdAt` and `completedAt`. The DAO's `getActiveTodosFlow()` returns all `status = 'ACTIVE'` rows unconditionally. The `BootReceiver` re-emits notifications for all active tasks after reboot, and `SelfHealingWorker` fills any gaps every ~2 hours.

This change introduces two new optional date fields — `activeFrom` and `deadline` — and the infrastructure to fire notifications reliably at a scheduled future date (5:00 AM on `activeFrom`). Tasks without `activeFrom` continue to behave exactly as today.

## Goals / Non-Goals

**Goals:**
- Store `activeFrom` and `deadline` as optional, independent date fields on every task.
- Guarantee notification delivery at 5:00 AM on `activeFrom`, surviving Doze mode and device reboots.
- Surface scheduled tasks in a dedicated Upcoming section on the main board.
- Provide a date-range picker UI (bottom sheet, opened from the input bar) matching the Stitch design.
- Extend `SelfHealingWorker` and `BootReceiver` to cover missed activations.

**Non-Goals:**
- Time-of-day selection — dates only, activation always at 5:00 AM.
- Editing dates on an existing task after creation.
- Recurring tasks or repeat schedules.
- Snooze or defer functionality.
- Push/server-side notification delivery.

## Decisions

### 1. Date storage format: ISO string (TEXT) rather than epoch milliseconds

`activeFrom` and `deadline` are stored as nullable `TEXT` columns in the format `"YYYY-MM-DD"` (e.g., `"2026-04-30"`), mapped to `java.time.LocalDate` via a Room `TypeConverter`.

**Rationale:** ISO strings are human-readable in the SQLite file, sort correctly with plain string comparison (`activeFrom <= :today` works with `"2026-04-30"` as the bound), and avoid all timezone ambiguity that comes with epoch milliseconds for date-only values. Epoch milliseconds would require normalising to midnight in the device's local timezone — an invisible footgun.

**Alternatives considered:**
- *Epoch milliseconds (Long)*: Already used for `createdAt`/`completedAt` but those are true timestamps. Carrying a timezone-normalised midnight epoch for a date-only value is fragile.
- *Julian day number (Int)*: Sortable and compact, but opaque and requires a non-obvious converter. ISO string is clearer.

### 2. Task state model: no new status value; filter by date at query time

`TaskStatus` retains only `ACTIVE` and `DONE`. A task with `activeFrom > today` is still `ACTIVE` in the database — it is the UI layer (ViewModel + DAO queries) that separates "visible active" from "scheduled" by comparing `activeFrom` to today's date.

**Rationale:** Adding a `SCHEDULED` status would require updating every existing query, consumer, and test that references `ACTIVE`. It would also introduce a new state transition (`SCHEDULED → ACTIVE`) that would need to be driven by the alarm receiver, making the receiver responsible for a write that could fail silently. Keeping two statuses and filtering in the query is simpler, testable, and backwards-compatible.

**Alternatives considered:**
- *SCHEDULED status*: Would make the status field a truthful representation of visibility state, but adds migration complexity and a new state machine edge. Rejected for the reasons above.

### 3. AlarmManager API: `setExactAndAllowWhileIdle()` with `USE_EXACT_ALARM` for API 33+

Activation alarms are set using `AlarmManager.setExactAndAllowWhileIdle()`, which fires even during Doze mode. On API 33+ the `USE_EXACT_ALARM` permission is declared in the manifest (auto-granted for apps whose core function is scheduling/reminders). On API 31–32 the app checks `canScheduleExactAlarms()` at alarm-scheduling time and guides the user to grant `SCHEDULE_EXACT_ALARM` in Settings if not granted. On API 24–30 no permission is required.

**Rationale:** This is the strongest reliability guarantee short of `setAlarmClock()`, which is reserved for actual alarm-clock apps and creates a visible clock icon in the status bar. `setExactAndAllowWhileIdle()` fulfils the requirement of firing during the correct day without that side effect. WorkManager alone cannot guarantee exact timing.

**Alternatives considered:**
- *`setAlarmClock()`*: Highest priority, never deferred, but adds a persistent clock icon in the system status bar — inappropriate for a to-do app. Rejected.
- *WorkManager-only (no AlarmManager)*: `PeriodicWorkRequest` minimum interval is 15 minutes; `OneTimeWorkRequest` with a delay is not exact and can be deferred arbitrarily by the OS. Insufficient for the "must be present when the user wakes up" requirement. Retained only as the SelfHealingWorker safety net.
- *`setExact()`*: Can be deferred during Doze mode. Rejected.

### 4. One pending alarm at a time, pointing at the next activation date

`AlarmScheduler` maintains a **single** `PendingIntent` with a fixed `requestCode`. After any task is created, modified, or completed it queries for the earliest future `activeFrom` date and (re)sets the alarm to 5:00 AM on that date. When `TaskActivationReceiver` fires, it activates all tasks for that date and then calls `AlarmScheduler.scheduleNextAlarm()` to set the alarm for the following pending date (if any).

**Rationale:** One alarm in the system is simpler to reason about, cancel, and reschedule than N alarms (one per task). Because the receiver queries the DB for all tasks on the activation date, multiple tasks sharing a date are handled in a single wake. Cancelling a single task only requires re-running `scheduleNextAlarm()` to recalculate the next needed date.

**Alternatives considered:**
- *One alarm per task*: Requires tracking and cancelling individual `PendingIntent`s per task ID. More complex, and Android limits the number of exact alarms an app can have pending simultaneously.

### 5. `AlarmScheduler` as a new helper class in the `notification/` package

`AlarmScheduler` is a standalone class (no interface needed) that wraps `AlarmManager` interactions, analogous to `NotificationHelper` wrapping notification operations. It is called from `TodoViewModel` (after `addTask`), `TaskActivationReceiver` (after activating tasks), and `BootReceiver` (on reboot).

**Rationale:** Keeps Android system calls out of business logic and gives a single, named seam for testing. Robolectric's `ShadowAlarmManager` can verify alarms without needing a real device.

### 6. Calendar UI: custom Compose grid in a `ModalBottomSheet`

`DatePickerSheet` is implemented as a `ModalBottomSheet` containing a custom month-grid calendar, matching the Stitch design exactly: two header cards (APPEAR DATE / DEADLINE), a 7-column `LazyVerticalGrid` calendar, prev/next month navigation, range highlight between the two selected dates, and Clear / Confirm footer buttons.

**Rationale:** Material3's built-in `DateRangePicker` uses a full-screen modal dialog with a fixed visual style that does not match the compact bottom-sheet design. The custom grid is straightforward with `LazyVerticalGrid` and gives full control over the selection highlight and the dashed-border deadline indicator shown in the design.

**Alternatives considered:**
- *Material3 `DateRangePicker`*: Functional but visually incompatible with the Stitch design. Rejected.
- *Third-party calendar library (e.g., kizitonwose/calendar-compose)*: Adds an external dependency for functionality achievable in ~200 lines of Compose. Rejected in line with the project's no-new-libraries preference.

### 7. `today` string computed once at ViewModel init

`TodoViewModel` computes `LocalDate.now().toString()` once during `init` and passes it to the DAO flows. It does not reactively observe date changes.

**Rationale:** For a to-do app, date precision to the day is sufficient. The `onResume` call to `syncNotifications()` and the SelfHealingWorker both re-check conditions when the app is next opened, covering the midnight boundary case. Reactive date tracking would add observable complexity for negligible practical benefit.

## Risks / Trade-offs

**[Risk] API 31–32 exact alarm permission not granted** → The app checks `canScheduleExactAlarms()` before calling `setExactAndAllowWhileIdle()`. If the user has not granted the permission, the alarm is not set and a log warning is emitted. The SelfHealingWorker (~2h cadence) still activates the task eventually. A future improvement could guide the user to the Settings page.

**[Risk] Alarm cancelled by OS aggressive battery optimisation on some OEM skins (Xiaomi, Huawei, etc.)** → The SelfHealingWorker provides the safety net. Combined with the fact that `setExactAndAllowWhileIdle()` is explicitly exempted from Doze, this risk is low on stock Android and acceptable on OEM skins for a 5 AM delivery window.

**[Risk] User creates many tasks on the same future date, then deletes most of them** → `scheduleNextAlarm()` is called after every task creation/completion, so the alarm always reflects the current nearest date. No stale alarms can accumulate.

**[Risk] `LocalDate` API requires core library desugaring on API 24–25** → `java.time` is available natively from API 26. The project's `compileOptions` must enable `isCoreLibraryDesugaringEnabled = true` and add the `com.android.tools.build:desugar_jdk_libs` dependency if not already present.

**[Trade-off] Single alarm means all tasks on a given date activate at the same 5 AM firing** → This is the intended behaviour (all tasks for the day are ready when the user wakes) and simplifies the alarm management considerably.

## Migration Plan

1. Room schema migrates from version 2 to 3: two `ALTER TABLE` statements add `activeFrom TEXT` and `deadline TEXT` as nullable columns with no default. Existing rows receive `NULL` for both, preserving current behaviour (treated as "immediately active, no deadline").
2. The `TodoDatabase` builder adds `MIGRATION_2_3` alongside the existing `MIGRATION_1_2`.
3. No data backfill is required. Existing tasks continue to show and notify exactly as before.
4. Rollback: `fallbackToDestructiveMigration` is **not** configured — the migration is additive-only and safe to run.

## Open Questions

- None — all decisions resolved during the design exploration session.
