---
name: dependency-injection
description: Dependency injection for Kotlin/Android - designing classes for injection, wiring pure Kotlin modules (javax.inject constructor injection and manual composition roots), and Hilt on Android (setup, components and scopes, @Binds/@Provides modules, qualifiers, multibindings, assisted injection, entry points, multi-module port/adapter wiring, and test replacement). Use when creating or changing injectable classes, Hilt modules or bindings, wiring ports to adapters, fixing Hilt/Dagger errors, or assembling objects by hand in JVM tests.
---

# Dependency injection (pure Kotlin + Hilt)

How objects get their dependencies. Two contexts:
1. **Pure Kotlin code** (domain, application, JVM test assemblies): plain
   constructor injection, no Android, wired by Hilt in the app or by hand
   in tests.
2. **Android code**: Hilt builds the graph, binds ports to adapters, and
   injects framework classes.

Architecture layering and testing technique are covered by other skills;
this skill covers only how dependencies are declared, bound and supplied.

---

## 1. Principles

1. **Constructor injection by default.** A class declares everything it
   needs as constructor parameters. Field injection only in classes the
   framework instantiates (Activity, Fragment, Service, BroadcastReceiver).
2. **Depend on abstractions at boundaries.** Use cases depend on ports
   (`OrderRepository`, `Clock`), not on Room, Retrofit or Android classes.
3. **One composition root per runtime.** Hilt is the composition root of
   the app; a test or JVM assembly has its own hand-written root. Nothing
   else creates long-lived collaborators.
4. **No service locator.** Classes never fetch dependencies from a global
   container, an `object` registry or `EntryPointAccessors` (except at
   documented framework edges, section 6.6).
5. **Lifetimes are explicit.** Unscoped by default; scope a binding only
   when it must be shared or is expensive to create.
6. **The graph is checked at compile time.** Fix Dagger errors at their
   root cause (missing binding, wrong component), never by adding
   nullable dependencies or lazy lookups.

---

## 2. Designing classes for injection (any Kotlin code)

```kotlin
class ApplyDiscountUseCase @Inject constructor(
    private val orders: OrderRepository,
    private val discounts: DiscountCatalog,
    private val clock: Clock,
    private val events: DomainEventPublisher,
) {
    suspend operator fun invoke(orderId: OrderId, code: DiscountCode): ApplyDiscountResult { ... }
}
```
Rules:
- All collaborators as `private val` constructor parameters; no
  `lateinit` dependencies, no setters for collaborators.
- No hidden dependencies: no `System.currentTimeMillis()`, no
  `Dispatchers.IO` literals, no singletons accessed statically. Inject a
  `Clock`, a dispatcher, an ID generator.
- Stateful `object` singletons are forbidden for collaborators; use a
  scoped binding instead. Stateless `object`s for pure functions are fine.
- Runtime values (an id the user picked) are **method parameters**, not
  constructor parameters. If a collaborator truly needs a runtime value at
  construction, use assisted injection (section 6.5) or a factory.
- Too many constructor parameters (> ~5) signals a class with too many
  responsibilities; split it rather than grouping dependencies into bags.
- **Never inject** entities, aggregates, value objects or DTOs. They are
  created by factories and use cases, not by the DI container.

---

## 3. Pure Kotlin modules

### 3.1 Annotations without Android
Pure Kotlin/JVM Gradle modules (domain, application) must not depend on
Hilt or Android. They may use the standard JSR-330 annotations:

```kotlin
// :application/build.gradle.kts
dependencies {
    implementation(libs.javax.inject)   // javax.inject:javax.inject:1
}
```
- `@Inject constructor` on use cases, application services and domain
  services lets Hilt construct them **without any Hilt module**.
- `@Singleton` (javax.inject) may be used on a pure class only if it must
  be a single shared instance; Hilt maps it to `SingletonComponent`.
  Prefer leaving pure classes unscoped.
- `javax.inject.Provider<T>` for creating several instances on demand.
- Do not use `@Named` strings across modules; define qualifier
  annotations (section 6.3) in the module that owns the abstraction.
- Domain models stay annotation-free.

Keeping `@Inject` out of the domain entirely is also valid: then the app
binds those classes with `@Provides`. Pick one convention per project.

### 3.2 Ports live with their consumers
- Interfaces (`OrderRepository`, `MotionSensor`, `OrderSyncScheduler`)
  are declared in the domain/application module that uses them.
- Implementations live in adapter modules (`:data`, `:device`) and are
  bound to the interface there (section 7).

