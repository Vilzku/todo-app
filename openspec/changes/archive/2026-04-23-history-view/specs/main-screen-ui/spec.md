## MODIFIED Requirements

### Requirement: Unimplemented features must not appear
The system SHALL NOT render any UI element that belongs to a feature not yet implemented. This applies unconditionally — placeholder, disabled, greyed-out, and visually hidden states are all forbidden.

#### Scenario: Date and calendar controls absent from input bar
- **WHEN** the user views or interacts with the task input bar
- **THEN** no calendar icon, date picker trigger, or date chip is present in the input bar
