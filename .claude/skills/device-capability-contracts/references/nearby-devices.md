# Nearby devices (Bluetooth, NFC)

## What the application can ask for
- **Discover** nearby Bluetooth devices of a known kind (e.g. a heart-rate strap, a scale).
- **Connect** to a device and **exchange data** (read measurements, send commands).
- Be told about **connection state** changes.
- **Read/write NFC tags** when the user taps the device on a tag.

## Semantics
- Discovery returns candidate devices with identifiers and signal
  strength; results arrive over time.
- Connections drop when out of range or when the device sleeps.
- Data from devices is domain-specific (measurement values with units).
- NFC is a short user-initiated interaction (a tap), not a connection.

## Delivery
- Discovery: **stream** (time-limited).
- Connection state: **stream**.
- Read/command: **one-shot** per operation.
- NFC tag taps: **events** while the relevant screen is active.

## Availability
- Bluetooth can be **turned off** by the user -> `TemporarilyUnavailable`.
- NFC hardware is **optional** (missing on many devices) -> `Unsupported`,
  and can be turned off.

## Consent
`NearbyDevices` for scanning/connecting on newer OS versions (older
versions tied it to location consent). NFC: none.

## Lifecycle and background
- Discovery and connections are mainly foreground activities;
  background connections need a user-visible ongoing operation.
- NFC only while the app is in the foreground (or via system tag dispatch).

## Failure modes
Bluetooth off, consent denied, device not found, pairing rejected,
connection lost, timeout, NFC tag unsupported/read error.

## Cost
Scanning is battery-intensive: always time-limit discovery.

## Contract sketch
```kotlin
interface HeartRateDevices {
    suspend fun status(): CapabilityStatus
    fun discover(timeout: Duration): Flow<DiscoveredDevice>
    suspend fun connect(id: DeviceId): ConnectResult           // Connected | NotFound | Rejected | Unavailable(status)
    fun heartRate(id: DeviceId): Flow<HeartRate>               // ends when disconnected
    fun connectionState(id: DeviceId): Flow<ConnectionState>
}

interface TagReader {
    suspend fun status(): CapabilityStatus
    fun taps(): Flow<TagContent>                               // foreground only
}
```
Model ports per **device kind**, not a generic Bluetooth port.

## Do NOT put in the contract
GATT services/characteristics, UUIDs, scan settings, NFC technologies,
platform adapter classes.

## Notes (version-specific, maintained by infrastructure)
- Nearby-device consent introduced in Android 12.
