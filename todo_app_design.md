# Design Document: Notification- First Todo App

## Vision
A minimalist Android application where tasks are treated as persistent environmental reminders. Instead of checking an app for tasks, the tasks "check in" with the user via persistent notifications.

## Core Concept: The "Push" Model
The app moves task awareness from a "Pull" model (user seeks information) to a "Push" model (information seeks user).

## Architecture: The Hybrid Approach

### 1. Lifecycle & Persistence
To ensure reliability across system events (like reboots), the app uses a "Hybrid" architecture:
- **Active State**: Tasks are visible in the Android Notification Tray.
- **Persistence**: A local database stores all tasks.
- **Recovery**: A `BroadcastReceiver` listens for `BOOT_COMPLETED` to re-emit all `ACTIVE` tasks as notifications after a device restart.

### 2. Data Model (`TodoItem`)
| Field | Type | Description |
| :--- | :--- | :--- |
  | `id` | `Long` | Unique identifier (Primary Key). |
  | `text` | `String` | The task description. |
  | `status` | `Enum` | `ACTIVE` (shows in notification) or `DONE` (moves to history). |
  | `createdAt`| `Timestamp`| For sorting and history tracking. |

### 3. Component Breakdown
- **Room Database**: The single source of truth.
    - Query `getActiveTasks()` for notifications and main UI.
    - Query `getHistoryTasks()` for the archive view.
- **BroadcastReceiver**: The "Reanimator".
    - Triggered on `android.intent.action.BOOT_COMPLETED`.
    - Iterates through `ACTIVE` tasks and re-posts notifications.
- **Activity (The Management Console)**:
    - **Input**: `EditText` + "Add" Button.
    - **Active View**: List of current pending tasks.
    - **Archive View**: A way to browse completed tasks.
- **Notification Manager**:
    - Displays a notification for each `ACTIVE` task.
    - Provides a single action: `[ ✓ ]` (Mark Complete).

### 4. User Workflow
1. **Creation**: User types a task in the app and hits "Add".
2. **Notification**: A persistent notification appears in the tray.
3. **Completion**: User taps `[ ✓ ]` on the notification.
4. **State Transition**: 
    - Task status changes to `DONE` in the DB.
    - The notification is dismissed.
    - The task moves from the "Active" list to the "History" list in the app.

### 5. Technical Diagrams

#### Task Lifecycle
```text
    [ ACTIVE STATE ]                [ ACTION ]               [ ARCHIVED STATE ]
    (In Notification Tray)       (Tap [ ✓ ] Button)        (In App History Only)
    
    ┌─────────────────┐          ┌────────────────┐        ┌─────────────────┐
    │ Task: "Buy Milk"│ ──────▶  │ Mark as COMPLETED│ ──────▶│ Task: "Buy Milk"│
    └─────────────────┘          └────────────────┘        └─────────────────┘
```

#### Persistence Flow
```text
    [ System Reboot ]
           │
           ▼
    [ BroadcastReceiver ] ──▶ [ Read DB (Active Tasks) ] ──▶ [ Re-post Notifications ]
```
