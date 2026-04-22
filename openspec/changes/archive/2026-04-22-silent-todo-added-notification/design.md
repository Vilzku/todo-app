## Context

Notifications are posted via `DefaultNotificationPublisher`, which registers the channel `todo_channel` with `IMPORTANCE_HIGH`. This causes Android to play an alert sound and show a heads-up (peek) banner every time a todo is added. `NotificationHelper.showNotification()` also sets a static subtitle ("Tap ✓ Complete to resolve this task") that fills the notification with instructions rather than content.

The fix is constrained to two files: `DefaultNotificationPublisher` (channel + builder) and `NotificationHelper` (what content is passed).

## Goals / Non-Goals

**Goals:**
- Suppress alert sound and heads-up banner on notification post
- Notification body shows only the task text — no subtitle

**Non-Goals:**
- Changing the "✓ Complete" action button
- Changing the ongoing/non-dismissable behaviour
- Modifying anything in the database or ViewModel layer

## Decisions

### 1. Rename channel ID to `todo_channel_silent`

The existing constant `NOTIFICATION_CHANNEL_ID = "todo_channel"` is renamed to better reflect the intended behaviour. Since the app is always installed fresh, there is no migration concern — the new channel is simply registered with the correct importance from the start.

### 2. Use `IMPORTANCE_DEFAULT` + `setSound(null, null)` for the new channel

| Level | Sound | Heads-up | Status bar icon | Shown in shade |
|---|---|---|---|---|
| `IMPORTANCE_HIGH` | ✓ | ✓ | ✓ | ✓ |
| `IMPORTANCE_DEFAULT` | ✓ (overridable) | ✗ | ✓ | ✓ |
| `IMPORTANCE_LOW` | ✗ | ✗ | ✗ | ✓ |
| `IMPORTANCE_MIN` | ✗ | ✗ | ✗ | expanded only |

`IMPORTANCE_LOW` was the initial choice, but it **removes the status bar icon** — the persistent visual cue the feature depends on. `IMPORTANCE_DEFAULT` retains the icon and suppresses heads-up banners; sound is then explicitly disabled by calling `channel.setSound(null, null)` on the channel object. This gives exactly the desired behaviour: always-visible icon, never any sound.

`IMPORTANCE_MIN` is ruled out for the same reason as `IMPORTANCE_LOW`, plus it hides the notification below the fold.

Pre-Oreo devices (API < 26): use `.setPriority(NotificationCompat.PRIORITY_DEFAULT)` and `.setSound(null)` on the builder as a fallback.

### 3. Remove the subtitle text — pass empty string from `NotificationHelper`

`NotificationHelper.showNotification()` currently hardcodes `text = "Tap ✓ Complete to resolve this task"`. This text is rendered as the notification's secondary line. Passing `""` (empty string) removes the subtitle entirely. The `NotificationPublisher` interface retains its `text` parameter so no interface breaking change is needed; only the call site in `NotificationHelper` changes.

## Risks / Trade-offs

- **Silent notifications are easier to miss**: Accepted trade-off — this is the stated intent. The notification remains ongoing (non-dismissable), so it stays visible.
