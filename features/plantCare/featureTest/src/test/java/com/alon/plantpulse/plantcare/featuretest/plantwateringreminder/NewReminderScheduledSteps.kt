package com.alon.plantpulse.plantcare.featuretest.plantwateringreminder

import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import android.widget.EditText
import androidx.lifecycle.ViewModelStore
import androidx.navigation.testing.TestNavHostController
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers
import androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom
import androidx.test.espresso.matcher.ViewMatchers.isChecked
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import com.alon.plantpule.plantcare.device.ReminderSchedulerGatewayImpl
import com.alon.plantpulse.common.ui.HiltTestActivity
import com.alon.plantpulse.common.ui.launchFragmentInHiltContainer
import com.alon.plantpulse.plantcare.api.PlantCareData
import com.alon.plantpulse.plantcare.api.PlantCareDataProvider
import com.alon.plantpulse.plantcare.api.PlantLight
import com.alon.plantpulse.plantcare.api.PlantWatering
import com.alon.plantpulse.plantcare.application.model.RecurrencePattern
import com.alon.plantpulse.plantcare.featuretest.di.PlantCareTestDatabase
import com.alon.plantpulse.plantcare.featuretest.util.forceClick
import com.alon.plantpulse.plantcare.featuretest.util.nestedScrollTo
import com.alon.plantpulse.plantcare.ui.R
import com.alon.plantpulse.plantcare.ui.controller.WateringReminderFragment
import com.google.common.truth.Truth.assertThat
import com.mauriciotogneri.greencoffee.GreenCoffeeSteps
import com.mauriciotogneri.greencoffee.annotations.Given
import com.mauriciotogneri.greencoffee.annotations.Then
import com.mauriciotogneri.greencoffee.annotations.When
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.hamcrest.Matchers.allOf
import org.robolectric.Shadows
import java.time.LocalTime

