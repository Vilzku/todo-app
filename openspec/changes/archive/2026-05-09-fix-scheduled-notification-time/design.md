## Context

`SelfHealingWorker` is a periodic WorkManager task (~2h interval) that scans the database for tasks that are "currently visible" (`activeFrom IS NULL OR activeFrom <= today`) and re-posts their notification if it is missing from the notification shade. This is the safety net for notifications dismissed by the system.

The bug: when midnight arrives and a task's `activeFrom` date becomes today, it crosses into "currently visible". If `SelfHealingWorker` runs in the window between midnight and 5:00 AM, it sees no notification for that task and posts one immediately — racing ahead of the `AlarmManager` alarm that is set for 5:00 AM.

## Goals / Non-Goals

**Goals:**
- `SelfHealingWorker` must not post notifications for tasks whose `activeFrom` equals today before 05:00 local time.
- Existing self-healing behaviour for tasks with no `activeFrom` (always visible) is unchanged.
- Existing self-healing for tasks whose `activeFrom` is in the past (already missed days) is unchanged.

**Non-Goals:**
- Changing how the `AlarmManager` alarm is scheduled or fires.
- Changing the DAO query for "visible" tasks — it is correct by design.
- Fixing timezone issues in alarm scheduling (the alarm time calculation is correct).

## Decisions

### Decision: Guard in `SelfHealingWorker`, not in the DAO query

**Chosen**: Add a `LocalTime.now() < LocalTime.of(5, 0)` check inside `SelfHealingWorker.doWork()` when a task's `activeFrom == LocalDate.now()`.

**Alternative considered**: Change the DAO `getVisibleActiveTodosFlow` query to exclude `activeFrom == today` before 5 AM. Rejected because: the DAO query is used by multiple consumers (ViewModel, BootReceiver) and those callers legitimately need today's tasks regardless of time. The guard belongs at the worker level.

**Alternative considered**: Store a flag on `TodoItem` indicating the notification was alarm-triggered. Rejected because: it adds data model complexity for a simple time check.

### Decision: Use `LocalTime.now()` for the guard

`LocalTime.now()` uses the JVM default timezone, which on Android is always the device's configured timezone — the same one used to display the clock. This is reliable and requires no additional context.

## Risks / Trade-offs

- [Risk] If `SelfHealingWorker` runs at exactly 05:00:00 local time, there is a tiny window where both the worker and the alarm post the notification simultaneously ? Mitigation: `NotificationHelper.showNotification` calls `notify()` with the same notification ID, so double-posting is idempotent — the second call simply replaces the first.
- [Risk] Device in Doze mode at 5 AM — alarm fires but worker may be deferred ? The alarm uses `setExactAndAllowWhileIdle` which breaks Doze, so the alarm is reliable. The worker runs within normal WorkManager constraints and may be deferred slightly, which is acceptable for the self-healing path.
