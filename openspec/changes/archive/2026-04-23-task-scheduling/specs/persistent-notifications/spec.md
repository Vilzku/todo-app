## MODIFIED Requirements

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
