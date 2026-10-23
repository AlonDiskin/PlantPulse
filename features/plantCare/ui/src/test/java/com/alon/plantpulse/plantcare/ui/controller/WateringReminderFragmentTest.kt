package com.alon.plantpulse.plantcare.ui.controller

import android.os.Looper
import android.view.View
import android.widget.EditText
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelLazy
import androidx.lifecycle.ViewModelStore
import androidx.navigation.testing.TestNavHostController
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.RootMatchers.isPlatformPopup
import androidx.test.espresso.matcher.ViewMatchers
import androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isNotEnabled
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alon.plantpulse.common.ui.HiltTestActivity
import com.alon.plantpulse.common.ui.launchFragmentInHiltContainer
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.alon.plantpulse.plantcare.ui.R
import com.alon.plantpulse.plantcare.ui.model.FixedRecurrenceInterval
import com.alon.plantpulse.plantcare.ui.model.NotificationUiState
import com.alon.plantpulse.plantcare.ui.model.RecurrenceType
import com.alon.plantpulse.plantcare.ui.model.WateringReminderEditUiState
import com.alon.plantpulse.plantcare.ui.model.WateringReminderStatusUiState
import com.alon.plantpulse.plantcare.ui.viewmodel.WateringReminderViewModel
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.verify
import org.hamcrest.Matchers.allOf
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows
import org.robolectric.annotation.LooperMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * Unit tests for [WateringReminderFragment] verifying its core behavior.
 */
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
class WateringReminderFragmentTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    // Activity scenario to host fragment under test.
    private lateinit var scenario: ActivityScenario<HiltTestActivity>

    // Collaborators
    private val mockViewModel: WateringReminderViewModel = mockk(relaxed = true)
    private val uiStateLiveData = MutableLiveData<WateringReminderEditUiState>()
    private val statusUiStateLiveData = MutableLiveData<WateringReminderStatusUiState>()

    private val navController = TestNavHostController(ApplicationProvider.getApplicationContext()).apply {
        setViewModelStore(ViewModelStore())
        setGraph(R.navigation.plant_care_nav_graph)
        setCurrentDestination(R.id.wateringReminderFragment)
    }

    private val defaultEditState = WateringReminderEditUiState(
        plantName = "Snake Plant",
        customMessage = "Water me!",
        recommendedWatering = "Every 14 days",
        selectedDate = LocalDate.now(),
        selectedTime = LocalTime.NOON,
        recurrenceType = RecurrenceType.NONE,
        selectedWeeklyRoutine = emptySet(),
        selectedFixedInterval = FixedRecurrenceInterval.EVERY_WEEK,
        selectedSoundTitle = "Droplet",
        selectedSoundUri = "uri_droplet"
    )

    @Before
    fun setUp() {
        // Stub view model creation with test mock
        mockkConstructor(ViewModelLazy::class)
        every { anyConstructed<ViewModelLazy<ViewModel>>().value } returns mockViewModel

        // Stub the LiveData members
        every { mockViewModel.editUiState } returns uiStateLiveData
        every { mockViewModel.statusUiState } returns statusUiStateLiveData

        uiStateLiveData.value = defaultEditState
        statusUiStateLiveData.value = WateringReminderStatusUiState(isLoading = false)

        // Launch fragment under test
        scenario = launchFragmentInHiltContainer<WateringReminderFragment>(navController = navController)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `show current reminder state`() {
        // Given
        val newState = defaultEditState.copy(plantName = "Updated Plant", customMessage = "New Message")

        // When
        scenario.onActivity {
            uiStateLiveData.value = newState
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        onView(withId(R.id.tv_plant_name)).check(matches(withText("Updated Plant")))
        onView(withId(R.id.et_reminder_message)).check(matches(withText("New Message")))
    }

    @Test
    fun `update reminder state when user change custom message`() {
        // When
        onView(withId(R.id.et_reminder_message)).perform(replaceText("Don't forget!"))
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        verify { mockViewModel.updateMessage("Don't forget!") }
    }

    @Test
    fun `show date picker and update reminder when user select reminder date`() {
        // Given
        val expectedDate = LocalDate.now().withDayOfMonth(10)

        // When
        onView(withId(R.id.btn_select_date)).perform(click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        scenario.onActivity { activity ->
            val fragment = activity.supportFragmentManager.findFragmentByTag("DATE_PICKER")
            assertThat(fragment).isNotNull()
        }

        // When
        onView(withText("10"))
            .inRoot(isDialog())
            .perform(click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        onView(withId(com.google.android.material.R.id.confirm_button))
            .inRoot(isDialog())
            .perform(click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        verify { mockViewModel.updateReminderDate(expectedDate) }
    }

    @Test
    fun `show time picker and update reminder when user select reminder time`() {
        // Given
        val expectedTime = LocalTime.of(14,0)

        // When
        onView(withId(R.id.btn_select_time)).perform(click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        scenario.onActivity { activity ->
            val fragment = activity.supportFragmentManager.findFragmentByTag("TIME_PICKER")
            assertThat(fragment).isNotNull()
        }

        // When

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
            .perform(replaceText("14"))
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // confirm selection
        onView(withId(com.google.android.material.R.id.material_timepicker_ok_button))
            .inRoot(isDialog())
            .perform(forceClick())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        verify { mockViewModel.updateReminderTime(expectedTime) }
    }

    @Test
    fun `update reminder state when user select reminder type`() {
        // When
        onView(withId(R.id.btn_type_routine))
            .perform(nestedScrollTo(),click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        verify { mockViewModel.updateRecurrenceType(RecurrenceType.ROUTINE) }

        // When
        onView(withId(R.id.btn_type_interval))
            .perform(nestedScrollTo(),click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        verify { mockViewModel.updateRecurrenceType(RecurrenceType.INTERVAL) }
    }

    @Test
    fun `update reminder state when user select reminder repeat week days`() {
        // When
        // Assuming Monday is the first chip
        onView(withText("M")).perform(nestedScrollTo(),click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        verify { mockViewModel.updateWeeklyRoutine(setOf(DayOfWeek.MONDAY)) }
    }

    @Test
    fun `update reminder state when user select reminder fixed interval weeks`() {
        // When
        onView(withId(R.id.layout_fixed_interval)).perform(nestedScrollTo(),click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Selecting "Every 2 weeks" (second item)
        onView(withText("Every 2 weeks"))
            .inRoot(isPlatformPopup())
            .perform(click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        verify { mockViewModel.updateFixedInterval(FixedRecurrenceInterval.EVERY_TWO_WEEKS) }
    }

    @Test
    fun `open notification sound picker when user select reminder sound`() {
        // When
        onView(withId(R.id.btn_select_sound)).perform(nestedScrollTo(),click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        assertThat(navController.currentDestination?.id).isEqualTo(R.id.notificationSoundsPickerDialog)
    }

    @Test
    fun `update reminder state when user select reminder notification sound`() {
        // Given
        val handle = navController.currentBackStackEntry?.savedStateHandle
        val selectedSound = NotificationUiState("Sound 2", "uri2")

        // When
        scenario.onActivity {
            handle?.set(NotificationSoundsPickerDialog.KEY_SELECTED_SOUND, selectedSound)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        verify { mockViewModel.updateSound(selectedSound.title, selectedSound.uri) }
    }

    @Test
    fun `schedule reminder when user confirm reminder`() {
        // When
        onView(withId(R.id.btn_save_reminder)).perform(nestedScrollTo(),click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        verify { mockViewModel.scheduleReminder() }
    }

    @Test
    fun `dismiss reminder and navigate back when user cancel reminder`() {
        // Given
        statusUiStateLiveData.value = WateringReminderStatusUiState(isScheduled = true)
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // When
        onView(withId(R.id.btn_cancel_reminder)).perform(nestedScrollTo(),click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        verify { mockViewModel.cancelReminder() }

        // When
        statusUiStateLiveData.value = WateringReminderStatusUiState(isRescheduled = true)
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        assertThat(navController.currentDestination?.id).isEqualTo(R.id.plantCareDialog)
    }

    @Test
    fun `disable editing when reminder is scheduled or loaded`() {
        // When
        statusUiStateLiveData.value = WateringReminderStatusUiState(isLoading = true)
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        scenario.onActivity { activity ->
            val root = activity.findViewById<View>(R.id.root)
            assertThat(root.isEnabled).isFalse()
        }

        // When
        statusUiStateLiveData.value = WateringReminderStatusUiState(isLoading = false, isRescheduling = true)
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        scenario.onActivity { activity ->
            val root = activity.findViewById<View>(R.id.root)
            assertThat(root.isEnabled).isFalse()
        }
    }

    @Test
    fun `disable reminder canceling when reminder is not scheduled`() {
        // When
        statusUiStateLiveData.value = WateringReminderStatusUiState(isScheduled = false)
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        onView(withId(R.id.btn_cancel_reminder)).check(matches(isNotEnabled()))
    }

    @Test
    fun `show feature error message when internal error raised`() {
        // When
        statusUiStateLiveData.value = WateringReminderStatusUiState(
            error = PlantCareError.Internal(Exception("Internal error"))
        )
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        onView(withText(R.string.error_message_internal_error)).check(matches(isDisplayed()))
    }

    @Test
    fun `show missing reminder message error message when EmptyReminderMessage raised`() {
        // When
        statusUiStateLiveData.value = WateringReminderStatusUiState(
            error = PlantCareError.EmptyReminderMessage
        )
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        onView(withText(R.string.error_message_empty_reminder_message)).check(matches(isDisplayed()))
    }
}
