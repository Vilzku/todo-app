## ADDED Requirements

### Requirement: User can receive notification-based reminders
The system SHALL display a persistent notification for each active task.

#### Scenario: Successful notification display
- **WHEN** a new task is created in the database
- **THEN** a notification is shown to the user containing the task title

### Requirement: User can dismiss notifications
The system SHALL allow users to dismiss notifications via standard Android notification drawer actions.

#### Scenario: Dismissing a notification
- **WHEN** the user swipes away the notification
- **THENS** the notification is no longer visible in the status bar
