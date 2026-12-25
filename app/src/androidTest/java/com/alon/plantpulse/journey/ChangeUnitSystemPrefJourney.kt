package com.alon.plantpulse.journey

import android.content.Context
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider.getApplicationContext
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.openActionBarOverflowOrOptionsMenu
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.hasSibling
import androidx.test.espresso.matcher.ViewMatchers.isChecked
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Until
import com.alon.plantpulse.plantsdetail.ui.R
import com.alon.plantpulse.usergarden.data.local.Plant
import com.alon.plantpulse.usergarden.data.local.UserPlant
import com.alon.plantpulse.usergarden.domain.BloomingSeason
import com.alon.plantpulse.usergarden.domain.GerminationSoilTemp
import com.alon.plantpulse.usergarden.domain.MatureHeight
import com.alon.plantpulse.usergarden.domain.PlantCategory
import com.alon.plantpulse.usergarden.domain.PlantSunCare
import com.alon.plantpulse.usergarden.domain.PlantWaterCare
import com.alon.plantpulse.usergarden.ui.controller.UserPlantsAdapter
import com.alon.plantpulse.util.DeviceUtil
import com.alon.plantpulse.util.TestDatabase
import com.mauriciotogneri.greencoffee.GreenCoffeeSteps
import com.mauriciotogneri.greencoffee.annotations.And
import com.mauriciotogneri.greencoffee.annotations.Given
import com.mauriciotogneri.greencoffee.annotations.Then
import com.mauriciotogneri.greencoffee.annotations.When
import kotlinx.coroutines.test.runTest
import org.hamcrest.Matchers.allOf
import com.alon.plantpulse.settings.ui.R as SettingsR

/**
 * Steps of the `change_app_units_journey.feature` journey: the user switches the unit system from
 * "Metric" to "Imperial" in the settings screen and then sees a garden plant in imperial units.
 *
 * The unit setting is not replaced: the real settings screen saves it and the real unit system
 * provider hands it to the plant detail screen.
 *
 * @param testDb in-memory database the garden plant is saved to.
 */
