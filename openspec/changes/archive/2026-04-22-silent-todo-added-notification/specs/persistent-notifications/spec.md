## MODIFIED Requirements

### Requirement: User can receive notification-based reminders
The system SHALL display a persistent notification for each active task. The notification SHALL show only the task text as its primary content, with no subtitle or secondary body text.

#### Scenario: Successful notification display
- **WHEN** a new task is created in the database
- **THEN** a notification is shown to the user containing only the task text
- **THEN** no subtitle or secondary body text is displayed in the notification

#### Scenario: Notification is silent on delivery
- **WHEN** a notification is posted for a new task
- **THEN** no alert sound is played
- **THEN** no heads-up (peek) banner appears

## ADDED Requirements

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
