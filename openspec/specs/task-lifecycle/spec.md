# Task Lifecycle

## Purpose

Defines the valid state transitions for a task and the side-effects that must occur when those transitions happen.

## Requirements

### Requirement: Task state transitions
The system SHALL transition a task from `ACTIVE` to `DONE` when the user interacts with the task completion action, regardless of which surface that action originates from.

#### Scenario: Completing a task from a notification
- **WHEN** the user clicks the "Complete" action on a notification
- **THEN** the task status is updated to `DONE` in the database
- **THEN** the associated notification is removed

#### Scenario: Completing a task from the task board
- **WHEN** the user taps the `check_circle` button on a task card in the task board
- **THEN** the task status is updated to `DONE` in the database
- **THEN** the associated notification is removed
- **THEN** the task card is removed from the task board
