---
name: behaviour-driven-development
description: Behaviour-Driven Development - the BDD paradigm and practices (discovery, example mapping, formulation, automation), writing Gherkin feature files, automating them with Cucumber-JVM in Kotlin, and running Gherkin scenarios as Android instrumentation tests with Green Coffee. Use when discovering or refining requirements with examples, writing or reviewing .feature files, writing step definitions, or setting up and maintaining acceptance tests.
---

# Behaviour-Driven Development

BDD is a collaborative practice for building the right thing: teams agree
on behaviour through **concrete examples**, write those examples in a
structured, business-readable language (**Gherkin**), and automate them
as **executable specifications** that become living documentation.

This skill covers the BDD paradigm, Gherkin, Cucumber-JVM (Kotlin) and
Green Coffee (Android instrumentation). Unit-testing technique, the TDD
inner loop, domain modeling and architecture are covered by other skills.

---

## 1. The paradigm

### 1.1 Core ideas
- **Behaviour over implementation.** Describe what the system does for
  its users in business terms, never how it does it.
- **Examples clarify rules.** Abstract requirements are ambiguous;
  concrete examples expose misunderstandings early.
- **Shared understanding first, automation second.** The conversation is
  the main value. Automated scenarios are its by-product.
- **Ubiquitous language.** Scenarios use the domain's terms, the same
  terms used in the code.
- **Living documentation.** Automated scenarios that pass are always
  up-to-date documentation of the system's behaviour.

### 1.2 The three practices
| Practice | Question | Output |
|---|---|---|
| **Discovery** | What should it do? What do we not know? | Rules, examples, questions (example map) |
| **Formulation** | How do we express it precisely? | Gherkin scenarios in domain language |
| **Automation** | Does the system do it? | Step definitions; executable, passing scenarios |

Discovery is done with the "three amigos": business (what problem),
development (how could it work), testing (what could go wrong). When
working with an AI agent, the human supplies the business view; the
agent asks the developer and tester questions.

### 1.3 Outside-in (double loop)
1. Write a scenario and automate it -> it fails (**outer loop red**).
2. Build the behaviour through small unit-level test-first cycles
   (**inner loop**, see the TDD skill).
3. The scenario passes (**outer loop green**). Refactor.

A scenario is "done" only when it passes. A scenario never becomes
green by changing the scenario to match the code.

---

## 2. Discovery: example mapping

For one user story (or feature slice), collect four kinds of cards:

| Card | Content |
|---|---|
| **Story** (yellow) | The capability under discussion |
| **Rule** (blue) | A business rule, acceptance criterion or constraint |
| **Example** (green) | A concrete case illustrating one rule |
| **Question** (red) | Something nobody can answer yet |

Rules:
- Each rule gets **1-4 examples**: the typical case plus the boundaries
  and exceptions that matter.
