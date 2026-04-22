## ADDED Requirements

### Requirement: Periodic self-healing of notifications
The system SHALL use `WorkManager` to periodically scan for `ACTIVE` tasks that lack an active notification.

#### Scenario: Periodic sync check
- **WHEN** the `WorkManager` periodic task runs
- **THEN** the system checks the Room database for all `ACTIVE` tasks
- **THEN** for any task that does not have an active notification, a new notification is created
