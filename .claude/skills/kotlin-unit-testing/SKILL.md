---
name: kotlin-unit-testing
description: Writing Kotlin unit tests with JUnit 5 (or JUnit 4), Truth, MockK, kotlinx-coroutines-test and Turbine, using fakes, BDD-style naming and Given-When-Then structure. Use when writing, fixing, reviewing or refactoring unit tests for domain models, use cases, adapters or ViewModels in Kotlin/Android JVM tests.
---

# Kotlin unit testing

How to write unit tests in this stack. This skill covers test code only:
tools, structure, naming, test doubles and patterns. The test-first
process (TDD), acceptance tests (BDD/Gherkin) and architecture rules
are covered by other skills.

**Stack:** JUnit 5 (default) or JUnit 4 - Truth - MockK -
kotlinx-coroutines-test - Turbine. Do not introduce other assertion or
test frameworks (no Kotest, no AssertJ, no Hamcrest, no Mockito).

---

## 1. Principles

1. **Test behaviour, not implementation.** Assert on observable outcomes
   (returned values, state, emitted events, calls to ports that ARE the
   behaviour), never on private details or call order that does not matter.
2. **One behaviour per test.** One reason to fail. Several assertions are
   fine if they describe the same outcome.
3. **Readable as a specification.** Name and structure tell the story
   without reading the production code.
4. **Fast, isolated, deterministic.** No network, disk, real time, real
   threads, `Thread.sleep`, randomness or shared mutable state.
5. **Real objects first, fakes second, mocks last** (section 5).
6. **No logic in tests.** No `if`, loops or calculations that duplicate
   production logic. Expected values are literals.

---

## 2. Framework choice: JUnit 5 or JUnit 4

- Use what the module already uses; never mix both in one module.
- **Pure Kotlin/JVM modules** (domain, application): JUnit 5
  (`tasks.test { useJUnitPlatform() }`).
- **Android modules**: JUnit 5 needs the `de.mannodermaus.android-junit5`
  Gradle plugin. Without it, or for Robolectric/instrumented tests, use JUnit 4.
- New modules: JUnit 5 unless a JUnit 4-only tool is required.

| Concern | JUnit 5 | JUnit 4 |
|---|---|---|
| Test | `org.junit.jupiter.api.Test` | `org.junit.Test` |
| Setup / teardown | `@BeforeEach` / `@AfterEach` | `@Before` / `@After` |
| Grouping | `@Nested inner class` + `@DisplayName` | separate test classes |
| Parameterized | `@ParameterizedTest` + `@MethodSource`/`@CsvSource`/`@EnumSource` | `@RunWith(Parameterized::class)` (prefer separate tests) |
| Expected exception | `assertThrows<T> { }` | `assertThrows(T::class.java) { }` (JUnit 4.13+) |
| Main dispatcher | extension (section 7.2) | rule (section 7.2) |

Both create a new test class instance per test method, so properties
initialised at declaration are fresh for every test.

---

## 3. Naming (BDD style)

### 3.1 Test classes
- `<SubjectUnderTest>Test`: `OrderTest`, `ApplyDiscountUseCaseTest`,
  `CartViewModelTest`.
- Fakes: `Fake<Port>` (`FakeOrderRepository`). Builders: `<Type>Builder`
  or `a<Type>()` functions.

### 3.2 Test methods
Name each test as a behaviour sentence in domain language, in the form
**given <context>, when <action>, then <outcome>**. Omit `given` when
there is no meaningful context.

```kotlin
@Test
fun `given an open order, when a valid discount is applied, then the total is reduced`()

@Test
fun `when the code has expired, then the discount is rejected as expired`()
```

Rules:
- Use domain terms from the glossary, not class or method names
  (`then the total is reduced`, not `then calculateTotal returns 90`).
- Describe the outcome, not the mechanics (`then the order is placed`,
  not `then repository save is called`), unless the interaction is the
  behaviour.
- Backtick names with spaces are for JVM unit tests (`src/test`). In
  Android instrumented tests (`src/androidTest`) use
  `givenOpenOrder_whenValidDiscountApplied_thenTotalIsReduced`.

### 3.3 Grouping by context (JUnit 5)
When many tests share a context, group them; the nested class carries the
`given`, the methods carry `when ... then ...`:

