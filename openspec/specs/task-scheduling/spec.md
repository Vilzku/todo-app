# Task Scheduling

## Purpose

Defines requirements for assigning appear and deadline dates to tasks, and for delivering scheduled notifications reliably at 5:00 AM on the appear date.

## Requirements

### Requirement: Task can be assigned an appear date
The system SHALL allow a task to be created with an optional `activeFrom` date. When `activeFrom` is set to a future date, the task is stored immediately in the database but its notification SHALL NOT be posted at creation time. When no `activeFrom` is set, the task SHALL behave as today and post its notification immediately on creation. In the date-picker UI, only dates that are today or in the future SHALL be selectable; past dates SHALL be rendered dimmed and non-interactive. After the user selects an appear date, the date-picker SHALL automatically advance focus to the deadline selection card.

#### Scenario: Task created with a future appear date is stored without a notification
- **WHEN** a task is created with an `activeFrom` date that is after today
- **THEN** the task is saved to the database with `status = ACTIVE`
- **THEN** no notification is posted for the task

#### Scenario: Task created with no appear date posts notification immediately
- **WHEN** a task is created with no `activeFrom` date
- **THEN** the task is saved to the database with `status = ACTIVE`
- **THEN** a persistent notification is posted immediately

#### Scenario: Task created with today as appear date posts notification immediately
- **WHEN** a task is created with `activeFrom` equal to today's date
- **THEN** a persistent notification is posted immediately

#### Scenario: Past dates are not selectable in the date picker
- **WHEN** the user opens the date picker and the calendar displays the current month
- **THEN** days before today are shown dimmed
- **THEN** tapping a past day has no effect

#### Scenario: Selecting an appear date auto-advances to deadline mode
- **WHEN** the user taps a valid (non-past) date while the appear-date card is active
- **AND** no deadline date is currently selected
- **THEN** that date is set as the appear date
- **THEN** the date picker immediately switches focus to the deadline card

#### Scenario: Changing an appear date does not auto-advance when deadline already exists
- **WHEN** the user taps a valid (non-past) date while the appear-date card is active
- **AND** a deadline date is already selected
- **THEN** that date is set as the appear date
- **THEN** the date picker remains focused on the appear-date card

### Requirement: Task can be assigned a deadline date
The system SHALL allow a task to be created with an optional `deadline` date, independently of whether an `activeFrom` date is set. The `deadline` date is informational and does not affect notification delivery or task visibility timing.

#### Scenario: Task with only a deadline date is created
- **WHEN** a task is created with a `deadline` date and no `activeFrom` date
- **THEN** the task is saved to the database
- **THEN** a persistent notification is posted immediately (no `activeFrom` means active now)

#### Scenario: Task with both dates is created
- **WHEN** a task is created with both an `activeFrom` date in the future and a `deadline` date
- **THEN** the task is saved to the database
- **THEN** no notification is posted at creation time

### Requirement: Deadline date must be on or after the active-from date
When both `activeFrom` and `deadline` are provided, the system SHALL ensure that `deadline` is on or after `activeFrom`. The date picker SHALL prevent the user from selecting either date in a way that violates this constraint.

#### Scenario: Valid combination — deadline on the same day as active-from
- **WHEN** the user selects a deadline date equal to the active-from date
- **THEN** the deadline is accepted

#### Scenario: Valid combination — deadline after active-from
- **WHEN** the user selects a deadline date that is after the active-from date
- **THEN** the deadline is accepted

#### Scenario: Invalid combination — deadline before active-from is rejected
- **WHEN** the user attempts to select a deadline date that is before the active-from date in the date picker
- **THEN** the deadline selection is not applied
- **THEN** the previously selected (or absent) deadline value is unchanged

#### Scenario: Invalid combination — active-from after deadline is rejected
- **WHEN** the user attempts to select an active-from date that is after the deadline date in the date picker
- **THEN** the active-from selection is not applied
- **THEN** the previously selected (or absent) active-from value is unchanged

#### Scenario: Valid combination — active-from on the same day as deadline
- **WHEN** the user selects an active-from date equal to the deadline date
- **THEN** the active-from date is accepted

#### Scenario: Valid combination — active-from before deadline
- **WHEN** the user selects an active-from date that is before the deadline date
- **THEN** the active-from date is accepted

### Requirement: Scheduled notification is delivered at 5:00 AM on the appear date
The system SHALL post the task's persistent notification at 5:00 AM on the `activeFrom` date. The alarm SHALL use `AlarmManager.setExactAndAllowWhileIdle()` so that delivery is not deferred by Android Doze mode. On API 33 and above the `USE_EXACT_ALARM` permission is used. On API 31–32 the system SHALL check `canScheduleExactAlarms()` before scheduling.

#### Scenario: Notification fires at 5 AM on the appear date
- **WHEN** the device clock reaches 5:00 AM on a task's `activeFrom` date
- **THEN** a persistent notification is posted for that task
- **THEN** the task moves from the Upcoming section to the Active section on the board

#### Scenario: Notification fires during Doze mode
- **WHEN** the device is in Doze mode at 5:00 AM on a task's `activeFrom` date
- **THEN** the alarm still fires and the notification is posted

#### Scenario: Multiple tasks share the same appear date
- **WHEN** the device clock reaches 5:00 AM on a date that has multiple scheduled tasks
- **THEN** a notification is posted for each of those tasks

### Requirement: Scheduled alarm is rescheduled after device reboot
The system SHALL reschedule the next pending activation alarm as part of the `BOOT_COMPLETED` handling, so that scheduled tasks are not silently lost when the device restarts.

#### Scenario: Pending alarm is restored after reboot
- **WHEN** the device restarts and there are tasks with a future `activeFrom` date
- **THEN** an alarm is scheduled for 5:00 AM on the next pending `activeFrom` date

#### Scenario: No alarm scheduled when no future tasks exist after reboot
- **WHEN** the device restarts and there are no tasks with a future `activeFrom` date
- **THEN** no alarm is set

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
