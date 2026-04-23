# Scheduled Task Board

## Purpose

Defines requirements for how the main task board and input bar surface scheduled tasks, date metadata, and date selection to the user.

## Requirements

### Requirement: Scheduled tasks are displayed in a separate Upcoming section
The system SHALL display tasks with an `activeFrom` date in the future in a dedicated **Upcoming** section on the main task board, below the Active section. The Upcoming section SHALL be ordered by `activeFrom` ascending (earliest first). Each section header SHALL only be shown when that section contains at least one task.

#### Scenario: Task with future appear date appears in Upcoming section
- **WHEN** a task has an `activeFrom` date that is after today
- **THEN** the task card appears in the Upcoming section of the main board
- **THEN** the task card does NOT appear in the Active section

#### Scenario: Task without appear date appears in Active section only
- **WHEN** a task has no `activeFrom` date
- **THEN** the task card appears in the Active section
- **THEN** the task card does NOT appear in the Upcoming section

#### Scenario: Upcoming section is hidden when no scheduled tasks exist
- **WHEN** there are no tasks with a future `activeFrom` date
- **THEN** the Upcoming section header and list are not shown

#### Scenario: Upcoming tasks are ordered by appear date ascending
- **WHEN** the Upcoming section contains multiple tasks with different `activeFrom` dates
- **THEN** the task with the earliest `activeFrom` date is shown first

### Requirement: Task cards display date metadata
The system SHALL display date metadata below the task text on each card where at least one date field is set. The metadata SHALL show `Active from: <date>` when `activeFrom` is set, `Due: <date>` when `deadline` is set, and both separated by ` · ` when both are set. No metadata line SHALL be shown when neither field is set. Dates that fall within the current calendar year SHALL be formatted as `MMM d` (e.g. `"May 1"`). Dates that fall outside the current calendar year SHALL be formatted as `MMM d, yyyy` (e.g. `"May 1, 2027"`).

#### Scenario: Card with both active-from and deadline dates shows full metadata
- **WHEN** a task has both `activeFrom` and `deadline` set
- **THEN** the card shows `Active from: <date> · Due: <date>` below the task text

#### Scenario: Card with only active-from date shows active-from metadata
- **WHEN** a task has `activeFrom` set and no `deadline`
- **THEN** the card shows `Active from: <date>` below the task text

#### Scenario: Card with only deadline shows deadline metadata
- **WHEN** a task has `deadline` set and no `activeFrom`
- **THEN** the card shows `Due: <date>` below the task text

#### Scenario: Card with no dates shows no metadata line
- **WHEN** a task has neither `activeFrom` nor `deadline` set
- **THEN** no metadata line is shown below the task text

#### Scenario: Date within current year is formatted without year
- **WHEN** a date on a task card falls within the current calendar year
- **THEN** the date is displayed as `MMM d` (e.g. `"May 1"`)

#### Scenario: Date outside current year is formatted with year
- **WHEN** a date on a task card falls outside the current calendar year
- **THEN** the date is displayed as `MMM d, yyyy` (e.g. `"May 1, 2027"`)

### Requirement: User can select active-from and deadline dates when creating a task
The system SHALL provide a date-range picker (`DatePickerSheet`) accessible via a calendar trailing icon inside the task input text field. The picker SHALL allow the user to select an active-from date and optionally a deadline date. Both dates are optional and independent; the user may set only a deadline with no active-from date. The picker SHALL label the first selection card "ACTIVE FROM" and the second "DEADLINE". Tapping Confirm SHALL apply the selected dates; tapping Clear Dates SHALL remove any previously selected dates.

The picker's month navigation SHALL NOT allow backward navigation past the current month. The day-of-week column headers SHALL be derived from the device locale, using the locale's first day of week for column 0 and locale-appropriate narrow-format labels.

When a deadline date is selected that is before the currently selected active-from date, the selection SHALL be silently rejected and the deadline SHALL remain unchanged.

#### Scenario: Opening the date picker
- **WHEN** the user taps the calendar icon inside the task input field
- **THEN** the DatePickerSheet bottom sheet opens
- **THEN** the two header cards are labelled "ACTIVE FROM" and "DEADLINE"

#### Scenario: Selecting an active-from date and deadline
- **WHEN** the user selects an active-from date and a deadline date in the DatePickerSheet and taps Confirm Schedule
- **THEN** the sheet closes
- **THEN** a date chip showing `"Active from <date> · Due <date>"` appears as the leading element inside the input text field

#### Scenario: Selecting only a deadline date
- **WHEN** the user selects only a deadline date in the DatePickerSheet and taps Confirm Schedule
- **THEN** the sheet closes
- **THEN** a chip showing `"Due <date>"` appears inside the input text field

#### Scenario: Selecting only an active-from date
- **WHEN** the user selects only an active-from date in the DatePickerSheet and taps Confirm Schedule
- **THEN** the sheet closes
- **THEN** a chip showing `"Active from <date>"` appears inside the input text field

#### Scenario: Clearing selected dates
- **WHEN** the user taps Clear Dates in the DatePickerSheet
- **THEN** any previously selected active-from date and deadline are removed
- **THEN** the date chip is removed from the input text field

#### Scenario: Adding a task with dates selected
- **WHEN** dates are selected and the user submits the task via the add button
- **THEN** the task is created with the selected `activeFrom` and `deadline` values
- **THEN** the input field and date chip are cleared

#### Scenario: Month-back navigation is blocked at current month
- **WHEN** the DatePickerSheet is displaying the current month
- **THEN** the backward month navigation control is disabled

#### Scenario: Deadline before active-from is rejected silently
- **WHEN** the user taps a day in the calendar while selecting the deadline
- **AND** that day is before the currently selected active-from date
- **THEN** the deadline selection is not updated

#### Scenario: Day-of-week headers reflect device locale
- **WHEN** the DatePickerSheet calendar grid is displayed
- **THEN** the first column header corresponds to the first day of the week for the device locale
- **THEN** the remaining column headers follow in locale week order
