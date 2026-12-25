package com.alon.plantpulse.usergarden.featuretest.managegarden

import android.os.Looper
import androidx.core.os.bundleOf
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withText
import com.alon.plantpulse.common.ui.HiltTestActivity
import com.alon.plantpulse.common.ui.launchFragmentInHiltContainer
import com.alon.plantpulse.settings.api.UnitSystem
import com.alon.plantpulse.settings.api.UnitSystemProvider
import com.alon.plantpulse.usergarden.api.PlantCareStatsData
import com.alon.plantpulse.usergarden.api.PlantCareStatsDataProvider
import com.alon.plantpulse.usergarden.data.local.PlantDao
import com.alon.plantpulse.usergarden.data.local.UserPlant
import com.alon.plantpulse.usergarden.data.local.UserPlantDao
import com.alon.plantpulse.usergarden.domain.GerminationSoilTemp
import com.alon.plantpulse.usergarden.domain.MatureHeight
import com.alon.plantpulse.usergarden.featuretest.util.createPlant
import com.alon.plantpulse.usergarden.ui.controller.UserPlantDetailFragment
import com.mauriciotogneri.greencoffee.GreenCoffeeSteps
import com.mauriciotogneri.greencoffee.annotations.Given
import com.mauriciotogneri.greencoffee.annotations.Then
import com.mauriciotogneri.greencoffee.annotations.When
import io.mockk.coEvery
import io.mockk.every
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.robolectric.Shadows

/**
 * Steps of the `@match-data-to-unit-system` scenario outline: the plant detail screen shows the
 * plant's quantities in the app's current unit system.
 *
 * Drives the real [UserPlantDetailFragment] over the in-memory database, where quantities are
 * stored in metric units. The unit system and the care stats, both provided by other features,
 * are stubbed on their mocked providers.
 */
class PlantDetailShownWithDiffUnitTypesSteps(
    private val plantDao: PlantDao,
    private val userPlantDao: UserPlantDao,
    private val unitSystemProvider: UnitSystemProvider,
    private val plantCareStatsDataProvider: PlantCareStatsDataProvider
) : GreenCoffeeSteps() {

    private lateinit var scenario: ActivityScenario<HiltTestActivity>
    private val plant = createPlant(1, "Monstera Deliciosa", "Monstera deliciosa", "image_url_1").copy(
        germinationSoilTemp = GerminationSoilTemp(21, 27),
        matureHeight = MatureHeight(60, 90)
    )

    /** Saves a plant, with metric quantities, to the user's garden. */
    @Given("^user has plant in garden$")
    fun userHasPlantInGarden() = runTest {
        plantDao.insertAll(listOf(plant))
        userPlantDao.add(UserPlant(plant.id))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    /** Sets the unit system the app currently uses. */
    @Given("^the current app unit system is \"([^\"]*)\"$")
    fun theCurrentAppUnitSystemIs(unitSystem: String) {
        every { unitSystemProvider.provideUnitSystem() } returns flowOf(toUnitSystem(unitSystem))
    }

    /** Opens the detail screen of the saved plant. */
    @When("^he open detail screen for his plant$")
    fun heOpenDetailScreenForHisPlant() {
        coEvery { plantCareStatsDataProvider.providePlantCareStatsData(plant.id) } returns PlantCareStatsData(
            lastLightDiagnosticStatus = null,
            hasWateringReminder = false
        )

        scenario = launchFragmentInHiltContainer<UserPlantDetailFragment>(
            fragmentArgs = bundleOf("plantId" to plant.id)
        )
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    /**
     * Checks that the soil temperature and mature height are shown in the given unit system,
     * and not in the other one.
     */
    @Then("^app should show plant data according to current \"([^\"]*)\"$")
    fun appShouldShowPlantDataAccordingToCurrent(unitSystem: String) {
        val (shown, absent) = when (toUnitSystem(unitSystem)) {
            UnitSystem.METRIC -> METRIC_TEXTS to IMPERIAL_TEXTS
            UnitSystem.IMPERIAL -> IMPERIAL_TEXTS to METRIC_TEXTS
        }

        // The values have no view ids, so they are located by their text
        shown.forEach { onView(withText(it)).perform(scrollTo()).check(matches(isDisplayed())) }
        absent.forEach { onView(withText(it)).check(doesNotExist()) }
    }

    // Translates the feature file's unit system name, failing on an unknown one
    private fun toUnitSystem(name: String): UnitSystem = when (name) {
        "metric" -> UnitSystem.METRIC
        "imperial" -> UnitSystem.IMPERIAL
        else -> throw IllegalArgumentException("Unknown unit system in scenario: \"$name\"")
    }

    private companion object {
        // Soil temperature and mature height of the saved plant, as displayed in each system
        val METRIC_TEXTS = listOf("21-27°C", "60-90 cm")
        val IMPERIAL_TEXTS = listOf("70-81°F", "24-35 in")
    }
}
