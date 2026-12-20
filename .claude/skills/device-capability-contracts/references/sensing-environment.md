# Environment sensing

## What the application can ask for
- Ambient **light** level (dark/dim/bright).
- **Air pressure** (and derived relative altitude changes).
- **Proximity**: something close to the screen (e.g. phone at the ear, in a pocket).
- Ambient **temperature** and **relative humidity** (rare).

## Semantics
- Light in lux; pressure in hPa; temperature in degrees Celsius; humidity in %.
- Proximity is often binary (near/far), not a distance.
- Readings reflect the device's surroundings, which may differ from the
  user's (pocket, bag, hand heat).

## Delivery
Streams of changing values; one-shot "current value" is derived by
taking the first value of a stream.

## Availability
Frequently **missing**, especially temperature and humidity; pressure
is absent on many budget devices. Always expose `Unsupported`.

## Consent
None for foreground use.

## Lifecycle and background
Foreground use only in practice; not suitable for background rules.

## Failure modes
Unsupported, no first value within a timeout, implausible values.

## Cost
Low to moderate; still stop streams when not needed.

## Contract sketch
```kotlin
enum class LightLevel { Dark, Dim, Normal, Bright }

interface AmbientLight {
    suspend fun status(): CapabilityStatus
    fun levels(): Flow<LightLevel>
}

interface Barometer {
    suspend fun status(): CapabilityStatus
    fun pressure(): Flow<Pressure>          // value object in hPa
}
```

## Do NOT put in the contract
Sensor type constants, raw float arrays, sampling delays.

## Notes (version-specific, maintained by infrastructure)
-
