## 1. Data Model & Migration

- [x] 1.1 Verify core library desugaring is enabled in `app/build.gradle.kts` (`isCoreLibraryDesugaringEnabled = true` and `coreLibraryDesugaring` dependency) for `java.time` support on API 24–25
- [x] 1.2 Add `activeFrom: LocalDate?` and `deadline: LocalDate?` nullable fields to `TodoItem` data class
- [x] 1.3 Add `LocalDate ↔ String?` TypeConverter to `Converters.kt` using `LocalDate.parse()` / `LocalDate.toString()`
- [x] 1.4 Write `MIGRATION_2_3` in `TodoDatabase` (two `ALTER TABLE todo_items ADD COLUMN` statements) and bump `@Database` version to 3

## 2. DAO & Repository

- [x] 2.1 Add `getVisibleActiveTodosFlow(today: String): Flow<List<TodoItem>>` to `TodoDao`
- [x] 2.2 Add `getScheduledTodosFlow(today: String): Flow<List<TodoItem>>` to `TodoDao`
- [x] 2.3 Add `getTasksForActivationOnDate(date: String): List<TodoItem>` suspend query to `TodoDao`
- [x] 2.4 Add `getNextActivationDate(today: String): String?` scalar query to `TodoDao`
- [x] 2.5 Update `TodoRepository.addTodo()` to accept `activeFrom: LocalDate? = null` and `deadline: LocalDate? = null`
- [x] 2.6 Add `TodoRepository.getNextActivationDate(): String?` and expose `visibleActiveTodos` and `scheduledTodos` flows

## 3. Alarm Scheduling

- [x] 3.1 Add `USE_EXACT_ALARM` permission (API 33+) and `SCHEDULE_EXACT_ALARM` permission to `AndroidManifest.xml`
- [x] 3.2 Create `AlarmScheduler` in `notification/` package
- [x] 3.3 Create `TaskActivationReceiver` in `receiver/` package
- [x] 3.4 Register `TaskActivationReceiver` in `AndroidManifest.xml`

## 4. Boot & Self-Healing Extensions

- [x] 4.1 Update `BootReceiver.reEmitActiveNotifications()` to use `getVisibleActiveTodosFlow` and call `AlarmScheduler.scheduleNextAlarm()` at the end
- [x] 4.2 Update `SelfHealingWorker.doWork()` to use `getVisibleActiveTodosFlow` so future scheduled tasks are not posted early

## 5. ViewModel

- [x] 5.1 Add `scheduledTodos: StateFlow<List<TodoItem>>` to `TodoViewModel`
- [x] 5.2 Update `TodoViewModel.activeTodos` to be backed by `repository.visibleActiveTodos`
- [x] 5.3 Update `TodoViewModel.syncNotifications()` to use date-filtered query
- [x] 5.4 Update `TodoViewModel.addTask()` to accept dates and skip notification for future dates
- [x] 5.5 Update `TodoViewModel.completeTask()` to call `AlarmScheduler.scheduleNextAlarm()`

## 6. UI — Task Card & Input Bar

- [x] 6.1 Update `TodoItemCard` to render a date metadata line
- [x] 6.2 Update the task input area to hold pending date state and show calendar icon/chip
- [x] 6.3 Wire the calendar icon to open `DatePickerSheet`
- [x] 7.1 Create `DatePickerSheet` as a `ModalBottomSheet` with two tappable header cards
- [x] 7.2 Implement the month calendar grid inside `DatePickerSheet`
- [x] 7.3 Implement selection logic for appear date and deadline
- [x] 7.4 Implement the Clear Dates and Confirm Schedule footer buttons
- [x] 8.1 Update `TodoAppContent` to accept both `activeTodos` and `scheduledTodos` and render two sections
- [x] 8.2 Wire `viewModel.scheduledTodos` into `TodoApp` composable

## 9. Tests

- [x] 9.1 Write `MigrationTest` for `MIGRATION_2_3`
- [x] 9.2 Write `TodoDaoTest` cases for `getVisibleActiveTodosFlow` and `getScheduledTodosFlow`
- [x] 9.3 Write `TodoDaoTest` cases for `getTasksForActivationOnDate` and `getNextActivationDate`
- [x] 9.4 Create `TaskActivationReceiverTest`
- [x] 9.5 Update `BootReceiverTest`
- [x] 9.6 Update `SelfHealingWorkerTest`
