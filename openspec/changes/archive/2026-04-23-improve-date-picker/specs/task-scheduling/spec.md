## MODIFIED Requirements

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
- **THEN** that date is set as the appear date
- **THEN** the date picker immediately switches focus to the deadline card
