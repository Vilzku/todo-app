---
name: android-developer
description: Deep implementation guidance for this project's Android stack — Room, Compose/ViewModel, WorkManager, notifications, BroadcastReceivers, and Robolectric testing. Use when implementing or debugging any feature in this codebase.
metadata:
  model: inherit
---

## Use this skill when

- Implementing or modifying any feature in the app
- Writing or fixing tests (unit or instrumented)
- Debugging Android-specific behaviour (notifications, boot, WorkManager)
- Making decisions about coroutines, threading, or lifecycle

## Do not use this skill when

- Working on Gradle/build configuration — consult `gradle/libs.versions.toml` directly
- Writing OpenSpec artifacts — use the openspec skills instead

---

## Architecture boundary — the most important rule

Every component belongs to exactly one layer. Never reach across layers:

```
UI         → MainActivity (Compose), TodoViewModel
Domain     → NotificationHelper
Data       → TodoRepository → TodoDao → Room
System     → NotificationPublisher / DefaultNotificationPublisher
           → BootReceiver, NotificationReceiver
           → SelfHealingWorker
```

- `TodoRepository` is the **only** data access point. ViewModel and Receivers call it; nothing else touches the DAO directly.
- `NotificationHelper` is the **only** notification facade. It holds no Android state itself — it delegates everything to `NotificationPublisher`.
- `NotificationPublisher` is the **interface boundary** between business logic and the Android notification API. Never pass `NotificationManager` or `NotificationCompat` into `NotificationHelper` or above.
- `Context` is allowed in `NotificationHelper`'s constructor (to build `DefaultNotificationPublisher`) but must not propagate into its methods or into any class above it.

---

## Room

### Entity and DAO
```kotlin
@Entity(tableName = "todo_items")
data class TodoItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val status: TaskStatus = TaskStatus.ACTIVE
)

@Dao
interface TodoDao {
    @Query("SELECT * FROM todo_items WHERE status = 'ACTIVE'")
    fun getActiveTodos(): Flow<List<TodoItem>>   // Flow for live UI updates

    @Query("SELECT * FROM todo_items WHERE status = 'ACTIVE'")
    suspend fun getActiveTodosOnce(): List<TodoItem>  // suspend for one-shot reads

    @Insert
    suspend fun insert(item: TodoItem): Long

    @Query("UPDATE todo_items SET status = 'DONE' WHERE id = :id")
    suspend fun completeTask(id: Long)
}
```

### Database singleton with test injection
The singleton uses `@Volatile` + `synchronized`. Tests inject an in-memory DB via the companion helpers — no DI framework needed:

```kotlin
// In @Before:
val db = Room.inMemoryDatabaseBuilder(context, TodoDatabase::class.java)
    .allowMainThreadQueries()
    .build()
TodoDatabase.setInstanceForTesting(db)

// In @After:
TodoDatabase.resetForTesting()
```

### TypeConverter for enums
Room cannot store Kotlin enums natively. Use a `@TypeConverter`:
```kotlin
class Converters {
    @TypeConverter fun fromStatus(value: TaskStatus): String = value.name
    @TypeConverter fun toStatus(value: String): TaskStatus = TaskStatus.valueOf(value)
}
```
Register it on the database class: `@TypeConverters(Converters::class)`.

---

## ViewModel + StateFlow

### Standard pattern
```kotlin
class TodoViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TodoRepository
    val activeTodos: StateFlow<List<TodoItem>>

    init {
        val dao = TodoDatabase.getDatabase(application).todoDao()
        repository = TodoRepository(dao)

        activeTodos = repository.activeTodos   // Flow<List<TodoItem>> from DAO
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )
    }

    fun addTask(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val id = repository.addTodo(text.trim())
            notificationHelper.showNotification(TodoItem(id = id, text = text.trim()))
        }
    }
}
```

- `WhileSubscribed(5_000)` stops the upstream Flow 5 seconds after the last subscriber disappears, avoiding leaks across config changes.
- All mutations go through `viewModelScope.launch` — never `GlobalScope`.
- The ViewModel owns both the repository and the `NotificationHelper`. It is the only UI-layer component that should touch either.

### Collecting StateFlow in Compose
```kotlin
val todos by viewModel.activeTodos.collectAsStateWithLifecycle()
```
Prefer `collectAsStateWithLifecycle()` (from `lifecycle-runtime-compose`) over `collectAsState()` — it respects the Android lifecycle and stops collection when the UI is not visible.

