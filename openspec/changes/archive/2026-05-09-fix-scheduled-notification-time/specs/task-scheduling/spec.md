## MODIFIED Requirements

### Requirement: SelfHealingWorker activates missed scheduled notifications
The system SHALL ensure that `SelfHealingWorker` checks for tasks whose `activeFrom` date has arrived but whose notification has not yet been posted, and posts those notifications as a safety net. For tasks whose `activeFrom` equals today, the worker SHALL only post the notification if the current local time is 05:00 or later, so that it does not race the scheduled AlarmManager alarm.

#### Scenario: Worker activates a task whose alarm was missed
- **WHEN** SelfHealingWorker runs and finds a task with `activeFrom` equal to or before today with no active notification
- **AND** the current local time is at or after 05:00
- **THEN** the notification is posted for that task

#### Scenario: Worker does not post notification for a same-day task before 5 AM
- **WHEN** SelfHealingWorker runs and finds a task with `activeFrom` equal to today with no active notification
- **AND** the current local time is before 05:00
- **THEN** no notification is posted for that task

#### Scenario: Worker activates a task with a past activeFrom date regardless of time
- **WHEN** SelfHealingWorker runs and finds a task with `activeFrom` before today with no active notification
- **THEN** the notification is posted for that task regardless of current time
