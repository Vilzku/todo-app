## 1. Channel Update

- [x] 1.1 Rename the constant to `NOTIFICATION_CHANNEL_ID = "todo_channel_silent"` in `DefaultNotificationPublisher`
- [x] 1.2 Update `ensureChannelExists()` to create the channel with `NotificationManager.IMPORTANCE_DEFAULT` and `setSound(null, null)`

## 2. Notification Builder Update

- [x] 2.1 Replace `NOTIFICATION_CHANNEL_ID` with `NOTIFICATION_CHANNEL_SILENT_ID` in the `NotificationCompat.Builder` call inside `showNotification()`
- [x] 2.2 Add `.setPriority(NotificationCompat.PRIORITY_DEFAULT)` and `.setSound(null)` to the builder for pre-API 26 compatibility

## 3. Content Simplification

- [x] 3.1 In `NotificationHelper.showNotification()`, remove the `text` argument (or pass `""`) so the subtitle is no longer shown

## 4. Tests

- [x] 4.1 Update `NotificationHelperTest` to assert that `showNotification()` calls the publisher with an empty/absent text argument
- [x] 4.2 Add a unit test verifying that the channel created by `ensureChannelExists()` has `IMPORTANCE_DEFAULT` and `sound == null`
