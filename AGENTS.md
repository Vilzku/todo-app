# TODO App — Agent Context

## Project Overview

A notification-first Android to-do app where active tasks surface as persistent, silent, non-dismissable notifications. Users manage tasks from either the app UI or directly from the notification shade.

Living specifications: `openspec/specs/`

## Tech Stack

- **Language**: Kotlin 2.2.10
- **UI**: Jetpack Compose (BOM 2026.02.01) + Material3
- **Architecture**: MVVM — `AndroidViewModel` + `StateFlow`
- **Database**: Room 2.7.1 (KSP for code gen)
- **Background work**: WorkManager 2.10.1
- **Min SDK**: 24 (Android 7.0) / Compile SDK: 36-r1
- **JVM toolchain**: JDK 21 / bytecode target: Java 11
- **Build**: Gradle 9.1.1 with Kotlin DSL + version catalog (`gradle/libs.versions.toml`)

## Module Structure

Single-module project (`:app`). All source lives under `app/src/main/java/com/vilzku/todoapp/`.

```
data/           Room entity, DAO, database singleton, repository, converters
notification/   NotificationPublisher (interface), DefaultNotificationPublisher, NotificationHelper
receiver/       BootReceiver (re-post on boot), NotificationReceiver (complete action)
ui/             TodoViewModel, Material3 theme
worker/         SelfHealingWorker (periodic WorkManager sync)
MainActivity.kt Compose entry point
```

## Common Commands

```bash
# Unit tests (no device required — Robolectric)
./gradlew test

# Single test class
./gradlew test --tests "com.vilzku.todoapp.TodoDaoTest"

# Debug APK
./gradlew assembleDebug

# Install on connected device/emulator
./gradlew installDebug

# Instrumented tests (requires device/emulator)
./gradlew connectedAndroidTest

# Lint
./gradlew lint

# Clean build
./gradlew clean assembleDebug
```

## Architecture Patterns

### Layered architecture
```
UI Layer     → MainActivity (Compose), TodoViewModel
Domain       → NotificationHelper (business-logic facade)
Data         → TodoRepository → TodoDao → Room Database
System       → NotificationPublisher interface / DefaultNotificationPublisher
             → BroadcastReceivers (BootReceiver, NotificationReceiver)
             → WorkManager (SelfHealingWorker)
```

### Key patterns
- **Repository pattern**: `TodoRepository` is the sole data access point for the ViewModel and receivers.
- **Interface seam for testability**: `NotificationPublisher` is an interface; `DefaultNotificationPublisher` is the Android impl. `NotificationHelper` accepts `NotificationPublisher` as a constructor parameter so tests inject a Mockito mock without Robolectric.
- **Test DB injection**: `TodoDatabase` exposes `setInstanceForTesting(db)` and `resetForTesting()` companion methods. Use them in `@Before`/`@After` to inject an in-memory Room DB — no DI framework required.
- **Extracted suspend functions in receivers**: Both `BootReceiver` and `NotificationReceiver` extract their core logic into `internal suspend fun` (`reEmitActiveNotifications`, `completeTask`) so tests call them directly via `runTest` instead of relying on `goAsync()`.
- **StateFlow**: `TodoViewModel` uses `stateIn(WhileSubscribed(5_000))` to convert Room `Flow` to a lifecycle-aware `StateFlow`.
- **Self-healing sync**: `SelfHealingWorker` runs every ~2 hours to re-post any notifications that went missing. The same sync runs in `onResume`.

## Notification Conventions

- Channel ID: `todo_channel_silent`
- Importance: `IMPORTANCE_DEFAULT` (status bar icon, no sound)
- Sound explicitly `null` on both channel and notification builder
- `ongoing = true` — non-dismissable by swipe
- Notification ID = `todoItem.id.toInt()`

## Testing Conventions

- All unit tests: `@RunWith(RobolectricTestRunner::class)` + `@Config(sdk = [35])` (notification tests use `sdk = [33]`)
- Test method names use backtick strings: `` `completing a task removes it from ACTIVE list` ``
- Robolectric `shadowOf(notificationManager)` for notification assertions
- **Every new feature must include a unit or instrumented test** (enforced by `openspec/config.yaml`)

## Kotlin Style

- `kotlin.code.style=official` in `gradle.properties` and `.idea/codeStyles/Project.xml`
- All async work uses Kotlin Coroutines (`Dispatchers.IO` in receivers, `viewModelScope` in ViewModel)

## Rules

- Do not add `Context` dependencies inside business logic. Keep `NotificationHelper` as the facade and `NotificationPublisher` as the interface boundary.
- All dependency versions are managed in `gradle/libs.versions.toml` — never hardcode versions in `build.gradle.kts`.
- There is no README; specs are the source of truth and live under `openspec/specs/`.
