# Persistent Notifications

## Purpose

Defines requirements for how the app surfaces active tasks to the user via Android notifications, ensuring tasks remain visible until explicitly completed.

## Requirements

### Requirement: User can receive notification-based reminders
The system SHALL display a persistent notification for each active task.

#### Scenario: Successful notification display
- **WHEN** a new task is created in the database
- **THEN** a notification is shown to the user containing the task text

### Requirement: Notifications are non-dismissable
The system SHALL mark notifications as ongoing so they cannot be dismissed by swiping. The only way to remove a notification is to complete the task via the "✓ Complete" action.

#### Scenario: Swipe attempt on a notification
- **WHEN** the user attempts to swipe away a task notification
- **THEN** the notification remains visible in the status bar
- **THEN** the task remains in `ACTIVE` status in the database
