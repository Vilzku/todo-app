## 1. Fix SelfHealingWorker

- [x] 1.1 In `SelfHealingWorker.doWork()`, add a time-of-day guard: skip tasks whose `activeFrom == LocalDate.now()` when `LocalTime.now() < LocalTime.of(5, 0)`

## 2. Tests

- [x] 2.1 In `SelfHealingWorkerTest`, add a test verifying that a task with `activeFrom == today` does NOT get a notification posted when the system clock is before 05:00
- [x] 2.2 In `SelfHealingWorkerTest`, add a test verifying that a task with `activeFrom == today` DOES get a notification posted when the system clock is at or after 05:00
- [x] 2.3 In `SelfHealingWorkerTest`, add a test verifying that a task with `activeFrom` in the past DOES get a notification posted regardless of current time
