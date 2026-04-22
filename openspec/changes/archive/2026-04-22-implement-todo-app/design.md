## Context

We are building a minimalist "Notification-First" Todo app for Android. The core motivation is to move away from a "pull-based" model where users must actively check an app, to a "push-based" model where tasks are presented as persistent environmental reminders via the Android Notification Tray.

## Goals / Non-Goals

**Goals:**
- Provide a lightweight, low-friction way to create tasks.
- Ensure tasks are "unignorable" by utilizing persistent foreground-style notifications.
- Ensure task visibility survives system reboots.
- Maintain a clear separation between "Active" tasks and "Archive/History" tasks.

**Non-Goals:**
- No complex task categorization (tags, folders, etc.) in the MVP.
- No cloud synchronization or multi-device support in the MVP.
- No real-time collaboration.
- No "Reminders" based on specific times/dates (only based on task creation).

## Decisions

### 1. Tech Stack: Kotlin + Jetpack Compose + Room
- **Rationale**: Provides the most modern, performant, and type-safe way to build Android UIs and local persistence. Room is the standard for SQLite on Android.

### 2. Single-Action Completion
- **Decision**: The notification will only feature a single primary action: `[ ✓ ]` (Complete).
- **Rationale**: To maintain the "minimalist" goal. Tapping the notification body will open the app for management, but the notification itself should only facilitate the "resolution" of the task.

### 3. Data State: The `status` Flag
- **Decision**: Use an `Enum` (`ACTIVE`, `DONE`) within the `TodoItem` entity.
- **Rationale**: This allows for a single table architecture while easily enabling the "History" feature. Queries can simply filter by status.

### 4. Persistence Strategy: `BroadcastReceiver` over `Foreground Service`
- **Decision**: Use a `BroadcastReceiver` listening for `BOOT_COMPKS_COMPLETED` to re-trigger notifications, rather than keeping a permanent, high-battery-drain `Foreground Service` running 24/7.
- **Rationale**: A `Foreground Service` is overkill for a simple text-based reminder and is more likely to be killed by the OS during aggressive battery optimization. A `Receiver` is lightweight and executes only when needed.

### 5. Self-Healing Mechanism: `WorkManager` Periodic Sync
- **Decision**: Implement a periodic background task using `WorkManager`, targeting approximately 2-hour intervals.
- **Rationale**: This represents the most frequent interval possible that provides high-reliability "self-healing" (re-presenting swiped tasks) without triggering Android's battery-optimization or background-restriction mechanisms.

### 6. Todo Item Data Model: Single Text Field
- **Decision**: The `TodoItem` entity will have a single text field for the task content — no separate `title` and `description` fields.
- **Rationale**: Minimalism is a core goal. A single prompt ("What needs to be done?") reduces friction at creation time and keeps the notification display simple. There is no use case in the MVP that requires two distinct text fields.

### 7. Testing Strategy: Robolectric only where Android context is required
- **Decision**: Use **Robolectric** only for tests that genuinely require an Android `Context` — specifically Room DAO tests and `WorkManager` Worker tests. Tests whose logic can be isolated (e.g., `NotificationHelper`) use plain **JUnit + Mockito** instead.
- **Rationale**: Robolectric adds compile-time weight and slower test configuration. Plain JUnit is always preferred; Robolectric is pulled in only when the Android framework cannot be avoided or meaningfully mocked.

## Risks / Trade-offs

- **[Risk] Notification Clearing**: The user might accidentally swipe away the notification without marking it "Done."
  - **Mitigation**: The `BootReceiver` will re-emit all `ACTIVE` tasks from the database on every reboot, and the app will re-emit them whenever the app is opened. Additionally, a periodic `WorkManager` task will periodically re-sync the notification tray to ensure no tasks are lost.
- **[Risk] Notification Clutter**: Too many active tasks will clutter the user's notification tray.
  - **Mitigation**: Keep the scope limited to "active" tasks and emphasize that "Completion" is the primary way to clear the tray.
- **[Trade-off] Lack of Input via Notification**: Users cannot add tasks directly from the notification tray in the MVP.
  - **Rationale**: This reduces implementation complexity for the first release. The primary interface remains the main Activity.

