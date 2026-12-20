# Notifications

## What the application can ask for
- **Inform the user** outside the app (reminder, status, alert).
- **Update or remove** a previously shown notification.
- Offer **actions** on a notification (e.g. "Snooze", "Done").
- Show an **ongoing** notification for a long user-visible operation.
- Know whether notifications **can be shown** at all.

## Semantics
- Notifications belong to user-visible **categories** with an importance
  level; the user can mute each category or all notifications.
- Showing is best-effort: the system or user settings may suppress,
  silence or group notifications (do-not-disturb, muted category).
- Notification actions come back as **events** to the app.

## Delivery
- Show/update/remove: **commands** with an identifier and an outcome.
- Action taps: **events** (stream) handled by an application service.

## Availability
Always available as a mechanism; may be disabled by the user per
category or completely.

## Consent
`Notifications` consent on newer OS versions; on older versions it is
granted by default but the user can still disable notifications.

## Lifecycle and background
Can be shown while the app is closed (typically from background work).

## Failure modes
Consent denied, notifications or category disabled -> `ConsentDenied` /
`Suppressed`; the rule must have a fallback (in-app message on next open).

## Cost
User attention: too many notifications lead users to disable them.
Rules should rate-limit (e.g. "max once per hour").

## Contract sketch
```kotlin
enum class ReminderCategory { ActivityReminders, OrderUpdates, Alerts }   // domain categories
data class Reminder(val id: ReminderId, val category: ReminderCategory,
                    val title: TextKey, val body: TextKey, val actions: List<ReminderAction> = emptyList())

interface UserNotifier {
    suspend fun status(category: ReminderCategory): CapabilityStatus
    suspend fun remind(reminder: Reminder): NotifyOutcome     // Shown | ConsentDenied | Suppressed
    suspend fun withdraw(id: ReminderId)
    fun actions(): Flow<ReminderActionEvent>                    // user tapped an action
}
```
Text is passed as keys/structured content; wording and localisation are
presentation concerns.

## Do NOT put in the contract
Channel IDs, importance constants, pending intents, small icons, styles,
notification builder details.

## Notes (version-specific, maintained by infrastructure)
- Runtime notification consent required since Android 13.
