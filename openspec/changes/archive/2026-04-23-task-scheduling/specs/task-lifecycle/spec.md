## ADDED Requirements

### Requirement: Task can be created in a Scheduled state
The system SHALL support a Scheduled state for tasks whose `activeFrom` date is in the future. A Scheduled task has `status = ACTIVE` in the database but has no active notification and appears in the Upcoming section rather than the Active section. The transition from Scheduled to Active SHALL occur automatically at 5:00 AM on the `activeFrom` date without any user interaction.

#### Scenario: Task with future appear date starts in Scheduled state
- **WHEN** a task is created with an `activeFrom` date in the future
- **THEN** the task is stored with `status = ACTIVE`
- **THEN** the task appears in the Upcoming section with no notification posted

#### Scenario: Scheduled task transitions to Active automatically
- **WHEN** the system activates a task at 5:00 AM on its `activeFrom` date
- **THEN** the task moves from the Upcoming section to the Active section on the board
- **THEN** a persistent notification is posted for the task
- **THEN** no user interaction is required for this transition

#### Scenario: Completing a scheduled task before its appear date
- **WHEN** the user taps the complete button on a task card in the Upcoming section
- **THEN** the task status is updated to `DONE` in the database
- **THEN** any pending activation alarm is cancelled if no other tasks share that activation date
- **THEN** the task card is removed from the Upcoming section
