# Task Persistence

## Purpose

Defines requirements for ensuring tasks and their notifications survive device reboots.

## Requirements

### Requirement: Task persistence across reboots
The system SHALL use a `BroadcastReceiver` to detect `BOOT_COMPLETED` and re-emit notifications for all `ACTIVE` tasks.

#### Scenario: Re-emitting notifications after boot
- **WHEN** the device completes its boot process
- **THEN** the `BootReceiver` is triggered
- **THEN** all tasks with status `ACTIVE` in the Room database are used to trigger a new notification