### 3.3 Manual composition root (JVM tests, acceptance tests, tools)
Wherever Hilt does not run - unit tests, Cucumber-JVM worlds, JVM
tools - assemble the graph by hand with the same constructors:

```kotlin
class CheckoutAssembly(
    val clock: FixedClock = FixedClock(Instant.parse("2026-01-15T10:00:00Z")),
    val orders: FakeOrderRepository = FakeOrderRepository(),
    val discounts: FakeDiscountCatalog = FakeDiscountCatalog(),
    val events: RecordingEventPublisher = RecordingEventPublisher(),
) {
    val applyDiscount by lazy { ApplyDiscountUseCase(orders, discounts, clock, events) }
    val placeOrder by lazy { PlaceOrderUseCase(orders, clock, events) }
}
```
Rules:
- Same constructors as production; only the port implementations differ
  (fakes instead of adapters).
- One assembly per test context (per test class or per scenario);
  never shared mutable state between tests.
- Defaults for everything, overridable per test
  (`CheckoutAssembly(clock = FixedClock(later))`).
- `by lazy` keeps construction order irrelevant and cheap.
- No DI framework in pure unit tests. If manual wiring becomes painful,
  that is design feedback (too many dependencies), not a reason to add
  a container.

---

## 4. Hilt setup

```kotlin
// root build.gradle.kts
plugins {
    alias(libs.plugins.hilt) apply false          // com.google.dagger.hilt.android
    alias(libs.plugins.ksp) apply false
}

// any Android module that declares Hilt modules or entry points
plugins {
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}
dependencies {
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)                        // com.google.dagger:hilt-compiler
}
```
- KSP, not kapt. The Hilt Gradle plugin must be applied to the `:app`
  module (where the graph is aggregated) and to Android library modules
  that contain Hilt code.
- Optional integrations as needed: `androidx.hilt:hilt-navigation-fragment`
  (nav-graph-scoped ViewModels), `androidx.hilt:hilt-work` +
  `ksp(androidx.hilt:hilt-compiler)` (workers).

Entry points of the app:
```kotlin
@HiltAndroidApp
class App : Application()

@AndroidEntryPoint
class MainActivity : AppCompatActivity()

@AndroidEntryPoint
class CartFragment : Fragment(R.layout.fragment_cart) {
    private val viewModel: CartViewModel by viewModels()
}

@HiltViewModel
class CartViewModel @Inject constructor(
    private val applyDiscount: ApplyDiscountUseCase,
    private val savedState: SavedStateHandle,
) : ViewModel()
```
- A Fragment annotated `@AndroidEntryPoint` requires its host Activity
  to be annotated too.
- ViewModels are obtained with `by viewModels()`, `by activityViewModels()`
  or `by hiltNavGraphViewModels(R.id.graph)`; never constructed directly.

---

## 5. Components and scopes

| Component | Scope annotation | Lives as long as | Typical bindings |
|---|---|---|---|
| `SingletonComponent` | `@Singleton` | Application | Database, OkHttp/Retrofit, repositories with caches, app `CoroutineScope`, WorkManager |
| `ActivityRetainedComponent` | `@ActivityRetainedScoped` | Activity across config changes | State shared by an Activity's ViewModels |
| `ViewModelComponent` | `@ViewModelScoped` | One ViewModel | Objects shared by several dependencies of one ViewModel |
| `ActivityComponent` | `@ActivityScoped` | Activity instance | Activity-bound helpers (rare) |
| `FragmentComponent` | `@FragmentScoped` | Fragment instance | Fragment-bound helpers (rare) |
| `ViewComponent` | `@ViewScoped` | View | Rare |
| `ServiceComponent` | `@ServiceScoped` | Service | Service-bound helpers |

Rules:
- **Unscoped by default.** Hilt creates a new instance per injection.
  Scope only when the instance holds shared state, is expensive, or must
  be a single source of truth.
- A binding can only depend on bindings from its own component or a
  parent (Singleton is the root). Never inject Activity/Fragment/View
  objects into longer-lived ones.
- Never hold a `Context` other than `@ApplicationContext` in a
  singleton. `@ActivityContext` only in Activity/Fragment/View components.
- Use cases and mappers are usually unscoped (cheap, stateless).

---

## 6. Modules and bindings

### 6.1 `@Binds` for interface -> implementation
```kotlin
@Module
@InstallIn(SingletonComponent::class)
abstract class OrderDataModule {
    @Binds @Singleton
    abstract fun orderRepository(impl: RoomOrderRepository): OrderRepository

    @Binds
    abstract fun discountCatalog(impl: RemoteDiscountCatalog): DiscountCatalog
}
```
- Preferred for binding ports to adapters: no method body, less
  generated code. The implementation needs an `@Inject constructor`.
