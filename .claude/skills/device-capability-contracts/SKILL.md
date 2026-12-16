---
name: device-capability-contracts
description: Device and Android platform capabilities described as contract-relevant properties (what can be provided, delivery style, availability, consent, lifecycle limits, failure modes, cost), and how to design implementation-free ports and contract specs for the infrastructure layer. Use when composing application services or business rules that need device or OS capabilities, or when defining interfaces for infrastructure to implement.
---

# Device capability contracts

You design the application layer of an Android app without knowing how
the platform is implemented. You must still know **what the device and
the OS can provide and under which constraints**, so the ports (interfaces)
you define can actually be implemented and behave correctly in the real
world.

This skill describes capabilities only in terms that matter for contracts.
It deliberately contains no Android API names, classes or mechanisms. How
a capability is implemented is the infrastructure layer's concern.

---

## 1. Capability catalog

Read only the files relevant to the requirement at hand.

| Need | Reference |
|---|---|
| User consent for any protected capability | [consent-permissions.md](references/consent-permissions.md) |
| Movement, steps, activity (walking, still, in vehicle), orientation | [sensing-motion-activity.md](references/sensing-motion-activity.md) |
| Light, pressure, proximity, temperature, humidity | [sensing-environment.md](references/sensing-environment.md) |
| Where the user/device is, geofences | [location.md](references/location.md) |
| Online/offline, metered networks | [connectivity.md](references/connectivity.md) |
| Run something later, periodically, or reliably after the app closes | [background-work.md](references/background-work.md) |
| Inform the user outside the app | [notifications.md](references/notifications.md) |
| Keep data: settings, records, files, secrets | [storage-persistence.md](references/storage-persistence.md) |
| Verify the user is present (biometrics, device credential) | [identity-auth.md](references/identity-auth.md) |
| Photos, video, audio recording | [media-capture.md](references/media-capture.md) |
| Bluetooth devices, NFC tags | [nearby-devices.md](references/nearby-devices.md) |
| Battery, power saving, time, time zone, locale, app lifecycle | [system-state.md](references/system-state.md) |
| Share, open links, pick files/contacts via other apps | [external-apps.md](references/external-apps.md) |
| Vibration/haptic feedback | [haptics-feedback.md](references/haptics-feedback.md) |

Every capability file follows [capability-template.md](references/capability-template.md).

---

## 2. From requirement to contract

1. **State the need in domain terms.** "Remind the user if they have
   been inactive for 60 minutes" -> needs: *know whether the user is
   moving*, *evaluate later even if the app is closed*, *inform the user*.
   Never start from a mechanism ("use the accelerometer").
2. **Map each need to capabilities** using the catalog.
3. **Read the capability properties** that shape the contract:
   delivery style, availability, consent, lifecycle limits, failure
   modes, cost.
4. **Decide what the rule does in every non-happy case**: capability
   unsupported, consent denied, temporarily unavailable, app in the
   background, data inaccurate or late. These are business decisions;
   make them explicit in the application service.
5. **Define one small port per need** (section 3).
6. **Write a contract spec** for infrastructure (section 5) and a
   contract test (section 6).
7. **Validate with examples**: walk each requirement example through the
   application service using fakes of the new ports.

---

## 3. Port design rules

1. **Domain language.** `ActivityMonitor`, `ReminderScheduler`,
   `UserNotifier`, not `SensorService`, `WorkManagerWrapper`.
2. **Express the need, not the mechanism.** `activityChanges()`, not
   `accelerometerReadings()`. Infrastructure picks the best mechanism.
3. **Small, focused ports.** One capability need per port. Several
   consumers needing different subsets get different ports.
4. **Delivery style matches the capability:**
   - one-shot request/answer -> `suspend fun`
   - continuous or changing values -> `Flow<T>` (cold; collection starts
     and stops the underlying work)
   - "do this later" -> fire-and-forget command with an identifier
5. **Explicit availability and consent.** Any capability that can be
   missing or refused exposes it (section 4). Never model it as an
   exception or a null.
6. **Typed outcomes for expected failures.** Sealed results with
   domain-meaningful cases. Exceptions only for programming errors.
7. **Units and meaning in types.** `Duration`, `Distance`, `StepCount`,
   `Instant`, `Percentage` value objects - never raw `Float`/`Long`
   with units in comments.
8. **Ask for "just enough".** Parameters express the required quality
   (`Precision.Approximate`, `UpdateRate.Low`), not mechanism settings.
   Lower quality usually means less battery, data and consent.
9. **No platform types or concepts.** No Android classes, no "intent",
   "service", "activity" (Android sense), "channel", "worker",
   "permission string". Use `CapabilityStatus`, `ConsentState`, etc.
10. **Time and identity come in.** Use `Clock` and ID generator ports;
    never assume the device wall clock is trustworthy (see system-state).
11. **Cancellation is part of the contract.** Long-running or streaming
    operations stop when the caller cancels collection or the scope.
12. **Testable by design.** Every port must be easy to fake with
    scripted values, including all failure and consent cases.

---

## 4. Shared contract vocabulary

Use these types (in the application layer) consistently across ports:

