# System state (battery, power, time, locale, app lifecycle)

## What the application can ask for
- **Battery** level and whether the device is **charging**.
- Whether **power saving** mode is on (rules may reduce work).
- **Current time** (`Clock`) and the user's **time zone**, and changes to them.
- The user's **locale** (language/region) and its changes.
- Whether the app is **in the foreground or background**.

## Semantics
- **Wall-clock time can be wrong or change**: user edits, network time
  corrections, time-zone travel, daylight-saving shifts. Use instants
  (UTC) for storage and calculations; convert to local time only for
  rules that are about local time ("between 08:00 and 20:00").
- Measure elapsed durations from instants recorded by the app, and be
  tolerant of jumps (negative or huge elapsed values).
- **App process can be killed** at any time in the background; in-memory
  state is lost. Rules must persist what they need to continue.
- Foreground/background state changes frequently (screen off, switching apps).

## Delivery
- Current values: **one-shot**.
- Changes (battery, power saving, time zone, locale, app foreground): **streams**.

## Availability
Always available.

## Consent
None.

## Lifecycle and background
Readable whenever the process runs. Changes while the process is dead
are not observed; re-read on start.

## Failure modes
Clock jumps, time zone change during an ongoing period, process death
mid-operation.

## Cost
Negligible.

## Contract sketch
```kotlin
interface Clock { fun now(): Instant }
interface TimeZoneProvider { fun current(): ZoneId; fun changes(): Flow<ZoneId> }

data class PowerState(val batteryLevel: Percentage, val charging: Boolean, val powerSaving: Boolean)
interface PowerStateMonitor {
    suspend fun current(): PowerState
    fun changes(): Flow<PowerState>
}

enum class AppVisibility { Foreground, Background }
interface AppVisibilityMonitor { fun changes(): Flow<AppVisibility> }
```

## Do NOT put in the contract
Broadcast actions, system services, lifecycle owner classes, uptime vs
elapsed-realtime clock names.

## Notes (version-specific, maintained by infrastructure)
-