class ChangeUnitSystemPrefJourney(
    private val testDb: TestDatabase,
) : GreenCoffeeSteps() {

    // Stored in metric: 21-27 °C and 60-90 cm
    private val gardenPlant = Plant(
        id = 1,
        commonName = "Basil",
        scientificName = "Ocimum basilicum",
        imageUrl = "url",
        category = PlantCategory.HERB,
        subcategory = "Annual",
        daysToGermination = null,
        daysToMaturity = null,
        germinationSoilTemp = GerminationSoilTemp(21, 27),
        matureHeight = MatureHeight(60, 90),
        matureWidth = null,
        bloomSeason = BloomingSeason.WARM,
        rowSpacing = null,
        sunCare = PlantSunCare.FULL,
        waterCare = PlantWaterCare.LOW,
        directions = "Test directions"
    )

    /** Removes any saved unit system. */
    @Given("^user has not changed unit system before$")
    fun userHasNotChangedUnitSystemBefore() {
        clearSavedUnitSystem()
    }

    /** Saves a plant with soil temperature and mature height to the user's garden. */
    @And("^he has a plant in his garden$")
    fun heHasAPlantInHisGarden() = runTest {
        testDb.plantDao().insertAll(listOf(gardenPlant))
        testDb.userPlantDao().add(UserPlant(gardenPlant.id))
    }

    /** Launches the app as from the device launcher. */
    @When("^user open app from device home$")
    fun userOpenAppFromDeviceHome() {
        DeviceUtil.launchApp()
    }

    /** Opens the settings screen through the home overflow menu. */
    @And("^open settings screen$")
    fun openSettingsScreen() {
        openActionBarOverflowOrOptionsMenu(getApplicationContext<Context>())
        onView(withText(SETTINGS_MENU_TITLE)).perform(click())
        waitFor(By.text(UNIT_SYSTEM_PREFERENCE_TITLE))
        onView(withText(UNIT_SYSTEM_PREFERENCE_TITLE)).check(matches(isDisplayed()))
    }

    /** Opens the unit system selection dialog. */
    @When("^he open the unit system preference selection menu$")
    fun heOpenTheUnitSystemPreferenceSelectionMenu() {
        onView(withText(UNIT_SYSTEM_PREFERENCE_TITLE)).perform(click())
    }

    /** Verifies the selection dialog is shown with [unitSystem] checked. */
    @Then("^app should show current selected system as \"(\\w+)\"$")
    fun appShouldShowCurrentSelectedSystemAs(unitSystem: String) {
        onView(withText(UNIT_SYSTEM_PREFERENCE_TITLE))
            .inRoot(isDialog())
            .check(matches(isDisplayed()))
        onView(withText(unitSystem))
            .inRoot(isDialog())
            .check(matches(allOf(isDisplayed(), isChecked())))
    }

    /** Selects [unitSystem] in the open dialog. */
    @When("^he select the \"(\\w+)\" unit system$")
    fun heSelectTheUnitSystem(unitSystem: String) {
        onView(withText(unitSystem))
            .inRoot(isDialog())
            .perform(click())
    }

    /** Verifies [unitSystem] is shown as the preference value. */
    @Then("^app should change unit system to \"(\\w+)\"$")
    fun appShouldChangeUnitSystemTo(unitSystem: String) {
        onView(
            allOf(
                withId(android.R.id.summary),
                hasSibling(withText(UNIT_SYSTEM_PREFERENCE_TITLE))
            )
        ).check(matches(allOf(isDisplayed(), withText(unitSystem))))
    }

    /** Goes back to the garden and opens the detail screen of the saved plant. */
    @When("^he open his garden plant detail screen$")
    fun heOpenHisGardenPlantDetailScreen() {
        pressBack()
        waitFor(By.text(gardenPlant.commonName))
        onView(withId(R.id.user_plants_recycler_view))
            .perform(
                RecyclerViewActions.actionOnItem<UserPlantsAdapter.PlantViewHolder>(
                    hasDescendant(withText(gardenPlant.commonName)),
                    click()
                )
            )
    }

    /** Verifies the soil temperature and mature height are shown in imperial units only. */
    @Then("^app should show its units data as imperial$")
    fun appShouldShowItsUnitsDataAsImperial() {
        // The detail values are bound together with the plant name
        waitFor(
            By.res(getApplicationContext<Context>().packageName, "tv_common_name")
                .text(gardenPlant.commonName)
        )

        onView(withText(IMPERIAL_SOIL_TEMP)).perform(scrollTo()).check(matches(isDisplayed()))
        onView(withText(IMPERIAL_MATURE_HEIGHT)).perform(scrollTo()).check(matches(isDisplayed()))

        onView(withText(METRIC_SOIL_TEMP)).check(doesNotExist())
        onView(withText(METRIC_MATURE_HEIGHT)).check(doesNotExist())
    }

    // Waits until a matching object is on screen; the following action or assertion reports failures.
    private fun waitFor(selector: BySelector) {
        DeviceUtil.getDevice().wait(Until.hasObject(selector), TIMEOUT_MS)
    }

    companion object {
        private const val SETTINGS_MENU_TITLE = "Settings"
        private const val UNIT_SYSTEM_PREFERENCE_TITLE = "Unit system"
        private const val IMPERIAL_SOIL_TEMP = "70-81°F"
        private const val IMPERIAL_MATURE_HEIGHT = "24-35 in"
        private const val METRIC_SOIL_TEMP = "21-27°C"
        private const val METRIC_MATURE_HEIGHT = "60-90 cm"
        private const val TIMEOUT_MS = 5000L

        /** Removes the saved unit system choice from the app's default shared preferences. */
        fun clearSavedUnitSystem() {
            val context = getApplicationContext<Context>()
            PreferenceManager.getDefaultSharedPreferences(context)
                .edit()
                .remove(context.getString(SettingsR.string.pref_unit_system))
                .commit()
        }
    }
}
