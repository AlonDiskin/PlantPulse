# Hermetic feature tests (Green Coffee + Robolectric)

Goal: run a feature's scenarios locally against the **real feature
code**, with only the outside world replaced by test SDK doubles.

## Module setup (`:features:<feature>:featureTest`)
An Android library module that depends on the feature's modules and
hosts the tests in `src/test`:

```kotlin
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.example.app.features.checkout.featuretest"
    compileSdk = 36
    defaultConfig { minSdk = 26 }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all { it.systemProperty("robolectric.logging", "stdout") }
    }
}

dependencies {
    testImplementation(project(":features:checkout:ui"))
    testImplementation(project(":features:checkout:data"))
    testImplementation(project(":features:checkout:device"))
    testImplementation(project(":features:checkout:application"))
    testImplementation(project(":features:checkout:domain"))

    testImplementation(libs.green.coffee)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core.ktx)
    testImplementation(libs.androidx.test.ext.junit.ktx)
    testImplementation(libs.androidx.test.espresso.core)
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.compiler)
    testImplementation(libs.room.testing)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.truth)
}
```
Adjust to the project's convention plugins and catalog names.

## Test class
```kotlin
/** Runs the checkout feature's scenarios hermetically on Robolectric. */
@HiltAndroidTest
@Config(application = HiltTestApplication::class, sdk = [34])
@RunWith(ParameterizedRobolectricTestRunner::class)
class CheckoutFeatureTest(scenario: ScenarioConfig) : GreenCoffeeTest(scenario) {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val activityRule = ActivityScenarioRule(HiltTestActivity::class.java)

    @Inject lateinit var server: MockWebServer
    @Inject lateinit var clock: FixedClock

    @Before fun setUp() = hiltRule.inject()

    @Test fun test() = start(CheckoutSteps(CheckoutUiDriver(server, clock)))

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun scenarios(): Iterable<ScenarioConfig> =
            GreenCoffeeConfig().withFeatureFromAssets("assets/features/checkout.feature").scenarios()
    }
}
```
- Robolectric needs its own parameterized runner
  (`ParameterizedRobolectricTestRunner`) instead of JUnit's `Parameterized`.
- Use the project's established template for runner, activity rule
  and asset path once it works; keep it identical across features.
- `HiltTestActivity`: a debug-only `@AndroidEntryPoint` activity in the
  featureTest module (`src/debug`) hosting the feature's start screen or
  navigation graph.

## Edge replacements (Hilt test modules, `src/test`)

```kotlin
/** Replaces the feature's database with an in-memory Room database per test. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [CheckoutDatabaseModule::class])
object InMemoryCheckoutDatabaseModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): CheckoutDatabase =
        Room.inMemoryDatabaseBuilder(context, CheckoutDatabase::class.java)
            .allowMainThreadQueries()
            .build()

    @Provides fun orderDao(db: CheckoutDatabase): OrderDao = db.orderDao()
}

/** Points the feature's Retrofit client at a MockWebServer. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [CheckoutApiConfigModule::class])
object MockServerModule {
    @Provides @Singleton fun server(): MockWebServer = MockWebServer().apply { start() }
    @Provides @CheckoutBaseUrl fun baseUrl(server: MockWebServer): String = server.url("/").toString()
}

/** Fixed, controllable time for scenarios. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [CoreTimeModule::class])
object FixedTimeModule {
    @Provides @Singleton fun fixedClock(): FixedClock = FixedClock(Instant.parse("2026-01-15T10:00:00Z"))
    @Provides fun clock(fixed: FixedClock): Clock = fixed
}
```
- Replace only modules that provide edges or come from outside the
  feature. The feature's repository/use-case bindings stay real.
- Production modules must separate "engine/config" bindings (database
  builder, base URL, clock, WorkManager config) from feature bindings so
  tests can replace the former only. Request splits if needed.
- Shut down `MockWebServer` after each test (rule or `@After`).

## WorkManager
```kotlin
@Before fun initWorkManager() {
    WorkManagerTestInitHelper.initializeTestWorkManager(
        context,
        Configuration.Builder().setWorkerFactory(workerFactory).setExecutor(SynchronousExecutor()).build(),
    )
}
```
Steps advance work deterministically with `TestDriver`
(`setInitialDelayMet`, `setAllConstraintsMet`, `setPeriodDelayMet`) and
assert results through the database, MockWebServer or notifications.

## OS services and hardware with Robolectric shadows
- Permissions: `shadowOf(application).grantPermissions(...)` /
  `denyPermissions(...)`.
- Notifications: `shadowOf(notificationManager).allNotifications`.
- Connectivity: `ShadowConnectivityManager` / `ShadowNetworkCapabilities`.
- Sensors: `ShadowSensorManager` to register sensors and push events; if
  the adapter cannot be driven through shadows, replace the device
  port binding with a fake for that test (document why).
- Location: shadow `LocationManager`, or a fake location-port binding.

## Observing outcomes
Prefer what the user sees (views). When not visible, assert at the
edges: `server.takeRequest()` (method, path, body), DAO queries on the
in-memory database, `WorkManager.getWorkInfos...`, shadow notifications.