- Write examples as short concrete sentences first ("code SAVE10 on a
  100 EUR cart gives 90 EUR"), not Gherkin.
- Name examples ("The one where the code has expired").
- Many rules -> the story is too big; split it.
- Many questions -> not ready; get answers before formulating.
- Many examples for one rule -> the rule is unclear or is several rules.

Readiness: a story is ready for formulation when every rule has examples
and the remaining questions do not block them.

Output template:
```markdown
# Story: <title>
## Rule R1: <rule statement>
- Example: <the one where ...>: <concrete case and outcome>
- Example: ...
## Rule R2: ...
## Questions
- Q1: ...  (owner, blocking? yes/no)
```

---

## 3. Formulation: Gherkin

### 3.1 Syntax reference
```gherkin
# language: en
@checkout
Feature: Discount codes
  Customers can reduce their order total with a valid discount code.

  Background:
    Given the customer has a cart worth 100.00 EUR

  Rule: A valid code reduces the total by its percentage

    @R1
    Example: Applying a valid percentage code
      When the customer applies the discount code "SAVE10"
      Then the discount shown is 10.00 EUR
      And the order total is 90.00 EUR

  Rule: An expired code is rejected

    @R2
    Scenario Outline: Rejecting codes that are no longer valid
      Given the code "<code>" expired on <expiry>
      When the customer applies the discount code "<code>"
      Then the code is rejected as expired
      And the order total is 100.00 EUR

      Examples:
        | code    | expiry     |
        | SPRING5 | 2026-03-31 |
        | OLD20   | 2025-12-31 |
```

| Element | Purpose |
|---|---|
| `Feature` | One capability; title + short free-text description of value |
| `Rule` | One business rule; groups the examples that illustrate it |
| `Background` | Context shared by every scenario in the feature/rule (keep to 1-3 Givens) |
| `Scenario` / `Example` | One concrete example of one rule (synonyms) |
| `Scenario Outline` + `Examples` | Same behaviour with different data in a table |
| `Given` | Context: the state of the world before |
| `When` | The single event or action under specification |
| `Then` | The observable outcome |
| `And` / `But` | Continue the previous step type |
| `"""` doc string | Multi-line text argument |
| `\| table \|` | Data table argument |
| `@tag` | Organisation, filtering, linking (rule ids, suites, work-in-progress) |
| `#` | Comment (not shown in reports) |

### 3.2 Writing good scenarios
1. **Declarative, not imperative.** Describe intent, not UI mechanics.
   - Bad: `When I tap the field "code" And I type "SAVE10" And I tap "Apply"`
   - Good: `When the customer applies the discount code "SAVE10"`
2. **One behaviour per scenario.** One `When` (one event). Several
   `When` steps mean several scenarios.
3. **Given = state, not actions.** `Given the customer has a cart worth
   100.00 EUR`, not `Given I open the app and add three products`.
4. **Then = observable outcome** that a user or external system can
   see. Not database rows, internal flags, method calls or logs.
5. **Domain language only.** Glossary terms; no class names, ids,
   endpoints, screen names or widget names.
6. **Only relevant detail.** Every value in a scenario must matter to
   the outcome. Hide incidental data behind defaults in automation.
7. **Short.** 3-7 steps. Longer scenarios hide the behaviour.
8. **Concrete values.** `90.00 EUR`, not `the reduced amount`.
9. **Consistent voice.** Pick third person with a named role
   (`the customer`) or first person, and keep it in a feature.
10. **Titles state the behaviour/example**, not a test id:
    "Rejecting an expired code", not "Test 3".
11. **Scenarios are independent.** No scenario relies on another's result.
12. **Scenario Outlines only when the data varies and nothing else.**
    If the steps or outcomes differ, write separate scenarios. Keep
    Examples tables small and meaningful; name columns in domain terms.
13. **Background only for context truly shared** by all scenarios and
    that readers need to see; otherwise put it in each scenario or hide it.

### 3.3 Organisation
- One `.feature` file per capability; one `Rule` per business rule;
  scenarios under the rule they illustrate.
- Tags: rule ids (`@R2`), suites (`@smoke`, `@journey`), state
  (`@wip`, `@manual`), platform (`@device`). Document tags used in the
  project and do not invent ad-hoc ones.
- Feature files are specifications: change them only when the agreed
  behaviour changes, never to make automation pass.

### 3.4 Journeys vs rule scenarios
| Kind | Describes | Size | Typically runs |
|---|---|---|---|
| **Rule scenarios** | One rule, one example | 3-7 steps | Fast, hermetic, below the UI (JVM) |
| **Journey scenarios** | A user goal across several rules/screens end to end | Longer, few of them | Through the UI on a device/emulator |

Keep journeys few and focused on the main paths; push variations down
into rule scenarios.

---

## 4. Automation principles

### 4.1 Layers of acceptance automation
```
.feature (what)  ->  step definitions (translation)  ->  driver / DSL (how)  ->  system
```
- **Step definitions are thin.** They parse step arguments into domain
  values and call a driver. No business logic, no UI details.
- **Drivers** encapsulate *how* to exercise the system:
  - an **application driver** calls use cases/application services
    directly with fakes for external systems (fast, hermetic, JVM);
  - a **UI driver** operates screens via Espresso (slow, on device).
  Both expose the same domain-language operations
  (`applyDiscountCode(code)`, `orderTotal()`), so the same scenarios can
  run against different levels.
- **Shared scenario state** lives in one per-scenario context object
  (the "world"), never in static fields.
- **Hermetic by default.** External systems are faked; time is fixed;
  data is created per scenario. No dependency on scenario order.

### 4.2 Step definition rules
- One step definition per phrase; reuse through parameters, not copies.
- Use Cucumber Expressions (`{string}`, `{int}`, custom types) rather
  than regex where the runner supports them.
- Given steps arrange state; When steps perform the one action and
  capture its result in the world; Then steps assert. No assertions
  in Given/When.
- Convert arguments to domain types at the boundary (custom parameter
  types or a small mapping), so drivers receive `Money`, `DiscountCode`,
  not raw strings.
- Failing steps must produce clear messages in domain terms.
- Undefined or ambiguous steps are errors; fix the phrase or the
  definition, do not add near-duplicate definitions.

---

## 5. Cucumber-JVM with Kotlin (JVM acceptance tests)

### 5.1 Setup (JUnit Platform)
```kotlin
dependencies {
    testImplementation(platform(libs.cucumber.bom))
    testImplementation(libs.cucumber.java)                 // io.cucumber:cucumber-java
    testImplementation(libs.cucumber.junit.platform.engine)// io.cucumber:cucumber-junit-platform-engine
    testImplementation(libs.cucumber.picocontainer)        // DI for the per-scenario world
    testImplementation(libs.junit.platform.suite)          // org.junit.platform:junit-platform-suite
}
tasks.test { useJUnitPlatform() }
```
Feature files in `src/test/resources/features/...`.

Runner:
```kotlin
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "com.example.checkout.acceptance")
@ConfigurationParameter(key = PLUGIN_PROPERTY_NAME, value = "pretty, html:build/reports/cucumber.html")
class CheckoutAcceptanceTest
```
Filter by tag: `-Dcucumber.filter.tags="@R2 and not @wip"` (or the
`FILTER_TAGS_PROPERTY_NAME` configuration parameter).

### 5.2 World and step definitions
```kotlin
// One instance per scenario, injected by picocontainer
class CheckoutWorld {
    val clock = FixedClock(Instant.parse("2026-01-15T10:00:00Z"))
    val discounts = FakeDiscountCatalog()
    val orders = FakeOrderRepository()
    val app = CheckoutApplicationDriver(orders, discounts, clock)
    var lastResult: ApplyDiscountResult? = null
}

class DiscountSteps(private val world: CheckoutWorld) {

    @Given("the customer has a cart worth {money}")
    fun cartWorth(amount: Money) = world.app.givenCartWorth(amount)

    @Given("the code {string} expired on {date}")
    fun codeExpired(code: String, date: LocalDate) =
        world.discounts.add(aDiscount().code(code).expiredOn(date).build())

    @When("the customer applies the discount code {string}")
    fun applies(code: String) {
        world.lastResult = world.app.applyDiscountCode(code)
    }

    @Then("the order total is {money}")
    fun orderTotal(expected: Money) {
        assertThat(world.app.orderTotal()).isEqualTo(expected)
    }

    @Then("the code is rejected as expired")
    fun rejectedAsExpired() {
        assertThat(world.lastResult).isEqualTo(ApplyDiscountResult.Expired)
    }
}
```

### 5.3 Parameter types, tables, hooks
```kotlin
class ParameterTypes {
    @ParameterType("""(\d+\.\d{2}) ([A-Z]{3})""")
    fun money(amount: String, currency: String): Money =
        Money(BigDecimal(amount), Currency.getInstance(currency))

    @ParameterType("""\d{4}-\d{2}-\d{2}""")
    fun date(value: String): LocalDate = LocalDate.parse(value)
}

// Data table -> domain objects
@Given("the cart contains:")
fun cartContains(table: DataTable) =
    table.asMaps().forEach { row -> world.app.addLine(row["product"]!!, row["quantity"]!!.toInt()) }

// Hooks (io.cucumber.java.Before / After), keep them few and generic
@Before fun resetSharedResources() { /* only if something is not per-scenario */ }
@After fun attachDiagnostics(scenario: Scenario) { if (scenario.isFailed) scenario.log(world.app.debugState()) }
```
Notes:
- Annotations come from `io.cucumber.java.en.*` (`Given`, `When`,
  `Then`) and `io.cucumber.java.*` (`ParameterType`, `Before`, `After`).
- Kotlin step classes need a public constructor for DI; prefer
  constructor injection of the world over global state.
- Prefer `@ParameterType` over parsing strings inside steps.
- Assertions in Then steps use the project's assertion library.

---

## 6. Green Coffee (Gherkin as Android instrumentation tests)

**What it is:** a library that runs Gherkin feature files as Android
instrumentation tests, with step definitions that typically drive the UI
via Espresso. Use it for **journey scenarios** that must run on a
device/emulator.

**Status caveat:** the project's last release is 3.6.0 (AndroidX-based)
and it has not been actively developed for several years. Pin the
version, keep its usage thin (behind a UI driver), and confirm current
details in the project wiki before relying on features not shown here
(tag filtering, hooks, Scenario Outline and data-table support).

### 6.1 Setup
```kotlin
// settings.gradle.kts - JitPack repository
dependencyResolutionManagement { repositories { maven("https://jitpack.io") } }

// module build.gradle.kts
android { defaultConfig { testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" } }
dependencies {
    androidTestImplementation("com.github.mauriciotogneri:green-coffee:3.6.0")
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
}
```
Feature files go in `src/androidTest/assets/` and are referenced as
`assets/<name>.feature`.

### 6.2 Test class (one per feature)
```kotlin
@RunWith(Parameterized::class)
class CheckoutJourneyTest(scenario: ScenarioConfig) : GreenCoffeeTest(scenario) {

    @get:Rule
    val activityRule = ActivityTestRule(MainActivity::class.java)

    @Test
    fun test() {
        start(CheckoutJourneySteps())
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun scenarios(): Iterable<ScenarioConfig> =
            GreenCoffeeConfig()
                .withFeatureFromAssets("assets/checkout_journey.feature")
                .takeScreenshotOnFail()
                .scenarios()
    }
}
```
Each scenario becomes one parameterized test run. `scenarios(...)`
optionally takes `Locale`s to run the feature in several languages.
Older versions configure screenshots as `GreenCoffeeConfig(true)`.
`ActivityTestRule` is deprecated in AndroidX; check whether your
setup works with `ActivityScenarioRule` before switching.

### 6.3 Step definitions
```kotlin
class CheckoutJourneySteps : GreenCoffeeSteps() {

    private val ui = CheckoutUiDriver()   // Espresso-based driver, domain-language API

    @Given("^the customer has a cart worth (\\d+\\.\\d{2}) EUR$")
    fun cartWorth(amount: String) = ui.givenCartWorth(Money.eur(amount))

    @When("^the customer applies the discount code \"([^\"]*)\"$")
    fun applies(code: String) = ui.applyDiscountCode(code)

    @Then("^the order total is (\\d+\\.\\d{2}) EUR$")
    fun orderTotal(amount: String) = ui.assertOrderTotal(Money.eur(amount))
}
```
- Step patterns are **regular expressions** (`^...$`); capture groups
  map to method parameters (strings; convert to domain types yourself).
- `GreenCoffeeSteps` provides Espresso helpers, e.g.
  `onViewWithId(R.id.x).click()` / `.type("text")`,
  `onViewWithText(R.string.x).isDisplayed()`, `onViewChildOf(...)`,
  `waitFor(...)`, `pressBack()`, `closeKeyboard()`, `string(...)`,
  `takeScreenshot(file)`. Lists use a `DataMatcher` subclass.
- Use `GrantPermissionRule` for runtime permissions.

### 6.4 Good practice with Green Coffee
- Put Espresso code in a **UI driver** with the same domain-language
  operations as the JVM application driver; steps only translate.
- Use stable view ids (not texts) to locate views; texts only for
  asserting copy.
- Make the app deterministic in tests: fake network/backends, fixed
  time, clean state per scenario (clear storage in the test rule or setup).
- Keep journey features separate from rule features; run them in a
  dedicated (slower) suite.
- No `Thread.sleep`; rely on Espresso synchronisation and idling resources.

---

## 7. Choosing where a scenario runs

| Need | Runner | Driver |
|---|---|---|
| Business rule behaviour, fast feedback, hermetic | Cucumber-JVM | Application driver + fakes |
| End-to-end user journey through real screens | Green Coffee | UI driver (Espresso) |
| Both levels for a critical rule | Same scenario text, both runners | Both drivers, same API |

Default: rules below the UI, journeys through the UI. Do not push
every scenario through the UI.

---

## 8. Review checklist

Discovery
- [ ] Every rule has 1-4 concrete examples; blocking questions answered.

Gherkin
- [ ] Declarative, domain language, no UI/technical terms.
- [ ] One `When` per scenario; Given is state; Then is observable.
- [ ] Only relevant data; concrete values; 3-7 steps.
- [ ] Scenarios grouped under `Rule`s; titles describe the example.
- [ ] Outlines only for data variation; Background short and truly shared.
- [ ] Tags follow the project's documented conventions.

Automation
- [ ] Step definitions thin; logic in drivers; no duplicate phrases.
- [ ] Arguments converted to domain types at the boundary.
- [ ] Per-scenario world object; no static state; scenarios independent.
- [ ] Hermetic: fakes for external systems, fixed time.
- [ ] Scenario failed first for the right reason, then passed without
      changing its text.

## 9. Anti-patterns

- Imperative UI scripts ("click", "type", "scroll") in feature files.
- Scenarios written after the code to describe what it happens to do.
- Feature files edited to match the implementation.
- "Kitchen sink" scenarios testing many rules at once.
- Technical Thens (database rows, API calls, internal flags).
- Huge Backgrounds and Examples tables with irrelevant columns.
- Step definitions containing business logic or Espresso calls inline.
- Copy-pasted step definitions differing by one word.
- Scenarios depending on execution order or leftover data.
- Running every scenario through the UI.

## 10. Stop and ask when

- A rule has no examples, or its examples contradict each other.
- A scenario needs a term that is not in the domain glossary.
- The expected outcome of an example is unknown (a red card).
- Making a scenario pass appears to require changing its wording or
  its expected outcome.