```kotlin
class OrderTest {

    @Nested
    @DisplayName("given an open order")
    inner class GivenOpenOrder {
        private val order = anOrder().open().build()

        @Test
        fun `when a valid discount is applied, then the total is reduced`() { ... }

        @Test
        fun `when a second discount is applied, then it is rejected`() { ... }
    }

    @Nested
    @DisplayName("given a placed order")
    inner class GivenPlacedOrder { ... }
}
```
With JUnit 4, use one test class per context or the full given-when-then name.

---

## 4. Structure: Given-When-Then

Every test has three blocks, marked with comments, in this order:

```kotlin
@Test
fun `given an open order of 100, when SAVE10 is applied, then the total is 90`() {
    // Given
    val order = anOrder().withSubtotal(eur("100.00")).build()
    val discount = aDiscount().code("SAVE10").percent(10).validUntil(tomorrow).build()

    // When
    val result = order.applyDiscount(discount, now)

    // Then
    assertThat(result.isSuccess).isTrue()
    assertThat(order.total()).isEqualTo(eur("90.00"))
}
```

Rules:
- **Given**: only the setup this behaviour needs; details irrelevant to
  the test hidden in builders with sensible defaults.
- **When**: exactly one action - the behaviour under test. Usually one line.
- **Then**: assertions about that action's outcome only.
- No assertions in Given; no actions in Then.
- Merge `// When` and `// Then` into `// When / Then` only for
  exception assertions (`assertThrows { }`).
- Shared setup in `@BeforeEach` only when it is the context of every
  test in the class; otherwise keep it in Given so each test reads alone.

---

## 5. Test doubles

### 5.1 Order of preference
| Collaborator | Use |
|---|---|
| Value objects, entities, aggregates, domain services | **Real objects.** Never mock them. |
| Ports owned by the domain/application (repositories, gateways, clocks, ID generators) | **Fakes** (in-memory implementations) |
| Interactions that are the behaviour itself (an event published, a notification sent) | Fake that records calls, or MockK `verify` |
| External edges with no fake (third-party SDK wrappers) | **MockK** |
| Time | A fixed `Clock`/`Instant` passed in |

Never mock: data classes, value objects, types you do not own when a
wrapper exists, or the class under test.

### 5.2 Fakes
```kotlin
class FakeOrderRepository : OrderRepository {
    private val orders = mutableMapOf<OrderId, Order>()
    var failNextSave: Throwable? = null

    override suspend fun byId(id: OrderId): Order? = orders[id]

    override suspend fun save(order: Order) {
        failNextSave?.let { failNextSave = null; throw it }
        orders[order.id] = order
    }

    fun given(vararg existing: Order) = existing.forEach { orders[it.id] = it }
    fun stored(id: OrderId): Order? = orders[id]
}
```
Rules:
- Implement the real interface; behave like the real thing for the
  cases tests rely on (store, find, filter).
- Expose small helpers for Given (`given(...)`) and Then (`stored(...)`,
  `published`), and switches for failure paths (`failNextSave`).
- Shared fakes live in a test-fixtures location (`testFixtures` source
  set or a shared test module), not copied per test class.
- **Contract tests**: when a port has both a fake and a real
  implementation, write an abstract contract test class and run it
  against both, so the fake cannot drift from reality.

```kotlin
abstract class OrderRepositoryContract {
    abstract fun createRepository(): OrderRepository

    @Test
    fun `given a saved order, when it is loaded by id, then the same order is returned`() = runTest { ... }
}
class FakeOrderRepositoryTest : OrderRepositoryContract() {
    override fun createRepository() = FakeOrderRepository()
}
```

### 5.3 MockK (when a mock is the right tool)
```kotlin
private val analytics = mockk<AnalyticsTracker>(relaxUnitFun = true)

// Given
coEvery { paymentGateway.charge(any()) } returns PaymentResult.Declined

// Then
verify(exactly = 1) { analytics.track(OrderPlacedEvent(orderId)) }

// Capturing an argument
val sent = slot<Notification>()
coVerify { notifier.send(capture(sent)) }
assertThat(sent.captured.recipient).isEqualTo(customerId)
```
Rules:
- Strict mocks by default; `relaxed = true` only with a reason.
  `relaxUnitFun = true` is acceptable for fire-and-forget collaborators.
- `coEvery`/`coVerify` for suspend functions.
- Stub only what the test needs; verify only interactions that are the behaviour.
- Avoid `verifySequence`/`verifyOrder` unless order is the requirement.
- Avoid `mockkStatic`, `mockkObject` and `mockkConstructor`. Needing them
  signals a missing seam; inject the dependency instead.

