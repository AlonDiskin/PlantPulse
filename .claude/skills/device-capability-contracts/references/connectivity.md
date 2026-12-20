# Connectivity

## What the application can ask for
- Is the device **online** (with working internet), now and as it changes.
- Is the connection **metered** (mobile data, hotspot) or unmetered.
- Rough connection **type/quality** when it matters for a decision
  (e.g. defer large uploads).

## Semantics
- "Connected" does not guarantee the backend is reachable; only an
  actual request proves it. Use connectivity as a hint, not a guarantee.
- State can change at any moment.

## Delivery
- Current state: **one-shot**.
- Changes: **stream** with an initial value.

## Availability
Always available; no hardware constraints.

## Consent
None.

## Lifecycle and background
Observing changes is a foreground concern. For "do this when online",
use background-work with a network requirement instead of observing.

## Failure modes
Flapping connections, captive portals (connected but no internet),
airplane mode.

## Cost
Negligible.

## Contract sketch
```kotlin
data class ConnectivityState(val online: Boolean, val metered: Boolean)

interface ConnectivityMonitor {
    suspend fun current(): ConnectivityState
    fun changes(): Flow<ConnectivityState>
}
```
Rules should treat remote calls as able to fail regardless of this state.

## Do NOT put in the contract
Transport types, network callbacks, capability flags of the platform.

## Notes (version-specific, maintained by infrastructure)
-
