## 1. Project Setup & Foundations

- [x] 1.1 Initialize Android project with Kotlin and Jetpack Compose
- [x] 1.2 Configure dependencies (Room, WorkManager, Lifecycle, Robolectric)
- [x] 1.3 Set up Room Database (Entity with single text field, DAO, Database)
- [x] 1.4 Implement `TodoRepository` for data access abstraction

## 2. Core Feature: Persistent Notifications

- [x] 2.1 Implement `NotificationHelper` for creating and managing notifications
- [x] 2.2 Implement `NotificationReceiver` for task completion action
- [x] 2.3 Add `POST_NOTIFICATIONS` permission to `AndroidManifest.xml`
- [x] 2.4 Create a Unit Test for `NotificationHelper` logic (plain JUnit + Mockito; no Android context required)

## 3. Task Lifecycle & Persistence

- [x] 3.1 Implement `BootReceiver` to listen for `BOOT_COMPLETED`
- [x] 3.2 Implement logic to re-emit `ACTIVE` task notifications on boot
- [x] 3.3 Implement UI in `MainActivity` to create and view tasks
- [x] 3.4 Create a Robolectric Test to verify task creation and persistence (DAO)

## 4. Self-Healing Mechanism

- [x] 4.1 Implement `SelfHealingWorker` using `WorkManager`
- [x] 4.2 Configure `WorkManager` to run periodic synchronization task
- [x] 4.3 Implement logic to check for and re-emit missing `ACTIVE` notifications
- [x] 4.4 Create a Robolectric Test for the `SelfHealingWorker` logic