---

## 6. Assertions with Truth

```kotlin
import com.google.common.truth.Truth.assertThat

assertThat(order.total()).isEqualTo(eur("90.00"))
assertThat(order.status).isEqualTo(OrderStatus.OPEN)
assertThat(lines).hasSize(2)
assertThat(lines).containsExactly(line1, line2).inOrder()
assertThat(events).containsExactly(DiscountApplied(orderId, code, now))
assertThat(state).isInstanceOf(CartUiState.Error::class.java)
assertThat(map).containsEntry(id, order)
assertThat(name).startsWith("Order")
assertThat(nullable).isNull()
```

`Result` and sealed outcomes:
```kotlin
val result = order.applyDiscount(expired, now)

assertThat(result.isFailure).isTrue()
assertThat(result.exceptionOrNull()).isInstanceOf(DiscountExpired::class.java)

// Sealed state: smart-cast after the type assertion
val error = state as CartUiState.Error
assertThat(error.message).isEqualTo(UiText.res(R.string.cart_discount_invalid))
```

Exceptions (programming errors / violated preconditions):
```kotlin
// When / Then
val thrown = assertThrows<IllegalArgumentException> { Order.open(id, emptyList()) }
assertThat(thrown).hasMessageThat().contains("at least one line")
```

Rules:
- Truth only; do not mix with `kotlin.test` or JUnit `assertEquals`
  (except `assertThrows`, which Truth does not provide).
- Prefer specific assertions (`containsExactly`, `hasSize`) over
  `isTrue()` on boolean expressions, which give poor failure messages.
- Compare whole values (`isEqualTo(expectedState)`) when the type has
  value equality; compare individual fields only when other fields are
  irrelevant to the behaviour.
- For frequently asserted domain types, a custom Truth `Subject` is
  allowed (`assertThat(money).isAmount("90.00")`).

---

## 7. Coroutines

### 7.1 `runTest`
```kotlin
@Test
fun `given a stored order, when the discount is applied, then the updated order is saved`() = runTest {
    // Given
    repository.given(anOrder().withId(orderId).build())

    // When
    useCase(orderId, DiscountCode.of("SAVE10").getOrThrow())

    // Then
    assertThat(repository.stored(orderId)!!.discount).isNotNull()
}
```
Rules:
- Every test calling suspend functions uses `runTest` (virtual time; delays skip).
- Inject dispatchers into production code; in tests pass a test
  dispatcher, e.g. `StandardTestDispatcher(testScheduler)` from inside `runTest`.
- Use `advanceUntilIdle()` / `advanceTimeBy(ms)` / `runCurrent()` to
  control launched work; never `Thread.sleep` or real delays.
- Use `backgroundScope` for collectors that must run for the whole test
  and be cancelled automatically.

### 7.2 Main dispatcher (ViewModels and other `Dispatchers.Main` users)
JUnit 5 extension:
```kotlin
class MainDispatcherExtension(
    val dispatcher: TestDispatcher = StandardTestDispatcher(),
) : BeforeEachCallback, AfterEachCallback {
    override fun beforeEach(context: ExtensionContext) = Dispatchers.setMain(dispatcher)
    override fun afterEach(context: ExtensionContext) = Dispatchers.resetMain()
}

@ExtendWith(MainDispatcherExtension::class)
class CartViewModelTest { ... }
```
JUnit 4 rule:
```kotlin
class MainDispatcherRule(
    val dispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

@get:Rule val mainDispatcherRule = MainDispatcherRule()
```
Keep one shared implementation in the test-fixtures location.

### 7.3 Flow testing with Turbine
```kotlin
@Test
fun `given a valid code, when apply is tapped, then loading then success are shown`() = runTest {
    // Given
    val viewModel = CartViewModel(applyDiscount = useCase)

    viewModel.uiState.test {
        assertThat(awaitItem()).isEqualTo(CartUiState.Idle)       // initial StateFlow value

        // When
        viewModel.onApplyDiscount("SAVE10")

        // Then
        assertThat(awaitItem()).isEqualTo(CartUiState.Applying)
        assertThat(awaitItem()).isInstanceOf(CartUiState.Applied::class.java)
        cancelAndIgnoreRemainingEvents()
    }
}
```
Rules:
- `awaitItem()`, `awaitComplete()`, `awaitError()` for expected events;
  `expectNoEvents()` to assert silence.