---

## Jetpack Compose

### Stateless composables
Keep composables stateless — lift state to the ViewModel:
```kotlin
@Composable
fun TodoScreen(viewModel: TodoViewModel = viewModel()) {
    val todos by viewModel.activeTodos.collectAsStateWithLifecycle()
    TodoContent(
        todos = todos,
        onAdd = viewModel::addTask,
        onComplete = viewModel::completeTask
    )
}

@Composable
fun TodoContent(
    todos: List<TodoItem>,
    onAdd: (String) -> Unit,
    onComplete: (TodoItem) -> Unit
) { /* pure UI, no ViewModel reference */ }
```

### Side effects
- Use `LaunchedEffect` for one-shot coroutine work tied to a composable's lifecycle.
- Use `rememberCoroutineScope()` for coroutines triggered by user interactions.
- Never call `viewModelScope` or `GlobalScope` from inside a composable.

---

## Android Notifications

### Channel registration (API 26+)
Register the channel once on app startup — calling it repeatedly is safe (no-op if already exists):
```kotlin
val channel = NotificationChannel(
    CHANNEL_ID,                          // "todo_channel_silent"
    "Todo Tasks",
    NotificationManager.IMPORTANCE_DEFAULT
).apply {
    setSound(null, null)                 // silence: no alert sound, ever
}
notificationManager.createNotificationChannel(channel)
```

### Building a notification
```kotlin
NotificationCompat.Builder(context, CHANNEL_ID)
    .setSmallIcon(R.drawable.ic_notification)
    .setContentTitle(title)
    .setOngoing(true)                    // non-dismissable by swipe
    .setPriority(NotificationCompat.PRIORITY_DEFAULT)   // pre-Oreo fallback
    .setSound(null)                      // pre-Oreo silence
    .addAction(/* ✓ Complete action */)
    .build()
```

Key invariants:
- `ongoing = true` — tasks must never be swipe-dismissable
- Sound is `null` at **both** the channel level (API 26+) and the builder level (pre-API 26)
- `IMPORTANCE_DEFAULT` keeps the status bar icon; `IMPORTANCE_LOW` would hide it
- Notification ID = `todoItem.id.toInt()`
- Channel ID constant: `"todo_channel_silent"`

### NotificationPublisher interface
The interface is the seam that keeps `NotificationHelper` testable:
```kotlin
interface NotificationPublisher {
    fun showNotification(id: Int, title: String, text: String)
    fun cancelNotification(id: Int)
    fun getActiveNotificationIds(): Set<Int>
}
```
In tests, inject a Mockito mock. In production, `DefaultNotificationPublisher` is the implementation.

---

## BroadcastReceivers with coroutines

### The goAsync() + extracted suspend function pattern
`onReceive` is synchronous and short-lived. For coroutine work, call `goAsync()` and extract the real logic into an `internal suspend fun` so tests can call it directly:

```kotlin
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                reEmitActiveNotifications(context)   // testable entry point
            } finally {
                pendingResult.finish()               // always release
            }
        }
    }

    internal suspend fun reEmitActiveNotifications(context: Context) {
        val repository = TodoRepository(TodoDatabase.getDatabase(context).todoDao())
        val helper = NotificationHelper(context)
        repository.getActiveTodos().forEach { helper.showNotification(it) }
    }
}
```

Always call `pendingResult.finish()` in a `finally` block — failure to do so leaks the BroadcastReceiver.

---

## WorkManager

### CoroutineWorker pattern
```kotlin
class SelfHealingWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            // ... do work ...
            Result.success()
        } catch (e: Exception) {
            Result.retry()        // WorkManager will retry with backoff
        }
    }

    companion object {
        const val WORK_NAME = "SelfHealingWorker"
    }
}
```

### Scheduling a periodic worker
```kotlin
val request = PeriodicWorkRequestBuilder<SelfHealingWorker>(2, TimeUnit.HOURS)
    .build()
WorkManager.getInstance(context).enqueueUniquePeriodicWork(
    SelfHealingWorker.WORK_NAME,
    ExistingPeriodicWorkPolicy.KEEP,   // don't reset the timer if already scheduled
    request
)
```

- Use `KEEP` unless you explicitly need to reschedule.
- 2 hours is the minimum reliable interval under Android battery optimisation policies — do not go lower.

---

## Testing

### Robolectric unit test setup
Every test class must have:
```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])                     // use sdk = [33] for notification-specific tests
class MyTest {
    ...
}
```

