## MODIFIED Requirements

### Requirement: Task input bar
The system SHALL display a persistent input bar fixed at the bottom of the task board screen. The input bar SHALL be positioned above the system navigation bar at all times and SHALL remain fully visible above the software keyboard when the keyboard is open.

#### Scenario: Adding a task via the input bar
- **WHEN** the user types a non-empty title in the input field and taps the submit (add) button
- **THEN** a new task with status `ACTIVE` is created with the given title
- **THEN** the new task card appears in the task board list

#### Scenario: Empty input is not submitted
- **WHEN** the user taps the submit button with an empty input field
- **THEN** no task is created

#### Scenario: Input bar clears system navigation bar
- **WHEN** the task board screen is displayed
- **THEN** the input bar content (text field and add button) is fully visible above the system navigation bar and is not obscured by it

#### Scenario: Input bar lifts above software keyboard
- **WHEN** the user taps the text input field and the software keyboard opens
- **THEN** the input bar is fully visible above the keyboard
- **THEN** the task list content area shrinks to fit between the top bar and the lifted input bar
- **THEN** no part of the input bar or add button is hidden behind the keyboard
