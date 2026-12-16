# Instrumented tests with Espresso (level C)

## Setup
```kotlin
android {
    defaultConfig {
        testInstrumentationRunner = "com.example.app.HiltTestRunner"   // see hilt-testing.md
        testInstrumentationRunnerArguments["clearPackageData"] = "true"
    }
    testOptions {
        animationsDisabled = true
        execution = "ANDROIDX_TEST_ORCHESTRATOR"
    }
}
dependencies {
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.ext.junit.ktx)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(libs.androidx.test.espresso.contrib)    // RecyclerViewActions etc.
    androidTestImplementation(libs.androidx.test.espresso.intents)    // verify/stub outgoing intents
    androidTestImplementation(libs.androidx.test.uiautomator)
    androidTestUtil(libs.androidx.test.orchestrator)
}
```
- The **orchestrator** runs each test in its own instrumentation
  instance; with `clearPackageData` the app's data is wiped between
  tests -> independent scenarios.
- `animationsDisabled = true` removes a major source of flakiness.

## Espresso essentials for drivers
```kotlin
onView(withId(R.id.btn_cart_apply_discount)).perform(click())
onView(withId(R.id.tv_cart_total)).check(matches(withText(expected)))
onView(withId(R.id.rv_cart_items))
    .perform(RecyclerViewActions.actionOnItemAtPosition<RecyclerView.ViewHolder>(0, click()))
onView(withText(R.string.cart_discount_invalid)).check(matches(isDisplayed()))
```
- Prefer `withId`; combine matchers (`allOf(withId(...), isDisplayed())`)
  when ids repeat (lists, includes).
- `replaceText` over `typeText` (faster, keyboard-independent) unless
  typing behaviour is under test; `closeSoftKeyboard()` before clicks
  hidden by the keyboard.
- Snackbars/toasts: assert snackbar text via `withText` +
  `isDisplayed()`; toasts are unreliable to assert - prefer snackbars.

## Synchronisation
- Espresso waits for the main thread and AsyncTask-like work only.
  Background coroutines, OkHttp calls and WorkManager need help:
  - inject dispatchers that Espresso knows about, or
  - register `IdlingResource`s (e.g. `CountingIdlingResource` around
    long operations, an OkHttp idling resource for network calls), or
  - use bounded condition waits in the driver (poll for a view state
    with a timeout) as a last resort.
- Unregister idling resources in `@After`.

## Intents
- `Intents.init()` / `Intents.release()` around tests that verify an
  outgoing intent (share, open link) without leaving the app:
  `intended(hasAction(Intent.ACTION_SEND))`; stub results with `intending(...)`.

## Process death and lifecycle
- `ActivityScenario.recreate()` for configuration changes.
- Process-death journeys: put the app in the background with UI Automator
  (`pressHome()`), kill it via shell (`am kill <package>`), relaunch, and
  verify restored state.