- Finish with `cancelAndIgnoreRemainingEvents()` for infinite/hot flows
  (StateFlow, SharedFlow); with `awaitComplete()` for finite flows.
- `StateFlow` emits its current value first and conflates equal
  consecutive values - account for both in expectations.
- Several flows at once: `turbineScope { val a = flowA.testIn(backgroundScope) ... }`.
- For a cold `Flow` where only the final result matters, `flow.toList()`
  or `flow.first()` inside `runTest` is simpler than Turbine.

---

## 8. Test data

- **Builders with defaults** so Given shows only what matters:
```kotlin
fun anOrder() = OrderBuilder()

class OrderBuilder {
    private var id = OrderId("order-1")
    private var lines = listOf(aLine().build())
    fun withId(id: OrderId) = apply { this.id = id }
    fun withSubtotal(amount: Money) = apply { lines = listOf(aLine().unitPrice(amount).build()) }
    fun build(): Order = Order.open(id, lines)
}
```
- Builders create valid objects through the real factories; never
  bypass domain invariants with reflection or test-only constructors.
- Fixed time: `val now: Instant = Instant.parse("2026-01-15T10:00:00Z")`;
  derive related times from it (`tomorrow = now.plus(1, DAYS)`).
- Small, meaningful literals (`"SAVE10"`, `eur("100.00")`), not random
  data. Named constants when a value's meaning is not obvious.

---

## 9. What to test per kind of code

| Code | Focus | Doubles |
|---|---|---|
| Value objects | Validation (valid/invalid inputs, boundaries), operations, equality | none |
| Entities / aggregates | Each command: success path, each rule violation, resulting state, raised events | none (pass time as a parameter) |
| Domain services / policies | Decisions for each relevant case | real domain objects |
| Use cases / application services | Orchestration: loads, calls the domain, saves, publishes; failure paths of ports | fakes for ports |
| Mappers / adapters (pure mapping) | DTO <-> domain mapping incl. missing/invalid fields | none |
| ViewModels / presenters | State sequence for user actions, error and loading states, one-off effects | fakes or mocks for use-case boundaries; Main dispatcher; Turbine |

Do not unit test: framework code, trivial getters, generated code, private
functions directly (test them through the public behaviour).

Parameterized tests (JUnit 5) are good for value-object validation:
```kotlin
@ParameterizedTest(name = "\"{0}\" is rejected")
@ValueSource(strings = ["", "ab", "TOO-LONG-CODE-123", "säve10"])
fun `when the code format is invalid, then it is rejected`(raw: String) {
    // When
    val result = DiscountCode.of(raw)
    // Then
    assertThat(result.isFailure).isTrue()
}
```

---

## 10. Dependencies (version catalog sketch)

Use the project's existing catalog entries; add missing ones with
current stable versions.
```kotlin
// pure Kotlin module
dependencies {
    testImplementation(libs.junit.jupiter)            // or libs.junit4
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.truth)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(testFixtures(project(":domain")))  // shared fakes/builders, if used
}
tasks.test { useJUnitPlatform() }
```
Do not add Kotest, AssertJ, Hamcrest or Mockito.

---

## 11. Checklist

- [ ] Name is a given/when/then behaviour sentence in domain language.
- [ ] Body has `// Given`, `// When`, `// Then`; exactly one action in When.
- [ ] One behaviour per test; no logic; literal expected values.
- [ ] Domain objects are real; ports are fakes; mocks only at edges or for behavioural interactions.
- [ ] Truth assertions with specific matchers; whole-value comparison where sensible.
- [ ] Suspend code under `runTest`; dispatchers injected; no sleeps or real time.
- [ ] Flows tested with Turbine and properly terminated.
- [ ] Fixed time and deterministic data via builders.
- [ ] Test passes alone and in any order; fails for the right reason when the behaviour breaks.

## 12. Anti-patterns

- Mocking domain objects, data classes or the class under test.
- Verifying every call the code makes (tests coupled to implementation).
- Tests named after methods (`testApplyDiscount`, `applyDiscount_works`).
- Several When actions in one test ("and then ... and then ...").
- Huge `@BeforeEach` setup that every test silently depends on.
- `Thread.sleep`, real `Dispatchers.IO`, `System.currentTimeMillis()` in tests.
- `relaxed = true` mocks hiding missing stubs.
- Assertions on `toString()` or log output.
- Copy-pasted fakes that drift from the real implementation (use contract tests).
- Changing or deleting a failing test to make the build green instead of fixing the code.
