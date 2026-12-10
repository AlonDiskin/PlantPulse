package com.alon.plantpulse.journey

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import com.alon.plantpulse.plantcare.application.model.AlertSettings
import com.alon.plantpulse.plantcare.application.model.LightStatus
import com.alon.plantpulse.plantcare.application.model.NotificationSound
import com.alon.plantpulse.plantcare.application.model.RecurrencePattern
import com.alon.plantpulse.plantcare.data.local.entity.PlantLightDiagnosticEntity
import com.alon.plantpulse.plantcare.data.local.entity.WateringScheduleEntity
import com.alon.plantpulse.plantsdetail.ui.R
import com.alon.plantpulse.usergarden.data.local.Plant
import com.alon.plantpulse.usergarden.data.local.UserPlant
import com.alon.plantpulse.usergarden.domain.BloomingSeason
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
import java.time.LocalDateTime

class ShowPlantCareStatsDetailJourney(
    private val testDb: TestDatabase,
) : GreenCoffeeSteps() {

    private val testPlant = Plant(
        id = 1,
        commonName = "Snake Plant",
        scientificName = "Sansevieria trifasciata",
        imageUrl = "url",
        category = PlantCategory.HERB,
        subcategory = "Succulent",
        daysToGermination = null,
        daysToMaturity = null,
        germinationSoilTemp = null,
        matureHeight = null,
        matureWidth = null,
        bloomSeason = BloomingSeason.WARM,
        rowSpacing = null,
        sunCare = PlantSunCare.SHADE,
        waterCare = PlantWaterCare.LOW,
        directions = "Test directions"
    )

    @Given("^user has plant in his garden$")
    fun userHasPlantsInHisGarden() = runTest {
        testDb.plantDao().insertAll(listOf(testPlant))
        testDb.userPlantDao().add(UserPlant(testPlant.id))
    }

    @And("^plant has saved light diagnostic$")
    fun plantHasSavedLightDiagnostic() = runTest{
        testDb.plantLightDiagnosticDao().insert(
            PlantLightDiagnosticEntity(
                plantId = testPlant.id,
                lux = 1200f,
                status = LightStatus.SUFFICIENT
            )
        )
    }

    @When("^scheduled reminder$")
    fun scheduledReminder() = runTest{
        testDb.wateringScheduleDao().insertSchedule(
            WateringScheduleEntity(
                plantId = testPlant.id,
                plantName = testPlant.commonName,
                triggerDateTime = LocalDateTime.now(),
                recurrence = RecurrencePattern.None,
                alertSettings = AlertSettings(
                    message = "Water snake plant",
                    sound = NotificationSound("default", "Default")
                )
            )
        )
    }

    @When("^he open app from device home$")
    fun heOpenAppFromDeviceHome() {
        DeviceUtil.launchApp()
    }

    @And("^open garden screen$")
    fun openGardenScreen() {
        Thread.sleep(2000)
        onView(withId(R.id.user_plants_recycler_view))
            .check(matches(isDisplayed()))
    }

    @And("^select to view first listed plant detail$")
    fun selectToViewFirstListedPlantDetail() {
        onView(withId(R.id.user_plants_recycler_view))
            .perform(RecyclerViewActions.actionOnItemAtPosition<UserPlantsAdapter.PlantViewHolder>(0, click()))
        Thread.sleep(4000)
    }

    @Then("^app should show that plant has a scheduled reminder$")
    fun appShouldShowThatPlantHasAScheduledReminder() {
        onView(withId(R.id.tv_watering_reminder_status)).check(matches(isDisplayed()))
    }

    @And("^Latest light diagnostic status$")
    fun latestLightDiagnosticStatus() {
        onView(withId(R.id.tv_light_diagnostic_status)).check(matches(isDisplayed()))
    }
}