- Scope goes on the `@Binds` method (or the implementation class), not both.

### 6.2 `@Provides` for things you cannot annotate
```kotlin
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "app.db").build()

    @Provides
    fun orderDao(db: AppDatabase): OrderDao = db.orderDao()
}
```
- For third-party types, builders, and values from configuration.
- `@Provides` modules are Kotlin `object`s; `@Binds` modules are
  `abstract class` or `interface`. Do not mix both kinds in one module
  unless using a `companion object` for the provides.
- Modules contain wiring only: no logic, no I/O beyond construction.

### 6.3 Qualifiers
```kotlin
@Qualifier @Retention(AnnotationRetention.BINARY) annotation class IoDispatcher
@Qualifier @Retention(AnnotationRetention.BINARY) annotation class DefaultDispatcher
@Qualifier @Retention(AnnotationRetention.BINARY) annotation class ApplicationScope

@Module
@InstallIn(SingletonComponent::class)
object CoroutinesModule {
    @Provides @IoDispatcher fun io(): CoroutineDispatcher = Dispatchers.IO
    @Provides @DefaultDispatcher fun default(): CoroutineDispatcher = Dispatchers.Default

    @Provides @Singleton @ApplicationScope
    fun appScope(@DefaultDispatcher d: CoroutineDispatcher): CoroutineScope =
        CoroutineScope(SupervisorJob() + d)

    @Provides fun clock(): Clock = Clock.systemUTC()
}
```
- Custom qualifier annotations instead of `@Named("...")` strings.
- Qualifiers for dispatchers, scopes, base URLs, and any type bound more
  than once. Pure modules may declare qualifiers with `javax.inject.Qualifier`.

### 6.4 Multibindings
```kotlin
@Module
@InstallIn(SingletonComponent::class)
abstract class InterceptorsModule {
    @Binds @IntoSet abstract fun auth(impl: AuthInterceptor): Interceptor
    @Binds @IntoSet abstract fun locale(impl: LocaleInterceptor): Interceptor
}

// consumer
class HttpClientFactory @Inject constructor(private val interceptors: Set<@JvmSuppressWildcards Interceptor>)
```
- `@IntoSet` / `@ElementsIntoSet` for plugin-like lists (interceptors,
  app initializers, event handlers); `@IntoMap` with a key for lookups.
- In Kotlin, consume as `Set<@JvmSuppressWildcards T>` /
  `Map<K, @JvmSuppressWildcards V>`.
- Declare an empty set with `@Multibinds` when contributions are optional.

### 6.5 Assisted injection (runtime values)
```kotlin
class OrderExporter @AssistedInject constructor(
    @Assisted private val orderId: OrderId,
    private val orders: OrderRepository,
) { ... }

@AssistedFactory
interface OrderExporterFactory {
    fun create(orderId: OrderId): OrderExporter
}
```
- Inject the factory, call `create(...)` with the runtime value.
- Workers use `@HiltWorker` with `@AssistedInject` and `@Assisted`
  `Context`/`WorkerParameters`; the `Application` provides
  `Configuration.Provider` with `HiltWorkerFactory`.
- ViewModels normally read runtime arguments from `SavedStateHandle`
  instead of assisted injection.

### 6.6 Lazy, Provider, entry points
- `dagger.Lazy<T>` to defer expensive creation; `Provider<T>` for a new
  instance per call or to break legitimate cycles. A cycle usually
  indicates a design problem; fix the design first.
- `@EntryPoint` + `EntryPointAccessors.fromApplication(...)` only for
  classes Hilt cannot inject (ContentProvider, third-party callbacks,
  legacy code). Never in normal app classes.

---

## 7. Multi-module wiring (ports and adapters)

| Gradle module | Contains | DI content |
|---|---|---|
| `:domain` (pure Kotlin) | Model, domain services, ports | none, or `@Inject` on domain services |
| `:application` (pure Kotlin) | Use cases, application ports | `@Inject constructor` (javax.inject), qualifier declarations |
| `:data` (Android library) | Room, Retrofit, repository adapters | `@Inject` adapters + Hilt modules binding them to ports; DB/network providers |
| `:device` (Android library) | Sensors, schedulers, platform adapters | `@Inject` adapters + Hilt modules binding them to ports |
| `:feature-*` / `:app` | Fragments, ViewModels | `@AndroidEntryPoint`, `@HiltViewModel` |
| `:app` | Application class | `@HiltAndroidApp`, app-wide modules (dispatchers, clock, scopes, config) |

