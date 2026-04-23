## MODIFIED Requirements

### Requirement: User can receive notification-based reminders
The system SHALL display a persistent notification for each task when it becomes active. A task becomes active immediately on creation when no `activeFrom` date is set, or at 5:00 AM on its `activeFrom` date when one is set. When a task has a `deadline` date, the notification body text SHALL display `"Due: <MMM d>"` (e.g. `"Due: Dec 31"`). When no `deadline` is set the notification body SHALL be empty.

#### Scenario: Notification shows deadline when deadline is set
- **WHEN** a notification is posted for a task that has a `deadline` date set
- **THEN** the notification body text displays `"Due: <MMM d>"` formatted from the deadline

#### Scenario: Notification body is empty when no deadline is set
- **WHEN** a notification is posted for a task with no `deadline` date
- **THEN** the notification body text is an empty string

#### Scenario: No notification shown at creation for task with future appear date
- **WHEN** a new task is created in the database with an `activeFrom` date in the future
- **THEN** no notification is posted at creation time

#### Scenario: Notification displayed when appear date arrives
- **WHEN** the system activates a task at 5:00 AM on its `activeFrom` date
- **THEN** a notification is shown containing the task text as the title
- **THEN** if a deadline is set the body text shows `"Due: <MMM d>"`

#### Scenario: Notification is silent on delivery
- **WHEN** a notification is posted for a task
- **THEN** no alert sound is played
- **THEN** no heads-up (peek) banner appears
