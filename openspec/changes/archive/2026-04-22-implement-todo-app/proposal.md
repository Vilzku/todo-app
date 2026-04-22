## Why

To create a minimalist, "notification-first" Android application that acts as a persistent environmental reminder, reducing the need for active task checking.

## What Changes

- **New Android Application**: A lightweight app built with Kotlin and Jetpack Compose.
- **Notification-Driven UX**: Implementation of a system where tasks are pushed to the user via persistent notifications.
- **Task Lifecycle Management**: Capabilities to create, mark as done (to archive), and persist tasks across reboots.
- **Data Persistence**: Implementation of a local Room database to store active and archived tasks.
- **Self-Healing Mechanism**: Implementation of a background worker to ensure notifications are re-emitted if swiped away.

## Capabilities

### New Capabilities
- `persistent-notifications`: Managing the creation, 
  display, and dismissal of notification-based task reminders.
- `task-lifecycle`: Handling the transition of tasks from `ACTIVE` to `DONE` status and ensuring persistence.
- `task-persistence`: Implementing the local database and the `BootReceiver` to restore notifications after a device restart.
- `self-healing-sync`: Using `WorkManager` to periodically scan the database and re-emit any `ACTIVE` notifications that were accidentally dismissed by the user.

### Modified Capabilities
(None)

## Impact

- **New Android Project**: Requires `Room` dependencies, `WorkManager` dependencies, and `BroadcastReceiver` registration in `AndroidManifest.xml`.
- **Local Storage**: Direct use of SQLite via Room.
- **Android System Interaction**: Requires `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED` permissions.