Rules:
- **The adapter module owns the binding** of its implementation to the
  port. Consumers never know which implementation they get.
- Pure modules never depend on Hilt, Dagger Android artifacts or `:data`.
- `:app` depends on all adapter modules so Hilt can aggregate their
  modules; feature modules depend only on the modules whose types they use.
- One Hilt module per adapter area (`OrderDataModule`, `NetworkModule`,
  `DatabaseModule`, `SensorModule`), named after what it wires.
- Build-type or flavor variants (e.g. a fake backend for demos) are
  provided by a different module in a source set, not by `if` in modules.

---

## 8. Testing

### 8.1 Unit tests: no Hilt
Construct classes directly with fakes (or use a manual assembly,
section 3.3). Hilt in unit tests is never needed for pure classes.

### 8.2 Hilt tests (Robolectric or instrumented)
```kotlin
@HiltAndroidTest
@Config(application = HiltTestApplication::class)       // Robolectric
@RunWith(AndroidJUnit4::class)
class CartFragmentTest {

    @get:Rule val hiltRule = HiltAndroidRule(this)

    @Inject lateinit var orders: FakeOrderRepository      // the fake installed below

    @Before fun setUp() = hiltRule.inject()
}
```
- Instrumented tests use a custom runner that creates `HiltTestApplication`.
- Dependencies: `hilt-android-testing` + `kspTest`/`kspAndroidTest(hilt.compiler)`.
- Fragments in Hilt tests need a Hilt-enabled host activity (a debug
  `@AndroidEntryPoint` test activity) instead of plain `launchFragmentInContainer`.

### 8.3 Replacing bindings
Replace for **all** tests in a source set:
```kotlin
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [OrderDataModule::class])
abstract class FakeOrderDataModule {
    @Binds @Singleton abstract fun orderRepository(fake: FakeOrderRepository): OrderRepository
}
```
Replace for **one** test class:
```kotlin
@UninstallModules(OrderDataModule::class)
@HiltAndroidTest
class SomeTest {
    @BindValue @JvmField val orders: OrderRepository = FakeOrderRepository()
}
```
- Prefer `@TestInstallIn` (shared, faster builds); `@UninstallModules`
  creates a separate component per test class.
- Keep bindings granular (one module per adapter area) so tests can
  replace exactly what they need.

---

## 9. Troubleshooting common Hilt/Dagger errors

| Error | Usual cause | Fix |
|---|---|---|
| `[Dagger/MissingBinding] X cannot be provided` | No `@Inject` constructor, `@Binds` or `@Provides` for X (or qualifier mismatch) | Add the binding in the module that owns the implementation; check qualifiers |
| `... is bound multiple times` | Two modules bind the same type/qualifier | Remove one or add a qualifier |
| `scoped with @X may not reference bindings with different scopes` | Binding installed in a component whose scope does not match | Install in the component matching the scope |
| `Hilt Activity must be attached to an @AndroidEntryPoint Application` / Fragment errors | Missing `@HiltAndroidApp` or host Activity not `@AndroidEntryPoint` | Annotate the Application / host Activity |
| `Dependency cycle` | Two classes need each other | Redesign; `Provider<T>` only if the cycle is legitimate |
| Generated code not found after adding Hilt to a module | Plugin/KSP not applied in that module | Apply Hilt plugin + `ksp(hilt.compiler)` there |

---

## 10. Checklist

- [ ] Constructor injection; field injection only in framework classes.
- [ ] No hidden dependencies (time, dispatchers, statics) - all injected.
- [ ] Domain models, DTOs and entities are never injected.
- [ ] Pure modules use only `javax.inject` (or nothing); no Hilt/Android.
- [ ] Ports bound to adapters with `@Binds` in the adapter's module.
- [ ] Bindings unscoped unless sharing/cost justifies a scope; scopes match components.
- [ ] Custom qualifiers instead of `@Named` strings.
- [ ] No service locator / `EntryPointAccessors` in normal classes.
- [ ] Unit tests wire by hand; Hilt tests replace modules via `@TestInstallIn` / `@UninstallModules`.
- [ ] Modules contain wiring only.

## 11. Anti-patterns

- Injecting `Context` (non-application) into singletons.
- `@Singleton` on everything "to be safe".
- God modules wiring unrelated areas in one file.
- `lateinit var` collaborators set after construction in non-framework classes.
- Passing the Hilt component, `Application` or a container object around to fetch dependencies.
- Using Hilt inside pure unit tests.
- Conditional logic in modules to pick implementations per build (use source sets / test modules).
- Breaking cycles with `Provider`/`Lazy` instead of fixing the design.
