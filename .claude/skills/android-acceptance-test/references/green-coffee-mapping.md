# Mapping feature files to Green Coffee tests

Green Coffee basics (test class, regex steps, helpers, status caveat)
are in `behaviour-driven-development`. This file covers mapping a
project's feature files to runnable tests for both runners.

## One source of feature files
- Feature files of a feature live once, in the featureTest module's test
  assets (e.g. `features/<feature>/featureTest/src/test/assets/features/`).
- Journeys that reuse them get the directory as androidTest assets
  instead of copies:
```kotlin
// app/build.gradle.kts
android {
    sourceSets {
        getByName("androidTest") {
            assets.srcDir("$rootDir/features/checkout/featureTest/src/test/assets")
        }
    }
}
```
- Journey-only feature files (cross-feature goals) live in one place in
  `:app` test assets.
- Verify the resolved asset path once per runner (list the assets or
  load one feature) and keep it consistent.

## Mapping procedure
1. **Classify scenarios**: feature rule scenarios -> hermetic feature
   test (Robolectric); journey scenarios (`@journey`) and scenarios that
   need the real OS -> journey test (device).
2. **One Green Coffee test class per feature file and runner**:
   `CheckoutFeatureTest` (featureTest module, Robolectric) and
   `CheckoutJourneyTest` (app androidTest, instrumentation).
3. **One steps class per capability**, extending `GreenCoffeeSteps`; the
   same steps class serves both runners when its driver only uses
   Espresso. Device-only steps (UI Automator) go in a separate steps
   class used only by journey tests.
4. **Step patterns** are regular expressions (`^...$`) matching the
   feature text exactly; capture groups arrive as strings - convert to
   domain values in the step, not in the driver.
5. **Given** steps arrange edges (MockWebServer responses, database
   seed, clock, permissions); **When** steps act through screens;
   **Then** steps assert views or edges.
6. **Scenario selection**: keep journey scenarios in their own feature
   files, or use the library's tag filtering if the project's version
   supports it (verify in its wiki).
7. **Hilt**: test class annotated `@HiltAndroidTest`, `HiltAndroidRule`
   at order 0, activity rule at order 1, `inject()` before `start(...)`
   (hilt-testing.md).

## Step class example
```kotlin
/** Steps for discount-code scenarios; works on Robolectric and on devices. */
class CheckoutSteps(private val ui: CheckoutUiDriver) : GreenCoffeeSteps() {

    @Given("^the customer has a cart worth (\\d+\\.\\d{2}) EUR$")
    fun cartWorth(amount: String) = ui.givenCartWorth(Money.eur(amount))

    @When("^the customer applies the discount code \"([^\"]*)\"$")
    fun applies(code: String) = ui.applyDiscountCode(code)

    @Then("^the order total is (\\d+\\.\\d{2}) EUR$")
    fun orderTotal(amount: String) = ui.assertOrderTotal(Money.eur(amount))
}
```

## Undefined or ambiguous steps
A step without a matching pattern fails the scenario. Add or fix the
step definition; never change the feature text to fit existing steps
without approval. Avoid patterns that match several phrases.
