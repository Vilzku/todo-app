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

### Requirement: Date chip in task input bar
The system SHALL display date information within a custom column container that uses `RoundedCornerShape(16.dp)` (not pill-shaped), with a border that changes color to the primary colour when the text field has focus. The calendar icon button SHALL always be accessible: when no dates are set it is shown inline at the trailing edge of the text-input row; when at least one date is set a dedicated metadata row SHALL appear below the text-input row, with the pill-shaped date chip on the left and the calendar icon button on the right. The chip SHALL use `primaryFixed` as its background, `onPrimaryFixedVariant` as its text and icon colour, a thin `primaryFixedDim` border, and a leading calendar-repeat icon.

#### Scenario: Chip appears below input when dates are selected
- **WHEN** the user has selected an appear date or deadline via the date picker
- **THEN** a pill-shaped chip is shown in the metadata row below the text field, displaying the formatted date(s) with a leading icon
- **THEN** tapping the chip reopens the date picker

#### Scenario: Chip is absent but calendar button is always accessible
- **WHEN** no appear date and no deadline are selected
- **THEN** no chip is shown
- **THEN** the calendar icon button is visible inline at the trailing edge of the text-input row (no separate metadata row is rendered)

#### Scenario: Input container border reflects focus state
- **WHEN** the user taps the text field and it receives focus
- **THEN** the container border colour changes to the primary colour
- **WHEN** the text field loses focus
- **THEN** the container border colour reverts to the outline-variant colour

### Requirement: Calendar range strip uses correct tint colour
The system SHALL visually connect the appear date and deadline date in the calendar grid with a continuous tinted strip. The strip colour SHALL be `primaryFixedDim` at 30% opacity (NOT `primaryContainer`). On the start and end date cells the strip fills only the half of the cell that faces inward toward the range; the date circles at each end naturally bound the strip visually. No additional clipping or rounding is applied to the half-width boxes — doing so creates a gap between the strip and adjacent cells.

#### Scenario: Range fill connects two selected dates with correct colour
- **WHEN** both an appear date and a deadline are selected and they fall on different days
- **THEN** the calendar shows a light-lavender (`primaryFixedDim` at ~30% alpha) tinted strip spanning from the appear-date cell to the deadline-date cell
- **THEN** the cells between the two dates are filled with the full-width strip to create a seamless bar
- **THEN** the start and end date cells show a half-width strip that abuts the date circle on the inward-facing side

### Requirement: Deadline date shown with a dashed circle border in the calendar
The system SHALL render the deadline date cell with a dashed circle border (not solid) and the primary colour, with no background fill. The appear date cell SHALL use a solid filled circle with the primary colour.

#### Scenario: Appear date cell appears as solid filled circle
- **WHEN** the user has set an appear date in the calendar picker
- **THEN** that date cell shows a solid primary-colour filled circle with white text

#### Scenario: Deadline date cell appears as dashed circle outline
- **WHEN** the user has set a deadline date in the calendar picker
- **THEN** that date cell shows a dashed primary-colour circle border with primary-colour text and no background fill

### Requirement: Unimplemented features must not appear
The system SHALL NOT render any UI element that belongs to a feature not yet implemented. This applies unconditionally — placeholder, disabled, greyed-out, and visually hidden states are all forbidden.
