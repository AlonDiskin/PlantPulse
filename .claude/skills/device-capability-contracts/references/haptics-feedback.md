# Haptic feedback

## What the application can ask for
- Give **tactile feedback** for an event: confirmation, warning, error,
  attention (e.g. a timer finished).

## Semantics
- Feedback is expressed as **semantic types** (confirm, reject, alert),
  not patterns; the device renders them as well as it can.
- Best-effort: no confirmation that the user felt it.

## Delivery
**Fire-and-forget command.**

## Availability
Some devices have no or weak vibration hardware; users can disable
haptics or the device may be in silent/do-not-disturb mode.

## Consent
None.

## Lifecycle and background
Foreground use is reliable; background vibration should go through a
notification instead.

## Failure modes
Silently not rendered (no hardware, disabled). Never make a rule depend
on haptics as the only signal.

## Cost
Low; avoid long or repeated feedback.

## Contract sketch
```kotlin
enum class Feedback { Confirm, Reject, Alert }

interface HapticFeedback {
    fun perform(feedback: Feedback)
}
```

## Do NOT put in the contract
Vibration patterns, amplitudes, durations, effect constants.

## Notes (version-specific, maintained by infrastructure)
-
