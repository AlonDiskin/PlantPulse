# Motion and physical activity

## What the application can ask for
- The user's **activity state**: still, walking, running, cycling, in vehicle, unknown.
- **Transitions** between activity states (started/stopped walking).
- **Step counts** over a period (today, since an instant).
- **Device motion events**: shake, tilt, sudden movement, free fall.
- **Device orientation/heading** (which way the device points, flat/upright).
- **Rotation rate / acceleration** values for custom detection logic.

## Semantics
- Activity states are **classifications with confidence**, produced with
  delay (seconds to minutes) and may be wrong for short periods.
- Step counts are approximate; they may arrive in batches, and some
  sources count only while the device is carried.
- Raw motion values: acceleration in m/s^2, rotation in rad/s,
  orientation in degrees; values are noisy and device-dependent.
- Every reading/transition has a timestamp; use it instead of arrival time.

## Delivery
- Activity state and transitions: **stream** of changes.
- Steps: **one-shot** query for a period, or **stream** of updates.
- Raw motion: **high-frequency stream** (many values per second);
  consumers usually need a derived event, not raw data.

## Availability
- Raw motion (acceleration, rotation) is available on almost all phones.
- Step counting and activity recognition depend on hardware and system
  services; may be missing on some devices -> `Unsupported`.
- Orientation quality varies (magnetic interference).

## Consent
- Activity state and step counts: **PhysicalActivity** consent.
- Raw motion in the foreground: usually no consent; very high rates may
  need special access.

## Lifecycle and background
- Raw motion streams are practical only **while the app is active**;
  continuous background sensing requires a user-visible ongoing
  operation and has battery/store-policy implications.
- Activity transitions and step counts can be tracked by the system
  while the app is not running and read later -> prefer these for
  background rules.
- Battery saving may delay updates.

## Failure modes
- Unsupported device, consent denied/revoked, no data yet, gaps in data,
  delayed or batched updates, misclassification.

## Cost
- Raw high-rate motion: high battery cost. Request the lowest rate and
  prefer derived events (shake detected, activity changed).
- Activity transitions / system step counting: low cost.

## Contract sketch
```kotlin
enum class ActivityState { Still, Walking, Running, Cycling, InVehicle, Unknown }
data class ActivityChange(val state: ActivityState, val confidence: Percentage, val at: Instant)

interface ActivityMonitor {
    suspend fun status(): CapabilityStatus
    fun activityChanges(): Flow<ActivityChange>
    suspend fun lastKnownActivity(): ActivityChange?
}

interface StepCounter {
    suspend fun status(): CapabilityStatus
    suspend fun steps(period: TimePeriod): StepCountResult   // Counted(StepCount) | NoData | Unavailable(status)
}

interface MotionGestures {
    fun shakes(sensitivity: Sensitivity = Sensitivity.Normal): Flow<Instant>   // foreground use
}
```

## Do NOT put in the contract
Sensor types, sampling delays in microseconds, "since boot" counters,
raw event arrays, detection thresholds of a specific algorithm.

## Notes (version-specific, maintained by infrastructure)
- Physical activity consent required since Android 10.
