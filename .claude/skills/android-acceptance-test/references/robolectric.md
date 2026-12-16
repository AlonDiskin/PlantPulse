# Robolectric for Green Coffee feature tests

## Essentials
- `unitTests.isIncludeAndroidResources = true` so layouts, resources and
  test assets are available.
- Robolectric runs on **JUnit 4**. Green Coffee test classes are
  parameterized: use `ParameterizedRobolectricTestRunner` with
  `@ParameterizedRobolectricTestRunner.Parameters`.
- Pin the SDK: `@Config(sdk = [N])` or `src/test/resources/robolectric.properties`
  (`sdk=N`), using a level your Robolectric version supports.
- Hilt: `@Config(application = HiltTestApplication::class)` (or
  `application=dagger.hilt.android.testing.HiltTestApplication` in
  `robolectric.properties`).
- Feature files: loaded from the module's **test assets**
  (`src/test/assets/...`); verify the exact path Green Coffee resolves
  once and reuse it.

## Synchronisation
- The main looper runs in PAUSED mode. Espresso actions and assertions
  idle the main looper; after work posted outside Espresso call
  `shadowOf(Looper.getMainLooper()).idle()`.
- Coroutines: production code uses injected dispatchers; Hilt test
  modules may provide dispatchers that run eagerly or are advanced by the driver.
- Background work: WorkManager test helper with `SynchronousExecutor`.
- MockWebServer calls run on OkHttp threads: wait for the resulting UI
  state with Espresso (plus an idling resource if needed), not sleeps.

## Shadows commonly used in feature tests
| Need | Shadow |
|---|---|
| Grant/deny permissions | `shadowOf(application).grantPermissions(...)` / `denyPermissions(...)` |
| Posted notifications | `shadowOf(notificationManager).allNotifications` |
| Connectivity changes | `ShadowConnectivityManager`, `ShadowNetworkCapabilities` |
| Sensor events | `ShadowSensorManager` |
| Alarms | `ShadowAlarmManager` |
| Started activities/intents (share, open link) | `shadowOf(activity).nextStartedActivity` |
| Toasts | `ShadowToast` |

## Limits (move the scenario to a journey if it depends on these)
- No real system UI (permission dialogs, notification shade, launcher, other apps).
- Rendering and timing differ from real devices.
- Process death and real background restrictions are not simulated faithfully.
