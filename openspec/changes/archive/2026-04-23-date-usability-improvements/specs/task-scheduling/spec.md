## ADDED Requirements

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

## MODIFIED Scenarios

### Scenario: Selecting an appear date auto-advances to deadline mode
**Previous**: Auto-advance always occurred after selecting an active-from date.

**Updated**:
- **WHEN** the user taps a valid (non-past) date while the appear-date card is active
- **AND** no deadline date is currently selected
- **THEN** that date is set as the appear date
- **THEN** the date picker immediately switches focus to the deadline card

#### Scenario: Changing an appear date does not auto-advance when deadline already exists
- **WHEN** the user taps a valid (non-past) date while the appear-date card is active
- **AND** a deadline date is already selected
- **THEN** that date is set as the appear date
- **THEN** the date picker remains focused on the appear-date card
