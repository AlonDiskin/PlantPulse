# Location

## What the application can ask for
- **Current location** once.
- **Location updates** while a feature is active.
- **Last known location** (fast, possibly stale).
- **Geofences**: be told when the device enters/leaves/dwells in an area,
  even when the app is closed.
- Distance between locations (pure calculation, no capability needed).

## Semantics
- Latitude/longitude with an **accuracy radius** (meters) and timestamp.
- Precise (meters to tens of meters) vs approximate (around a few km).
  The user can choose approximate even if precise is requested.
- Location can be stale, inaccurate indoors, or jump.

## Delivery
- Current / last known: **one-shot**, may take seconds or time out.
- Updates: **stream** with a requested interval (not guaranteed).
- Geofence transitions: **events**, delivered with delay.

## Availability
The user can switch location off system-wide -> `TemporarilyUnavailable`.
Devices without GPS still offer network-based location.

## Consent
- `ApproximateLocation` or `PreciseLocation` for foreground use.
- `BackgroundLocation` is a **separate, stronger** consent, requested
  only after foreground consent, often via settings; app stores require
  strong justification.
- Geofences that work while the app is closed need background location.

## Lifecycle and background
- Foreground updates: fine while the feature is visible/active.
- Background updates: heavily throttled; continuous background tracking
  requires a user-visible ongoing operation.
- Geofences are the preferred way to react to places in the background;
  events may be delayed by minutes.

## Failure modes
Location off, consent denied/partial (approximate only), timeout, low
accuracy, stale last-known value, geofence limit reached.

## Cost
High accuracy and frequent updates drain battery. Request the lowest
precision and frequency that satisfies the rule.

## Contract sketch
```kotlin
data class GeoPoint(val latitude: Double, val longitude: Double)
data class LocationFix(val point: GeoPoint, val accuracy: Distance, val at: Instant)
enum class Precision { Approximate, Precise }

interface LocationProvider {
    suspend fun status(precision: Precision): CapabilityStatus
    suspend fun currentLocation(precision: Precision, timeout: Duration): LocationResult  // Fix | Timeout | Unavailable(status)
    suspend fun lastKnownLocation(maxAge: Duration): LocationFix?
    fun updates(precision: Precision, interval: Duration): Flow<LocationFix>
}

interface PlaceMonitor {   // geofences
    suspend fun status(): CapabilityStatus            // includes background consent
    suspend fun watch(place: PlaceArea): WatchResult  // Watching | LimitReached | Unavailable(status)
    suspend fun unwatch(placeId: PlaceId)
    fun transitions(): Flow<PlaceTransition>          // Entered | Exited | Dwelling, with timestamp
}
```

## Do NOT put in the contract
Provider names (GPS/network/fused), priority constants, request objects,
pending intents, platform location classes.

## Notes (version-specific, maintained by infrastructure)
- Users can grant approximate-only location since Android 12.
