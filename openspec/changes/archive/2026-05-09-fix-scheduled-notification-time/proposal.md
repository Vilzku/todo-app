## Why

Scheduled task notifications fire as soon as midnight arrives on the `activeFrom` date, instead of waiting until 5:00 AM. The `SelfHealingWorker` runs periodically and treats any task whose `activeFrom <= today` as "missed", posting its notification immediately — even when the AlarmManager alarm for that task has not fired yet.

## What Changes

- `SelfHealingWorker` must skip tasks whose `activeFrom` equals today and whose scheduled activation time (5:00 AM) has not yet passed, so it does not race the alarm.

## Capabilities

### New Capabilities

_(none)_

### Modified Capabilities

- `task-scheduling`: The requirement that notifications fire at 5:00 AM is unchanged, but the self-healing sync behaviour needs a constraint: it must not post notifications for same-day scheduled tasks before 5:00 AM.

## Impact

- **`SelfHealingWorker.kt`**: Add a time-of-day guard — skip tasks with `activeFrom == today` if current local time is before 05:00.
- **`SelfHealingWorkerTest.kt`**: Add test cases that verify the worker does not post early for a same-day task when the clock is before 5 AM, and does post when the clock is at or after 5 AM.
