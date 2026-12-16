# Hilt test configuration (Robolectric and instrumentation)

## Dependencies
```kotlin
testImplementation(libs.hilt.android.testing);        kspTest(libs.hilt.compiler)          // Robolectric
androidTestImplementation(libs.hilt.android.testing); kspAndroidTest(libs.hilt.compiler)   // device
```

## Application for tests
- **Robolectric**: `@Config(application = HiltTestApplication::class)`
  or `robolectric.properties`.
- **Instrumentation**: custom runner, set as `testInstrumentationRunner`:
```kotlin
class HiltTestRunner : AndroidJUnitRunner() {
    override fun newApplication(cl: ClassLoader?, className: String?, context: Context?): Application =
        super.newApplication(cl, HiltTestApplication::class.java.name, context)
}
```
- If the app's Application extends a base class needed at runtime, use
  `@CustomTestApplication(BaseApp::class)`.

## Test class structure (both runners)
```kotlin
@HiltAndroidTest
class XxxTest(scenario: ScenarioConfig) : GreenCoffeeTest(scenario) {
    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val activityRule = ActivityScenarioRule(HostActivity::class.java)
    @Inject lateinit var server: MockWebServer
    @Before fun setUp() = hiltRule.inject()
}
```
`HiltAndroidRule` must run before any rule that launches an activity.

## Two reasons to replace a binding
1. **Modules provided from outside the feature** (core networking,
   database engine configuration, clock, other features' services,
   app-level configuration): replace with test configuration or fakes
   so the feature runs isolated and deterministic.
2. **Real implementations that reach the outside world** (remote
   backend, hardware, OS services without a usable shadow): replace with
   test SDK variants or fakes.

Never replace the feature's own repositories, use cases or ViewModels
in feature tests.

## Replacing bindings
```kotlin
// For every test in the source set
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [CoreNetworkModule::class])
object TestNetworkModule { /* MockWebServer-based base URL, test OkHttp client */ }

// For one test class only
@UninstallModules(LocationModule::class)
@HiltAndroidTest
class SomeTest {
    @BindValue @JvmField val location: LocationProvider = FakeLocationProvider()
}
```
- Prefer `@TestInstallIn` (shared, faster builds); `@UninstallModules` +
  `@BindValue` for one-off replacements.
- Test modules live in the test source set of the module running the
  tests: featureTest `src/test` (Robolectric) or app `src/androidTest`
  (journeys), or a shared test library.
- Production modules must be granular so edges can be replaced alone;
  request splits from the module owners when they are not.

## Hosting screens
- Feature tests: a debug-only `@AndroidEntryPoint HiltTestActivity` in
  the featureTest module (`src/debug`, with its manifest entry) that
  shows the feature's start screen or navigation graph.
- Journeys: the app's real launcher activity.

## WorkManager with Hilt
Inject `HiltWorkerFactory` into the test and initialise
`WorkManagerTestInitHelper` with it and a `SynchronousExecutor`; disable
the app's own WorkManager initialisation for tests as the production
setup requires.
