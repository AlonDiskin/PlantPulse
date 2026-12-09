package com.alon.plantpulse.usergarden.featuretest.managegarden

import android.os.Looper
import android.view.View
import androidx.core.os.bundleOf
import androidx.lifecycle.ViewModelStore
import androidx.navigation.testing.TestNavHostController
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions
import androidx.test.espresso.matcher.ViewMatchers
import androidx.test.espresso.matcher.ViewMatchers.Visibility
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import com.alon.plantpulse.common.ui.HiltTestActivity
import com.alon.plantpulse.common.ui.launchFragmentInHiltContainer
import com.alon.plantpulse.plantsdetail.ui.R
import com.alon.plantpulse.usergarden.api.PlantCareStatsData
import com.alon.plantpulse.usergarden.api.PlantCareStatsDataProvider
import com.alon.plantpulse.usergarden.data.local.PlantDao
import com.alon.plantpulse.usergarden.data.local.UserPlant
import com.alon.plantpulse.usergarden.data.local.UserPlantDao
import com.alon.plantpulse.usergarden.featuretest.util.createPlant
import com.alon.plantpulse.usergarden.ui.controller.UserGardenFragment
import com.alon.plantpulse.usergarden.ui.controller.UserPlantDetailFragment
import com.mauriciotogneri.greencoffee.GreenCoffeeSteps
import com.mauriciotogneri.greencoffee.annotations.Given
import com.mauriciotogneri.greencoffee.annotations.Then
import com.mauriciotogneri.greencoffee.annotations.When
import io.mockk.coEvery
import kotlinx.coroutines.test.runTest
import org.robolectric.Shadows

class PlantCareStatsShownSteps(
    private val plantDao: PlantDao,
    private val userPlantDao: UserPlantDao,
    private val plantCareStatsDataProvider: PlantCareStatsDataProvider
) : GreenCoffeeSteps() {

    private lateinit var scenario: ActivityScenario<HiltTestActivity>
    private val navController = TestNavHostController(ApplicationProvider.getApplicationContext()).apply {
        setViewModelStore(ViewModelStore())
        setGraph(R.navigation.user_garden_nav_graph)
        setCurrentDestination(R.id.userPlantDetailFragment)
    }
    private val plant = createPlant(1, "Monstera Deliciosa", "Monstera deliciosa", "image_url_1")
    private var lastLightDiagnosticStatus: String? = null
    private var hasWateringReminder: Boolean = false

    @Given("^user has a plant in his garden$")
    fun userHasAPlantInHisGarden() = runTest {
        plantDao.insertAll(listOf(plant))
        userPlantDao.add(UserPlant(plant.id))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Given("^a saved light diagnostic reading$")
    fun aSavedLightDiagnosticReading() {
        lastLightDiagnosticStatus = "Sufficient"
    }

    @Given("^a scheduled watering reminder$")
    fun aScheduledWateringReminder() {
        hasWateringReminder = true
    }

    @When("^he open this plant detail screen$")
    fun heOpenThisPlantDetailScreen() {
        coEvery { plantCareStatsDataProvider.providePlantCareStatsData(plant.id) } returns PlantCareStatsData(
            lastLightDiagnosticStatus = lastLightDiagnosticStatus,
            hasWateringReminder = hasWateringReminder
        )

        val bundle = bundleOf("plantId" to plant.id)
        scenario = launchFragmentInHiltContainer<UserPlantDetailFragment>(
            navController = navController,
            fragmentArgs = bundle
        )
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Then("^app should show light diagnostic status in detail screen$")
    fun appShouldShowLightDiagnosticStatusInDetailScreen() {
        onView(withId(R.id.tv_light_diagnostic_status))
            .check(matches(withText(lastLightDiagnosticStatus)))
    }

    @Then("^app should show reminder existence indication in detail screen$")
    fun appShouldShowReminderExistenceIndicationInDetailScreen() {
        onView(withId(R.id.tv_watering_reminder_status))
            .check(matches(withEffectiveVisibility(Visibility.VISIBLE)))
    }
}
