# Overdue Task Display

## Purpose

Defines requirements for surfacing deadline urgency to the user — both as a visual indicator on task cards and as contextual text in persistent notifications.

## Requirements

### Requirement: Deadline urgency is surfaced as a three-tier visual indicator on the task card
The system SHALL colour the `"Due: <date>"` metadata text according to how close the deadline is:

| Deadline proximity | Colour token |
|--------------------|--------------|
| More than 1 day away (`deadline > tomorrow`) | `MaterialTheme.colorScheme.outline` (default) |
| Exactly tomorrow (`deadline == today + 1`) | `MaterialTheme.colorScheme.tertiary` (caution) |
| Today or already passed (`deadline ≤ today`) | `MaterialTheme.colorScheme.error` (urgent) |

All other metadata text on the same card SHALL remain in the default `outline` colour regardless of tier.

#### Scenario: Task with a deadline more than one day away shows normal metadata colour
- **WHEN** a task has a `deadline` date that is at least two days in the future
- **THEN** the `"Due: <date>"` metadata text is rendered in the normal `outline` colour

#### Scenario: Task whose deadline is tomorrow shows a caution-coloured deadline text
- **WHEN** a task has a `deadline` date that equals tomorrow's date
- **THEN** the `"Due: <date>"` portion of the metadata line is rendered in the `tertiary` colour
- **THEN** the rest of the metadata line (if any) remains in the normal `outline` colour

#### Scenario: Task whose deadline is today or has passed shows an error-coloured deadline text
- **WHEN** a task has a `deadline` date that is today or before today
- **THEN** the `"Due: <date>"` portion of the metadata line is rendered in the `error` colour
- **THEN** the rest of the metadata line (if any) remains in the normal `outline` colour

#### Scenario: Task with no deadline shows no urgency indicator
- **WHEN** a task has no `deadline` date
- **THEN** no urgency styling is applied to the card

### Requirement: Deadline urgency is surfaced in the persistent notification body
The system SHALL include deadline information in the body text of the persistent notification for any task that has a `deadline` set. The body text SHALL reflect the deadline's urgency tier using distinct phrasing:

| Deadline state | Notification body |
|----------------|-------------------|
| No deadline | *(empty)* |
| More than 1 day away | `"Due <date>"` |
| Tomorrow | `"Due tomorrow"` |
| Today | `"Due today"` |
| Already passed | `"Overdue · Due <date>"` |

#### Scenario: Active task with a deadline more than one day away shows the date in the notification
- **WHEN** a persistent notification is posted for a task whose `deadline` is at least two days away
- **THEN** the notification body text is `"Due <date>"` where `<date>` is the formatted deadline

#### Scenario: Active task whose deadline is tomorrow shows "Due tomorrow" in the notification
- **WHEN** a persistent notification is posted (or re-synced) for a task whose `deadline` equals tomorrow's date
- **THEN** the notification body text is `"Due tomorrow"`

#### Scenario: Active task whose deadline is today shows "Due today" in the notification
- **WHEN** a persistent notification is posted (or re-synced) for a task whose `deadline` equals today's date
- **THEN** the notification body text is `"Due today"`

#### Scenario: Active task with an overdue deadline shows overdue prefix in the notification
- **WHEN** a persistent notification is posted (or re-synced) for a task whose `deadline` is before today
- **THEN** the notification body text is `"Overdue · Due <date>"` where `<date>` is the formatted deadline

#### Scenario: Active task with no deadline has empty notification body
- **WHEN** a persistent notification is posted for a task with no `deadline`
- **THEN** the notification body text is empty
