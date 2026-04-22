# Main Screen UI

## Purpose

Defines the layout, components, and interaction model of the primary task board screen — the sole entry point of the application.

## Requirements

### Requirement: Task board is the primary screen
The system SHALL display a task board screen as the sole primary entry point of the application.

#### Scenario: App opens to task board
- **WHEN** the user launches the application
- **THEN** the task board screen is displayed
- **THEN** all tasks with status `ACTIVE` are shown as cards in a scrollable list

### Requirement: Task card layout
The system SHALL render each active task as a card showing the task title and a completion button.

#### Scenario: Task card content
- **WHEN** an active task is displayed on the task board
- **THEN** the task title is shown in the card body
- **THEN** a `check_circle` completion button is visible on the trailing edge of the card

### Requirement: Task input bar
The system SHALL display a persistent input bar fixed at the bottom of the task board screen.

#### Scenario: Adding a task via the input bar
- **WHEN** the user types a non-empty title in the input field and taps the submit (add) button
- **THEN** a new task with status `ACTIVE` is created with the given title
- **THEN** the new task card appears in the task board list

#### Scenario: Empty input is not submitted
- **WHEN** the user taps the submit button with an empty input field
- **THEN** no task is created

### Requirement: Unimplemented features must not appear
The system SHALL NOT render any UI element that belongs to a feature not yet implemented. This applies unconditionally — placeholder, disabled, greyed-out, and visually hidden states are all forbidden.

#### Scenario: History navigation absent from task board
- **WHEN** the user views the task board screen
- **THEN** no history navigation element (icon, button, or link) is present anywhere in the layout

#### Scenario: Date and calendar controls absent from input bar
- **WHEN** the user views or interacts with the task input bar
- **THEN** no calendar icon, date picker trigger, or date chip is present in the input bar
