package com.alon.plantpulse.plantcare.featuretest.plantwateringreminder

import android.os.Bundle
import android.os.Looper
import androidx.lifecycle.ViewModelStore
import androidx.navigation.testing.TestNavHostController
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isEnabled
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.alon.plantpule.plantcare.device.WateringReminderWorker
import com.alon.plantpulse.common.ui.HiltTestActivity
import com.alon.plantpulse.common.ui.launchFragmentInHiltContainer
import com.alon.plantpulse.plantcare.api.PlantCareData
import com.alon.plantpulse.plantcare.api.PlantCareDataProvider
import com.alon.plantpulse.plantcare.api.PlantLight
import com.alon.plantpulse.plantcare.api.PlantWatering
import com.alon.plantpulse.plantcare.application.model.AlertSettings
import com.alon.plantpulse.plantcare.application.model.NotificationSound
import com.alon.plantpulse.plantcare.application.model.RecurrencePattern
import com.alon.plantpulse.plantcare.data.local.entity.WateringScheduleEntity
import com.alon.plantpulse.plantcare.featuretest.di.PlantCareTestDatabase
import com.alon.plantpulse.plantcare.featuretest.util.nestedScrollTo
import com.alon.plantpulse.plantcare.ui.R
import com.alon.plantpulse.plantcare.ui.controller.WateringReminderFragment
import com.google.common.truth.Truth.assertThat
import com.mauriciotogneri.greencoffee.GreenCoffeeSteps
import com.mauriciotogneri.greencoffee.annotations.Given
import com.mauriciotogneri.greencoffee.annotations.Then
import com.mauriciotogneri.greencoffee.annotations.When
import io.mockk.coEvery
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.robolectric.Shadows
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class ReminderCanceledSteps(
    private val mockProvider: PlantCareDataProvider,
    private val testDb: PlantCareTestDatabase,
    private val testWorkManager: WorkManager
) : GreenCoffeeSteps() {

    private val plantId = 104
    private val plantName = "Pothos"
    private lateinit var scenario: ActivityScenario<HiltTestActivity>
    private val navController = TestNavHostController(ApplicationProvider.getApplicationContext()).apply {
        setViewModelStore(ViewModelStore())
        setGraph(R.navigation.plant_care_nav_graph)
        setCurrentDestination(R.id.wateringReminderFragment)
    }

    @Given("^user has an existing scheduled reminder$")
    fun userHasAnExistingScheduledReminder() = runTest {
        // Mock data provider for the plant
        coEvery { mockProvider.providePlantCareData(plantId) } returns PlantCareData(
            id = plantId,
            commonName = plantName,
            light = PlantLight.PARTIAL,
            watering = PlantWatering.MODERATE
        )

        // Insert existing reminder into the database
        val entity = WateringScheduleEntity(
            plantId = plantId,
            plantName = plantName,
            triggerDateTime = LocalDateTime.now().plusDays(2),
            recurrence = RecurrencePattern.None,
            alertSettings = AlertSettings(
                message = "Water me!",
                sound = NotificationSound("uri", "title")
            )
        )
        testDb.wateringScheduleDao().insertSchedule(entity)
        
        // set the reminder in the test WorkManager
        val request = OneTimeWorkRequestBuilder<WateringReminderWorker>()
            .setInitialDelay(24, TimeUnit.HOURS)
            .build()

        testWorkManager.enqueueUniqueWork(
            "watering_reminder_$plantId",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    @When("^he open water reminder scheduler screen for plant$")
    fun heOpenWaterReminderSchedulerScreenForPlant() {
        val args = Bundle().apply { putInt("plantId", plantId) }
        scenario = launchFragmentInHiltContainer<WateringReminderFragment>(
            fragmentArgs = args,
            navController = navController
        )
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @When("^select to cancel reminder$")
    fun selectToCancelReminder() {
        // Ensure cancel button is enabled before clicking
        onView(withId(R.id.btn_cancel_reminder)).check(matches(isEnabled()))
        
        onView(withId(R.id.btn_cancel_reminder))
            .perform(nestedScrollTo(), click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Then("^app should cancel the scheduled reminder$")
    fun appShouldCancelTheScheduledReminder() = runTest {
        // 1. Verify database deletion
        val schedule = testDb.wateringScheduleDao().getScheduleFlow(plantId).first()

        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertThat(schedule).isNull()

        // 2. Verify WorkManager cancellation on the testWorkManager
        val workInfos = testWorkManager.getWorkInfosForUniqueWork("watering_reminder_$plantId").get()
        assertThat(workInfos.any { it.state == WorkInfo.State.CANCELLED }).isTrue()
    }
}
