# Test types, boundaries and drivers

## What is real, what is replaced

| Element | Hermetic feature test (Robolectric) | E2E journey (device) |
|---|---|---|
| Feature screens, ViewModels, use cases, domain | Real | Real |
| Feature repositories, Room DAOs, Retrofit services, mappers | Real | Real |
| Room database engine | `Room.inMemoryDatabaseBuilder` via a Hilt test module | Real on-device database, wiped per test (orchestrator `clearPackageData`) or in-memory via test module |
| WorkManager | `WorkManagerTestInitHelper` + `TestDriver` (synchronous) | `WorkManagerTestInitHelper` when timing must be controlled; real when the journey verifies real scheduling |
| Remote backend | MockWebServer (base URL replaced) | MockWebServer on the device, or a fake backend binding |
| OS services: notifications, permissions, connectivity, alarms | Robolectric shadows | Real system (driven with UI Automator) |
| Hardware: sensors, location, Bluetooth | Robolectric shadows, or a fake of the device port when no shadow fits | Fake device-port binding, or emulator controls (e.g. emulator location) |
| Time | Fixed/controllable clock binding | Fixed clock binding when the journey depends on time |
| Modules from outside the feature (core, other features, app-level services) | Hilt test modules with fakes or test configuration | Usually real; replaced only if they reach external systems |

Rule: if the feature owns it, it is real. If it is the outside world or
belongs to another feature, replace it - with the official test variant
when one exists.

## Drivers
Step definitions call a **driver** with domain-language operations:

```kotlin
/** Drives the checkout feature through its screens, in domain language. */
class CheckoutUiDriver(
    private val server: MockWebServer,
    private val clock: FixedClock,
) {
    fun givenCartWorth(amount: Money) { /* enqueue backend responses / seed DB */ }
    fun applyDiscountCode(code: String) {
        onView(withId(R.id.et_cart_discount)).perform(replaceText(code), closeSoftKeyboard())
        onView(withId(R.id.btn_cart_apply_discount)).perform(click())
    }
    fun assertOrderTotal(amount: Money) {
        onView(withId(R.id.tv_cart_total)).check(matches(withText(amount.formatted())))
    }
}
```
- **Given** arranges state at the edges: enqueue MockWebServer
  responses, seed the in-memory database through the real DAO or
  repository, set the clock, grant permissions via shadows/UI Automator.
  Avoid clicking through setup screens.
- **When** performs the user action through the screen (or, for rules
  with no UI, through an injected application service).
- **Then** observes through the screen (view state) and, when the
  outcome is not visible, through the edges: the request MockWebServer
  received, the row in the database, the work enqueued, the posted
  notification (shadow or UI Automator).
- Espresso code in drivers works under Robolectric and on devices, so
  one driver serves both runners. UI Automator code is device-only:
  keep it in a separate device driver used only by journeys.

## Where test code lives

| Code | Location |
|---|---|
| Feature files of a feature | One place, e.g. `features/<feature>/featureTest/src/test/assets/features/` (exposed to androidTest as assets if journeys use them) |
| Hermetic feature tests (Green Coffee test classes, steps, drivers, Hilt test modules, test host activity) | `:features:<feature>:featureTest` (Android library; `src/test`, `src/debug` for the test host) |
| Journey tests (Green Coffee test classes, steps, device drivers, Hilt runner, test modules) | `:app/src/androidTest` |
| Steps/drivers shared by both | A shared test library module consumed by both, or the feature's featureTest module exposed as a test library |
