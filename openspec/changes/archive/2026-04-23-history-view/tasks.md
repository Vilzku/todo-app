## 1. Data Model — Add Timestamps to TodoItem

- [x] 1.1 Add `createdAt: Long` (default `System.currentTimeMillis()`) and `completedAt: Long?` (default `null`) fields to `TodoItem`
- [x] 1.2 Write a Room `Migration(1, 2)` that adds `createdAt INTEGER NOT NULL DEFAULT 0` and `completedAt INTEGER` columns to the `todo_items` table
- [x] 1.3 Bump `@Database(version = 2)` in `TodoDatabase` and register the migration in `databaseBuilder`
- [x] 1.4 Set `createdAt = System.currentTimeMillis()` in `TodoRepository.insertTodo()` (or wherever tasks are inserted) so new tasks record their creation time
- [x] 1.5 Set `completedAt = System.currentTimeMillis()` in `TodoRepository` / `TodoDao` when updating a task's status to `DONE`

## 2. Data Layer — History Query

- [x] 2.1 Add `getDoneTasksFlow(): Flow<List<TodoItem>>` query to `TodoDao` returning rows where `status = 'DONE'` ordered by `completedAt DESC`
- [x] 2.2 Expose `getDoneTasksFlow()` in `TodoRepository` as a passthrough

## 3. ViewModel — History State

- [x] 3.1 Add `doneTasksFlow: StateFlow<List<TodoItem>>` to `TodoViewModel`, converting the repository flow via `stateIn(WhileSubscribed(5_000))`

## 4. UI — History Screen

- [x] 4.1 Create `ui/HistoryScreen.kt` with a Scaffold containing a `TopAppBar` titled "History" and a leading back-arrow icon button
- [x] 4.2 Implement `BackHandler` inside `HistoryScreen` to intercept the system back press and invoke the `onBack` callback
- [x] 4.3 Render the history list as a `LazyColumn` of completed task cards; each card shows the task title, a "Created …" label (formatted `createdAt`), and a "Completed …" label (formatted `completedAt`)
- [x] 4.4 Implement timestamp formatting helper: format epoch-millis as `"MMM d, hh:mm a"` using `SimpleDateFormat`; return `null` for `createdAt == 0L` or `completedAt == null` so the UI omits those labels

## 5. UI — Task Board App Bar

- [x] 5.1 Add a `history` icon button to the `actions` slot of the task board `TopAppBar` (use `Icons.Default.History` or `Icons.Default.AccessTime`)
- [x] 5.2 Wire the icon button to set `showHistory = true` in `MainActivity`

## 6. Navigation

- [x] 6.1 Add a `var showHistory by remember { mutableStateOf(false) }` state variable in `MainActivity`'s `setContent` block
- [x] 6.2 Conditionally render `HistoryScreen` when `showHistory == true`, passing `onBack = { showHistory = false }`; otherwise render the task board

## 7. Tests

- [x] 7.1 Write a `MigrationTest` using `RoomMigrationTestHelper` (or `MigrationTestHelper`) to verify Migration 1→2 succeeds without data loss
- [x] 7.2 Write a Robolectric DAO test (`@RunWith(RobolectricTestRunner::class)`) verifying that `getDoneTasksFlow()` returns only `DONE` tasks ordered by `completedAt DESC`
- [x] 7.3 Write a Robolectric test verifying that inserting a task sets a non-zero `createdAt`
- [x] 7.4 Write a Robolectric test verifying that marking a task `DONE` sets a non-null `completedAt`
