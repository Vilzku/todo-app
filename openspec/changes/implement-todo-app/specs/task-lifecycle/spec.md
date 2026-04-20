## ADDED Requirements

### Requirement: Task state transitions
The system SHALL transition a task from `ACTIVE` to `DONE` when the user interacts with the task completion action.

#### Scenario: Completing a task
- **WHEN** the user clicks the "Complete" action on a notification
- **THEN** the task status is updated to `DONE` in the database
- **THEN** the associated notification is removed
