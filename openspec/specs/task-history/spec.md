# Task History

## Purpose

Defines the History screen — a read-only view of all completed tasks ordered by completion time — and the data model changes that make it possible (timestamp columns on `TodoItem` and the navigation entry point on the task board app bar).

## Requirements

### Requirement: History screen navigation entry point
The system SHALL display a `history` (clock) icon button in the trailing slot of the task board app bar. Tapping it SHALL navigate to the History screen.

#### Scenario: History icon visible on task board
- **WHEN** the user views the task board
- **THEN** a `history` icon button is present in the top-right of the app bar

#### Scenario: Tapping history icon opens history screen
- **WHEN** the user taps the `history` icon on the task board
- **THEN** the History screen is displayed, replacing the task board

### Requirement: History screen displays completed tasks
The system SHALL display a History screen that lists all tasks with status `DONE`, ordered by `completedAt` descending (most recently completed first).

#### Scenario: History list shows completed tasks in order
- **WHEN** the user opens the History screen
- **THEN** all tasks with status `DONE` are listed
- **THEN** tasks are ordered most-recently-completed first

#### Scenario: Empty history state
- **WHEN** the user opens the History screen and no tasks have ever been completed
- **THEN** the list is empty (no crash, no placeholder required)

### Requirement: History screen shows task timestamps
The system SHALL display a creation timestamp (`createdAt`) and completion timestamp (`completedAt`) for each task in the history list, when those values are available.

#### Scenario: Task with known timestamps
- **WHEN** a completed task has non-zero `createdAt` and non-null `completedAt`
- **THEN** both timestamps are shown, formatted as human-readable date and time

#### Scenario: Task with unknown timestamps
- **WHEN** a completed task has `createdAt == 0` or `completedAt == null`
- **THEN** the respective timestamp label is omitted from the UI (no crash, no "null" text)

### Requirement: Back navigation from History screen
The system SHALL return to the task board when the user triggers back navigation from the History screen.

#### Scenario: Back press returns to task board
- **WHEN** the user presses the system back button or taps the back arrow on the History screen
- **THEN** the History screen is dismissed
- **THEN** the task board is displayed

### Requirement: Task timestamps recorded at lifecycle events
The system SHALL record `createdAt` as the epoch-millis timestamp at task insertion time, and `completedAt` as the epoch-millis timestamp at the moment the task transitions to `DONE`.

#### Scenario: Task creation records createdAt
- **WHEN** a new task is inserted into the database
- **THEN** its `createdAt` field is set to the current epoch-millis time

#### Scenario: Task completion records completedAt
- **WHEN** a task is marked as `DONE`
- **THEN** its `completedAt` field is set to the current epoch-millis time
