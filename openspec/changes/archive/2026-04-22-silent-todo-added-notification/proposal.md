## Why

When a todo is added, the notification currently interrupts with an alert sound, which is distracting. The intent is the opposite — the notification should act as a quiet visual cue so the user can glance at it, register the task, and move on. No sound, no decoration, just the text.

## What Changes

- Notification posted when a todo is added will use `NotificationCompat.PRIORITY_LOW` (or equivalent) to suppress the alert sound and heads-up popup
- Notification content will display only the task text — no subtitle, no icon badges, no expanded actions beyond what already exists for completion
- `IMPORTANCE_LOW` channel configuration on Android 8+ (Oreo) to prevent the OS from playing a sound for this notification channel

## Capabilities

### New Capabilities
<!-- None - this is purely a refinement of existing notification behaviour -->

### Modified Capabilities
- `persistent-notifications`: Notifications must be silent (no alert sound) and show only the todo text without decorative content. The notification channel importance must be set to suppress sound.

## Impact

- `NotificationHelper` (or equivalent class managing `NotificationManager` / `NotificationCompat.Builder`) — channel creation and builder configuration
- Existing `persistent-notifications` spec — new requirements for silence and content simplicity
- No database schema changes; no new permissions required
