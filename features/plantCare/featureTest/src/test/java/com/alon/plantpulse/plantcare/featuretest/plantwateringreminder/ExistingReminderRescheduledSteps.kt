package com.alon.plantpulse.plantcare.featuretest.plantwateringreminder

import android.os.Bundle
import android.os.Looper
import android.view.View
import androidx.lifecycle.ViewModelStore
import androidx.navigation.testing.TestNavHostController
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isPlatformPopup
import androidx.test.espresso.matcher.ViewMatchers.isChecked
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.alon.plantpule.plantcare.device.ReminderSchedulerGatewayImpl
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
import com.alon.plantpulse.plantcare.featuretest.util.hasCheckedChipId
import com.alon.plantpulse.plantcare.featuretest.util.nestedScrollTo
import com.alon.plantpulse.plantcare.ui.R
import com.alon.plantpulse.plantcare.ui.controller.WateringReminderFragment
import com.google.android.material.button.MaterialButton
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
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import java.util.Locale

class ExistingReminderRescheduledSteps(
    private val mockProvider: PlantCareDataProvider,
    private val testDb: PlantCareTestDatabase,
    private val testWorkManager: WorkManager
) : GreenCoffeeSteps() {

    private lateinit var scenario: ActivityScenario<HiltTestActivity>
    private val navController = TestNavHostController(ApplicationProvider.getApplicationContext()).apply {
        setViewModelStore(ViewModelStore())
        setGraph(R.navigation.plant_care_nav_graph)
        setCurrentDestination(R.id.wateringReminderFragment)
    }
    private val plantId = 103
    private val plantName = "Peace Lily"
    private val reminderDate = LocalDateTime.now().plusHours(24)
    private val existingMessage = "Existing Message"
    private val existingSoundTitle = "Existing Sound"
    private val existingSoundUri = "content://media/internal/audio/media/10"
    private val newMessage = "Updated Message"
    private lateinit var change: String

    @Given("^user has a plant in his garden$")
    fun userHasAPlantInHisGarden() {
        coEvery { mockProvider.providePlantCareData(plantId) } returns PlantCareData(
            id = plantId,
            commonName = plantName,
            light = PlantLight.PARTIAL,
            watering = PlantWatering.MODERATE
        )
    }

    @Given("^existing reminder for that plant$")
    fun existingReminderForThatPlant() = runTest {
        val entity = WateringScheduleEntity(
            plantId = plantId,
            plantName = "Peace Lily",
            triggerDateTime = reminderDate,
            recurrence = RecurrencePattern.None,
            alertSettings = AlertSettings(
                message = existingMessage,
                sound = NotificationSound(existingSoundUri, existingSoundTitle)
            )
        )
        testDb.wateringScheduleDao().insertSchedule(entity)

        // Enqueue scheduling work to test work manager
        val inputData = workDataOf(
            ReminderSchedulerGatewayImpl.KEY_PLANT_ID to plantId,
            ReminderSchedulerGatewayImpl.KEY_PLANT_NAME to plantName,
            ReminderSchedulerGatewayImpl.KEY_MESSAGE to existingMessage,
            ReminderSchedulerGatewayImpl.KEY_SOUND_URI to existingSoundUri
        )
        val request = OneTimeWorkRequestBuilder<WateringReminderWorker>()
            .setInputData(inputData)
            .setInitialDelay(24, TimeUnit.HOURS)
            .addTag("plant_$plantId")
            .build()

        testWorkManager.enqueueUniqueWork(
            "watering_reminder_$plantId",
            ExistingWorkPolicy.REPLACE,
            request
        )
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @When("^he open water reminder scheduler screen for plant$")
    fun heOpenWaterReminderSchedulerScreenForPlant() {
        val args = Bundle().apply { putInt("plantId", plantId) }
        scenario = launchFragmentInHiltContainer<WateringReminderFragment>(fragmentArgs = args,navController = navController)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Then("^app should show reminder edit with existing detail$")
    fun appShouldShowReminderEditWithExistingDetail() {
        // Verify plant name
        onView(withId(R.id.tv_plant_name)).check(matches(withText(plantName)))
        // Verify reminder message
        onView(withId(R.id.et_reminder_message)).check(matches(withText(existingMessage)))
        // Verify reminder recurrence type
        onView(withId(R.id.btn_type_none)).check(matches(isChecked()))
        onView(withId(R.id.chip_group_days))
            .check(matches(hasCheckedChipId(View.NO_ID)))
        // Verify notification sound
        onView(withId(R.id.btn_select_sound)).check(matches(withText(existingSoundTitle)))
        
        // Verify reminder date formatted
        val expectedDate = reminderDate.format(DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.getDefault()))
        onView(withId(R.id.btn_select_date)).check(matches(withText(expectedDate)))
        
        // Verify reminder time formatted
        val expectedTime = reminderDate.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
        onView(withId(R.id.btn_select_time)).check(matches(withText(expectedTime)))
    }

    @When("^user change reminder \"([^\"]*)\"$")
    fun userChangeReminder(changeConfig: String) {
        when (changeConfig) {
            "message" -> {
                change = "message"
                onView(withId(R.id.et_reminder_message))
                    .perform(nestedScrollTo(),
                        replaceText(newMessage),
                        closeSoftKeyboard()
                    )
                Shadows.shadowOf(Looper.getMainLooper()).idle()
            }
            "recurrence" -> {
                change = "recurrence"
                scenario.onActivity { activity ->
                    activity.findViewById<MaterialButton>(R.id.btn_type_interval)
                        .performClick()
                }

                Shadows.shadowOf(Looper.getMainLooper()).idle()

                onView(withId(R.id.layout_fixed_interval))
                    .perform(nestedScrollTo(),click())
                Shadows.shadowOf(Looper.getMainLooper()).idle()

                onView(withText("Every 2 weeks"))
                    .inRoot(isPlatformPopup())
                    .perform(click())
                Shadows.shadowOf(Looper.getMainLooper()).idle()
            }
        }
    }

    @When("^select to save changes$")
    fun selectToSaveChanges() {
        onView(withId(R.id.btn_save_reminder))
            .perform(nestedScrollTo(),click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Then("^app should reschedule existing app according to changes$")
    fun appShouldRescheduleExistingAppAccordingToChanges() = runTest {
        val schedule = testDb.wateringScheduleDao().getScheduleFlow(plantId).first()
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        when (change) {
            "message" -> {
                // verify db changes
                assertThat(schedule).isNotNull()
                assertThat(schedule!!.alertSettings.message).isEqualTo(newMessage)

                // Verify WorkManager scheduling changes
                val workInfos = testWorkManager.getWorkInfosForUniqueWork("watering_reminder_$plantId").get()
                assertThat(workInfos.any { it.state == WorkInfo.State.ENQUEUED && it.tags.contains("plant_$plantId") }).isTrue()
            }
            "recurrence" -> {
                // verify db changes
                assertThat(schedule).isNotNull()
                assertThat(schedule!!.recurrence).isEqualTo(RecurrencePattern.FixedInterval(RecurrencePattern.WeekOffset.EVERY_TWO_WEEKS))

                // Verify WorkManager scheduling changes
                val workInfos = testWorkManager.getWorkInfosForUniqueWork("watering_reminder_$plantId").get()
                assertThat(workInfos.any { it.state == WorkInfo.State.ENQUEUED && it.tags.contains("plant_$plantId") }).isTrue()
            }
        }
    }
}