```kotlin
sealed interface CapabilityStatus {
    data object Available : CapabilityStatus
    data object Unsupported : CapabilityStatus              // device/OS cannot provide it, ever
    data class ConsentRequired(val consent: Consent) : CapabilityStatus   // can be asked for
    data class ConsentDenied(val consent: Consent, val canAskAgain: Boolean) : CapabilityStatus
    data object TemporarilyUnavailable : CapabilityStatus   // e.g. turned off by the user, no signal
}

enum class Consent { Notifications, PreciseLocation, ApproximateLocation, BackgroundLocation,
    PhysicalActivity, Camera, Microphone, NearbyDevices, BodySensors, ExactTiming }

sealed interface ConsentOutcome {
    data object Granted : ConsentOutcome
    data class Denied(val canAskAgain: Boolean) : ConsentOutcome
}
```

Rules:
- The **application layer decides when** consent is needed, based on
  the rule being executed, and what to do on each outcome.
- The **presentation layer** shows explanations and the system prompt;
  it reports the outcome back. Ports never show UI.
- `Unsupported` is permanent for this device: the rule must degrade or
  hide the feature. `TemporarilyUnavailable` may change: observe or retry.
- Extend `Consent` only with capabilities that really need user consent
  (see consent-permissions.md).

---

## 5. Contract spec (handoff to infrastructure)

For every new or changed port, write a spec next to the feature's docs:

```markdown
# Contract: <PortName>
Owner: application layer   Implemented by: infrastructure (<data|device>)

## Purpose
One sentence in domain language: which need this serves.

## Interface
<Kotlin interface + domain types, no platform types>

## Semantics
- Meaning of each operation and value, units, accuracy expectations
- Delivery: one-shot / stream (initial value? frequency? conflation allowed?)
- Ordering and timestamps

## Availability and consent
- Which CapabilityStatus values are possible and when
- Required consent(s); behaviour when denied

## Lifecycle requirements
- Must work: foreground only | while app process alive | after app is closed | across reboot
- Acceptable delay/latency

## Failure model
| Situation | Outcome returned/emitted |
|---|---|

## Non-functional
- Battery/data budget, update rate, precision ("just enough")

## Fake behaviour
How the in-memory fake must behave (scriptable values, failure switches).

## Contract tests
Path of the abstract contract test class.

## Open questions for infrastructure
```

Infrastructure implements the spec as written. If a capability property
makes the spec impossible, infrastructure reports back; the contract is
changed only by agreement, never silently.

---

## 6. Contract tests

- For each port, write an abstract contract test (behaviour every
  implementation must satisfy): emitted values, status reporting,
  failure outcomes, cancellation.
- The fake runs these tests on the JVM; the real adapter runs the same
  tests in infrastructure (Robolectric/instrumented) - see the
  unit-testing skill's contract-test pattern.
- Contract tests describe semantics only; they never depend on how the
  adapter is implemented.

---

## 7. Worked example

Requirement: *"During the day (08:00-20:00), if the user has not moved
for 60 minutes, remind them to stand up. Never remind more than once
per hour."*

Needs -> capabilities: activity state (sensing-motion-activity),
evaluation while the app is closed (background-work), inform the user
(notifications), local time of day (system-state), consent
(consent-permissions).

```kotlin
interface ActivityMonitor {
    suspend fun status(): CapabilityStatus
    fun activityChanges(): Flow<ActivityChange>        // ActivityChange(state: ActivityState, at: Instant)
    suspend fun lastKnownActivity(): ActivityChange?   // null if none recorded yet
}

interface InactivityCheckScheduler {
    fun scheduleNextCheck(after: Duration)             // inexact; survives app close and reboot
    fun cancelChecks()
}

interface UserNotifier {
    suspend fun status(): CapabilityStatus
    suspend fun remind(reminder: Reminder): NotifyOutcome   // Shown | ConsentDenied | Suppressed
}

class EvaluateInactivityService(
    private val activity: ActivityMonitor,
    private val notifier: UserNotifier,
    private val scheduler: InactivityCheckScheduler,
    private val reminders: ReminderLog,
    private val clock: Clock,
    private val policy: InactivityPolicy,              // pure domain rule
) {
    suspend fun evaluate(): EvaluationResult { ... }   // decides; ports only do
}
```
Decisions made explicit in the service: activity `Unsupported` ->
feature disabled with reason; consent denied -> no reminders, report
state to UI; check runs late (background limits) -> evaluate with the
actual elapsed time from timestamps, not the scheduled time.

---

## 8. Checklist

- [ ] Each need stated in domain terms before choosing capabilities.
- [ ] Every non-happy case (unsupported, consent denied, unavailable,
      background, late, inaccurate) has an explicit business decision.
- [ ] Ports are small, domain-named, mechanism-free, platform-type-free.
- [ ] Delivery style matches the capability (suspend / Flow / command).
- [ ] Availability and consent use the shared vocabulary.
- [ ] Units and quality requirements expressed as types/parameters.
- [ ] Contract spec written; contract test defined; fake available.
- [ ] Lifecycle requirement stated (foreground / process alive / after close / reboot).

## 9. Stop and ask when

- You are not sure a capability exists or behaves as assumed on Android:
  record an open question for infrastructure; do not invent capabilities.
- A requirement needs continuous background sensing or exact timing
  (high cost, special consent, store-policy implications): confirm the
  requirement before designing for it.
- A requirement implies collecting sensitive data (precise/background
  location, audio, health) without a clear user benefit.
- Infrastructure reports that a contract cannot be implemented as specified.