class NewReminderScheduledSteps(
    private val mockProvider: PlantCareDataProvider,
    private val testDb: PlantCareTestDatabase,
    private val mockWorkManager: WorkManager
) : GreenCoffeeSteps() {

    private val plantId = 102
    private lateinit var scenario: ActivityScenario<HiltTestActivity>
    private val defaultSoundUri = Uri.parse("content://settings/system/notification_sound")
    private val defaultSoundTitle = "Default Sound"
    private val navController = TestNavHostController(ApplicationProvider.getApplicationContext()).apply {
        setViewModelStore(ViewModelStore())
        setGraph(R.navigation.plant_care_nav_graph)
        setCurrentDestination(R.id.wateringReminderFragment)
    }
    private lateinit var message: String
    private val time = LocalTime.of(12,0)

    init {
        // Force initialization of RingtoneManager before mocking to avoid
        // the static initializer being recorded in 'every' blocks.
        Class.forName("android.media.RingtoneManager")
        // Mocking static RingtoneManager as seen in NotificationSoundRepositoryImplTest
        mockkStatic(RingtoneManager::class)
        val mockRingtone = mockk<Ringtone>()
        every { RingtoneManager.getActualDefaultRingtoneUri(any(), RingtoneManager.TYPE_NOTIFICATION) } returns defaultSoundUri
        every { RingtoneManager.getRingtone(any(), defaultSoundUri) } returns mockRingtone
        every { mockRingtone.getTitle(any()) } returns defaultSoundTitle
    }

    @Given("^user has a plant in his garden$")
    fun userHasAPlantInHisGarden() = runTest {
        coEvery { mockProvider.providePlantCareData(plantId) } returns PlantCareData(
            id = plantId,
            commonName = "Snake Plant",
            light = PlantLight.PARTIAL,
            watering = PlantWatering.LOW
        )
    }

    @Given("^plant has no existing reminder$")
    fun plantHasNoExistingReminder() = runTest{
        testDb.wateringScheduleDao().deleteSchedule(plantId)
    }

    @When("^he open water reminder scheduler screen for plant$")
    fun heOpenWaterReminderSchedulerScreenForPlant() {
        val args = Bundle().apply { putInt("plantId", plantId) }
        scenario = launchFragmentInHiltContainer<WateringReminderFragment>(
            fragmentArgs = args,navController = navController
        )
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Then("^app should show empty reminder editing fields$")
    fun appShouldShowEmptyReminderEditingFields() {
        onView(withId(R.id.et_reminder_message)).check(matches(withText("")))
        onView(withId(R.id.btn_type_none)).check(matches(isChecked()))
    }

    @When("^user select to create a reminder withe the message '([^']*)'$")
    fun userSelectToCreateAReminderWithTheMessage(message: String) {
        this.message = message
        onView(withId(R.id.et_reminder_message)).perform(replaceText(message), closeSoftKeyboard())
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @When("^with repetition of once a week, at 12:00$")
    fun withRepetitionOfOnceAWeekStartingFromTodayAt1400() {
        // Select 12:00 via time picker
        onView(withId(R.id.btn_select_time)).perform(click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        scenario.onActivity { activity ->
            val fragment = activity.supportFragmentManager.findFragmentByTag("TIME_PICKER")
            assertThat(fragment).isNotNull()
        }

        // select minute
        onView(withId(com.google.android.material.R.id.material_minute_text_input))
            .inRoot(isDialog())
            .perform(click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        onView(
            allOf(
                isAssignableFrom(EditText::class.java),
                isDescendantOfA(withId(com.google.android.material.R.id.material_minute_text_input)),
                withEffectiveVisibility(ViewMatchers.Visibility.VISIBLE)
            )
        )
            .inRoot(isDialog())
            .perform(replaceText("00"))
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // select hour
        onView(withId(com.google.android.material.R.id.material_hour_text_input))
            .inRoot(isDialog())
            .perform(click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        onView(
            allOf(
                isAssignableFrom(EditText::class.java),
                isDescendantOfA(withId(com.google.android.material.R.id.material_hour_text_input)),
                isDisplayed()
            )
        )
            .inRoot(isDialog())
            .perform(replaceText("12"))
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // confirm selection
        onView(withId(com.google.android.material.R.id.material_timepicker_ok_button))
            .inRoot(isDialog())
            .perform(forceClick())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Select Interval recurrence
        onView(withId(R.id.btn_type_interval)).perform(nestedScrollTo(),click())

        // Select "Every week" interval from dropdown
        onView(withId(R.id.actv_week_offset)).perform(nestedScrollTo(),click())
        onView(withText("Every week")).perform(nestedScrollTo(),click())
    }

    @When("^with device default notification sound$")
    fun withDeviceDefaultNotificationSound() {
        // Verify default sound title is displayed
        onView(withId(R.id.btn_select_sound)).check(matches(withText(defaultSoundTitle)))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @When("^select to schedule reminder$")
    fun selectToScheduleReminder() {
        onView(withId(R.id.btn_save_reminder)).perform(nestedScrollTo(),click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Then("^app should schedule watering reminder according to user selected configuration$")
    fun appShouldScheduleWateringReminderAccordingToUserSelectedConfiguration() = runTest {
        val slot = slot<PeriodicWorkRequest>()
        val schedule = testDb.wateringScheduleDao().getScheduleFlow(plantId).first()

        // Verify database persistence
        assertThat(schedule).isNotNull()
        assertThat(schedule!!.alertSettings.message).isEqualTo(message)
        assertThat(schedule.alertSettings.sound.uriString).isEqualTo(defaultSoundUri.toString())
        assertThat(schedule.alertSettings.sound.title).isEqualTo(defaultSoundTitle)
        assertThat(schedule.recurrence).isInstanceOf(RecurrencePattern.FixedInterval::class.java)
        assertThat(schedule.triggerDateTime.toLocalTime()).isEqualTo(time)

        // Verify WorkManager scheduling
        verify { mockWorkManager.enqueueUniquePeriodicWork(any(), any(), capture(slot)) }

        val request = slot.captured
        val inputData = request.workSpec.input

        assertThat(inputData.getString(ReminderSchedulerGatewayImpl.KEY_SOUND_URI)).isEqualTo(defaultSoundUri.toString())
        assertThat(inputData.getInt(ReminderSchedulerGatewayImpl.KEY_PLANT_ID,0)).isEqualTo(plantId)
        assertThat(inputData.getString(ReminderSchedulerGatewayImpl.KEY_MESSAGE)).isEqualTo(message)
        assertThat(inputData.getString(ReminderSchedulerGatewayImpl.KEY_PLANT_NAME)).isEqualTo("Snake Plant")
    }
}
