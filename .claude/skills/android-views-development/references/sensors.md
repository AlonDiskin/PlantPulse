# Device sensors

Sensors are device adapters: `SensorManager` code implements a port
defined by the inner layers and emits domain-meaningful readings.
Location and camera have their own APIs (Fused Location Provider,
CameraX) and are not covered here.

## Sensor types (common)
| Need | Sensor | Notes |
|---|---|---|
| Device motion / shake / tilt | `TYPE_ACCELEROMETER`, `TYPE_LINEAR_ACCELERATION`, `TYPE_GRAVITY` | Linear acceleration excludes gravity |
| Rotation rate | `TYPE_GYROSCOPE` | rad/s |
| Orientation | `TYPE_ROTATION_VECTOR` (+ `SensorManager.getRotationMatrixFromVector`, `getOrientation`) | Prefer over raw magnetometer math |
| Steps | `TYPE_STEP_COUNTER` (cumulative since boot), `TYPE_STEP_DETECTOR` | Need `ACTIVITY_RECOGNITION` runtime permission (API 29+) |
| Environment | `TYPE_LIGHT`, `TYPE_PRESSURE`, `TYPE_AMBIENT_TEMPERATURE`, `TYPE_RELATIVE_HUMIDITY` | Often missing on devices |
| Proximity | `TYPE_PROXIMITY` | Often binary near/far |

Always check availability: `sensorManager.getDefaultSensor(type)` returns
`null` when the device has no such sensor.

## Port and adapter
```kotlin
// Defined by the inner layer, in domain terms
interface MotionSensor {
    val isAvailable: Boolean
    fun accelerations(rate: SamplingRate = SamplingRate.Normal): Flow<Acceleration>
}

// Device adapter
class AndroidMotionSensor @Inject constructor(
    @ApplicationContext context: Context,
) : MotionSensor {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val sensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)

    override val isAvailable: Boolean get() = sensor != null

    override fun accelerations(rate: SamplingRate): Flow<Acceleration> = callbackFlow {
        val s = sensor ?: run { close(SensorUnavailable); return@callbackFlow }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                trySend(Acceleration(event.values[0], event.values[1], event.values[2], event.timestamp))
            }
            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, s, rate.toAndroid(), /* maxReportLatencyUs = */ 0)
        awaitClose { sensorManager.unregisterListener(listener) }
    }.conflate()
}

private fun SamplingRate.toAndroid() = when (this) {
    SamplingRate.Ui -> SensorManager.SENSOR_DELAY_UI
    SamplingRate.Normal -> SensorManager.SENSOR_DELAY_NORMAL
    SamplingRate.Game -> SensorManager.SENSOR_DELAY_GAME
}
```
Rules:
- Wrap listeners in `callbackFlow`; register on collection start and
  **unregister in `awaitClose`**. Never leave listeners registered.
- Copy values out of `SensorEvent` immediately; the event object is
  reused by the framework.
- `conflate()` or `sample()` downstream when consumers are slower than
  the sensor; heavy processing off the main thread (`flowOn`).
- Map raw values to domain types (`Acceleration`, `StepCount`,
  `Heading`) inside the adapter; the rest of the app never sees
  `SensorEvent`.
- Choose the lowest sampling rate that meets the need; use batching
  (`maxReportLatencyUs > 0`) for background-tolerant data to save power.
- Sampling above 200 Hz on Android 12+ requires the
  `HIGH_SAMPLING_RATE_SENSORS` permission; avoid unless necessary.
- `TYPE_STEP_COUNTER` is cumulative since reboot: persist a baseline and
  compute deltas; handle resets after reboot.

## Lifecycle
- Collect sensor Flows lifecycle-aware so sampling stops in the
  background:
  - in Fragments: `repeatOnLifecycle(Lifecycle.State.STARTED)`;
  - in ViewModels: expose with `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)`
    so collection stops shortly after the UI goes away.
- Continuous background sensing requires a foreground service with the
  appropriate type (e.g. `health`) and user-visible notification; design
  for it explicitly, never by leaking listeners.

## Permissions and manifest
- Declare optional hardware so the app is not filtered out of Play:
  `<uses-feature android:name="android.hardware.sensor.stepcounter" android:required="false" />`.
- Request runtime permissions (`ACTIVITY_RECOGNITION`, `BODY_SENSORS`)
  from the UI; adapters report `PermissionMissing` instead of crashing.

## Testing
- Inner layers test against a `FakeMotionSensor` emitting scripted values
  (`MutableSharedFlow` or `flowOf(...)`).
- Adapter mapping logic (filters, conversions, step deltas) in pure
  functions with JVM unit tests.
- Real sensor behaviour verified manually or with instrumented tests on
  devices that have the sensor; Robolectric's `ShadowSensorManager` can
  simulate registration and events for the adapter wiring.
