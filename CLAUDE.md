# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

Use `./gradlew` (Git Bash) or `gradlew.bat`. Kotlin compiles in-process and the Gradle daemon is turned off (`gradle.properties`), so builds start cold.

| Purpose | Command |
|---|---|
| Build debug APK | `./gradlew app:assembleDebug` |
| All unit tests (excludes featureTest modules) | `./gradlew unitTests` |
| All feature/acceptance tests (Robolectric) | `./gradlew featureTests` |
| Unit tests, pure-Kotlin module | `./gradlew :features:plantCare:application:test` |
| Unit tests, Android module | `./gradlew :features:plantCare:ui:testDebugUnitTest` |
| Single test class/method | append `--tests "com.alon.plantpulse.plantcare.application.usecase.DiagnosePlantLightUseCaseTest"` (or `...Test.methodName`) |
| Feature tests, one feature | `./gradlew :features:plantCare:featureTest:testDebugUnitTest` |
| E2E journeys (needs device/emulator) | `./gradlew app:connectedDebugAndroidTest` |

`unitTests` and `featureTests` are custom aggregate tasks in the root `build.gradle.kts`. CI (`.github/workflows/build_and_test.yaml`) runs both on every push. On `master` it also runs the app's instrumentation journeys in Firebase Test Lab.

## Architecture

This is a multi-module app built with Clean Architecture. Each feature lives under `features/<feature>/` (`userGarden`, `plantCare`, `home`, plus shared `common`) and is split into layer modules:

- **domain** (pure Kotlin `java-library`): entities and business rules.
- **application** (pure Kotlin): use cases (`usecase/`), the collaborator interfaces they depend on (`interfaces/`) and DTOs (`model/`). It `api`-exports `:features:common:application`, which holds `Result`, `Option` and the dispatcher qualifiers (`@IoDispatcher`, `@MainDispatcher`, `@DefaultDispatcher`).
- **api** (pure Kotlin): the contract one feature exposes to other features, such as `PlantCareDataProvider` and `PlantCareStatsDataProvider`. Features never depend on each other's internals, only on `api` modules. The provider of the data implements the interface in its `data` module (for example, `userGarden/data/impl/PlantCareDataProviderImpl`), and the consumer's application layer uses it.
- **data** (Android): Room entities and DAOs, Retrofit, and implementations of application interfaces. Room entities and network DTOs are mapped to domain models before they reach inner layers.
- **device** (Android): hardware integrations such as the light sensor (`SensorManager`) and WorkManager notifications.
- **ui** (Android): MVVM with Fragments under `controller/`, ViewModels under `viewmodel/` exposing `LiveData`, and UI state under `model/`. It uses data binding, Hilt (`@AndroidEntryPoint`), Material 3 and a per-feature navigation graph (for example, `R.navigation.plant_care_nav_graph`). It `api`-exports `:features:common:ui`, which includes `HiltTestActivity` and `launchFragmentInHiltContainer` for tests.
- **di** (Android): Hilt modules that bind application interfaces to data/device implementations. It `api`-exports every layer of the feature. `app` depends only on each feature's `di` module, plus `home:ui`.
- **featureTest** (Android library, tests only in `src/test`): acceptance tests for the feature (see below).

The **`app`** module is the composition root:
- `db/AppDatabase.kt` is the single Room database. It aggregates the entities and DAOs of every feature, and `di/AppDataModule.kt` provides the DAOs. **A new entity or DAO in any feature's data module must be registered here.** It must also go in the test databases: `app/src/androidTest/.../util/TestDatabase.kt` with `di/TestAppModule.kt`, and the feature's own `featureTest` test database (for example, `PlantCareTestDatabase`).
- Navigator interfaces declared by feature UI modules (`AppHomeNavigator`, the user-garden navigator) are implemented in `app` (`*NavigatorImpl.kt`, `di/AppNavigationModule.kt`), which connects them to `app_nav_graph`.
- It also provides the coroutine dispatchers and the application scope (`DispatcherModule`, `CoroutineScopesModule`).

## Testing

The project is developed with Gherkin-driven TDD using the GreenCoffee library.

- **Unit tests** live in each module's `src/test`. Pure Kotlin modules use JUnit 5. Android modules use Robolectric (`AndroidJUnit4`, `@LooperMode(PAUSED)`) and add `InstantTaskExecutorRule` for ViewModel and controller tests. Tests use MockK, Truth, Turbine and kotlinx-coroutines-test. Most test names describe the outcome first, such as `doNotPerformSearch_WhenSearchQueryIsEmpty()`, and newer tests also use `whenX_WithY_ShouldZ()`.
- **Feature tests** (`features/<f>/featureTest/src/test`): `.feature` files live in `src/test/resources/feature/`, with one package per feature file (for example, `lightmeter`, `plantwateringreminder`). Each scenario tag maps to a `<Tag>Steps` class, which extends `GreenCoffeeSteps`, and a `<Tag>Runner` class. The runner uses `ParameterizedRobolectricTestRunner`, `@HiltAndroidTest` and `@Config(application = HiltTestApplication::class)`. It filters scenarios with `GreenCoffeeConfig().withFeatureFromAssets("feature/x.feature").withTags("@tag")`. `@UninstallModules` replaces production Hilt modules such as `PlantCareAppModule` with the test module (`di/TestFeatureProvider`). That module supplies mocked cross-feature providers and `SensorManager`, an in-memory Room test database, a synchronous WorkManager and Main dispatchers.
- **E2E journeys** (`app/src/androidTest`): GreenCoffee journeys run on a device through `CustomAndroidTestRunner`, which uses the Hilt test app. Feature files are in `app/src/androidTest/assets/feature/`, and `di/TestAppModule` swaps in a test database, a test `SensorManager` and a test WorkManager.
- With a Material 3 `SearchBar` under Robolectric, call `Shadows.shadowOf(Looper.getMainLooper()).idle()` after clicking. Find the input with `resources.getIdentifier("open_search_view_edit_text", "id", packageName)`.