### Testing Room with in-memory DB
```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TodoDaoTest {
    private lateinit var db: TodoDatabase
    private lateinit var dao: TodoDao

    @Before fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, TodoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        TodoDatabase.setInstanceForTesting(db)
        dao = db.todoDao()
    }

    @After fun teardown() {
        TodoDatabase.resetForTesting()
        db.close()
    }
}
```

### Testing notifications with a mock publisher
```kotlin
val mockPublisher = mock<NotificationPublisher>()
val helper = NotificationHelper(context, publisher = mockPublisher)

helper.showNotification(TodoItem(id = 1L, text = "Buy milk"))

verify(mockPublisher).showNotification(id = 1, title = "Buy milk", text = "")
```

### Testing notifications with Robolectric shadow
For `DefaultNotificationPublisher` tests, use the shadow to inspect posted notifications:
```kotlin
val notificationManager = ApplicationProvider.getApplicationContext<Context>()
    .getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
val shadow = shadowOf(notificationManager)

// after posting:
assertThat(shadow.allNotifications).hasSize(1)
assertThat(shadow.getNotification(null, 1)).isNotNull()
```

### Testing BroadcastReceivers
Call the extracted `internal suspend fun` directly — no `sendBroadcast`, no `Thread.sleep`:
```kotlin
@Test
fun `active tasks get notifications on boot`() = runTest {
    // seed DB, then:
    val receiver = BootReceiver()
    receiver.reEmitActiveNotifications(context)
    // assert via shadow or mock publisher
}
```

### Testing WorkManager
```kotlin
val context = ApplicationProvider.getApplicationContext<Context>()
val config = Configuration.Builder()
    .setWorkerFactory(WorkerFactory())
    .build()
WorkManagerTestInitHelper.initializeTestWorkManager(context, config)

val request = PeriodicWorkRequestBuilder<SelfHealingWorker>(2, TimeUnit.HOURS).build()
val wm = WorkManager.getInstance(context)
wm.enqueue(request).result.get()

val testDriver = WorkManagerTestInitHelper.getTestDriver(context)!!
testDriver.setPeriodDelayMet(request.id)
testDriver.setAllConstraintsMet(request.id)

val workInfo = wm.getWorkInfoById(request.id).get()
assertThat(workInfo.state).isEqualTo(WorkInfo.State.ENQUEUED)
```

### Test naming convention
Use backtick strings — they read as plain English:
```kotlin
@Test
fun `completing a task removes its notification`() { ... }

@Test
fun `adding a task with blank text is ignored`() { ... }
```

---

## Running tests safely (PowerShell / Windows)

**Never pipe `./gradlew` directly into a filter in one expression.** Doing so can
swallow errors and leave the shell appearing stuck when the build fails. Instead,
**capture output into a variable first**, then filter the variable — no files created.

### Correct pattern — capture into a variable, then read
```powershell
# 1. Run tests — capture stdout + stderr into a variable
$output = ./gradlew test 2>&1
Write-Host "Exit: $LASTEXITCODE"

# 2. Read the tail to see pass/fail summary
$output | Select-Object -Last 60

# 3. On failure: read the XML reports for per-test detail
$xml = [xml](Get-Content "app/build/test-results/testDebugUnitTest/TEST-com.vilzku.todoapp.MyTest.xml")
$xml.testsuite | Select-Object name, tests, failures, errors
$xml.testsuite.testcase | Where-Object { $_.failure } | ForEach-Object {
    Write-Host "FAILED: $($_.name)"
    Write-Host $_.failure.'#text'
}
```

### Single class
```powershell
$output = ./gradlew testDebugUnitTest --tests "com.vilzku.todoapp.MyTest" 2>&1
Write-Host "Exit: $LASTEXITCODE"
$output | Select-Object -Last 40
```

### Compile-only check (fast feedback before running tests)
```powershell
# Check main sources
$output = ./gradlew compileDebugKotlin 2>&1
Write-Host "Exit: $LASTEXITCODE"
$output | Select-Object -Last 30

# Check test sources
$output = ./gradlew compileDebugUnitTestKotlin 2>&1
Write-Host "Exit: $LASTEXITCODE"
$output | Select-Object -Last 30
```

### Rules
- **Never** pipe `./gradlew` directly into a filter — always assign to `$output` first.
- Always check `$LASTEXITCODE` after the Gradle call to know if it succeeded.
- Prefer `compileDebugUnitTestKotlin` before `test` to surface compile errors faster.
