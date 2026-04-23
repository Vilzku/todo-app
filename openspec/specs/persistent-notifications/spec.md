# Persistent Notifications

## Purpose

Defines requirements for how the app surfaces active tasks to the user via Android notifications, ensuring tasks remain visible until explicitly completed.

## Requirements

### Requirement: User can receive notification-based reminders
The system SHALL display a persistent notification for each task when it becomes active. A task becomes active immediately on creation when no `activeFrom` date is set, or at 5:00 AM on its `activeFrom` date when one is set. The notification SHALL show only the task text as its primary content, with no subtitle or secondary body text.

#### Scenario: Successful notification display for task without appear date
- **WHEN** a new task is created in the database with no `activeFrom` date
- **THEN** a notification is shown to the user containing only the task text
- **THEN** no subtitle or secondary body text is displayed in the notification

#### Scenario: No notification shown at creation for task with future appear date
- **WHEN** a new task is created in the database with an `activeFrom` date in the future
- **THEN** no notification is posted at creation time

#### Scenario: Notification displayed when appear date arrives
- **WHEN** the system activates a task at 5:00 AM on its `activeFrom` date
- **THEN** a notification is shown containing only the task text
- **THEN** no subtitle or secondary body text is displayed in the notification

#### Scenario: Notification is silent on delivery
- **WHEN** a notification is posted for a task
- **THEN** no alert sound is played
- **THEN** no heads-up (peek) banner appears

### Requirement: Notifications are non-dismissable
The system SHALL mark notifications as ongoing so they cannot be dismissed by swiping. The only way to remove a notification is to complete the task via the "✓ Complete" action.

#### Scenario: Swipe attempt on a notification
- **WHEN** the user attempts to swipe away a task notification
- **THEN** the notification remains visible in the status bar
- **THEN** the task remains in `ACTIVE` status in the database

### Requirement: Notification channel is silent with visible icon
The system SHALL register the notification channel with `IMPORTANCE_DEFAULT` and `setSound(null, null)` (API 26+), and use `PRIORITY_DEFAULT` with `.setSound(null)` on the builder (pre-API 26), so that posting a notification never triggers an audible alert while the status bar icon and notification shade entry remain visible at all times.

#### Scenario: Channel is registered silently
- **WHEN** the app initialises the notification channel on a device running Android 8.0 or later
- **THEN** the channel is created with `IMPORTANCE_DEFAULT`
- **THEN** the channel sound is set to `null` so no alert sound plays on delivery

#### Scenario: Silent delivery on pre-Oreo devices
- **WHEN** a notification is built on a device running Android 7.1 or earlier
- **THEN** the notification priority is set to `PRIORITY_DEFAULT`
- **THEN** the notification sound is set to `null`
- **THEN** no alert sound is played on delivery
