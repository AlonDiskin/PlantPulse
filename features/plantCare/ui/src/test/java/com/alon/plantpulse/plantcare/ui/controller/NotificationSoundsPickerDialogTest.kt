package com.alon.plantpulse.plantcare.ui.controller

import android.os.Looper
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
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.Visibility
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alon.plantpulse.common.ui.HiltTestActivity
import com.alon.plantpulse.common.ui.launchFragmentInHiltContainer
import com.alon.plantpulse.plantcare.ui.R
import com.alon.plantpulse.plantcare.ui.model.NotificationUiState
import com.alon.plantpulse.plantcare.ui.model.NotificationsUiState
import com.alon.plantpulse.plantcare.ui.viewmodel.NotificationSoundsPickerViewModel
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.verify
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows
import org.robolectric.annotation.LooperMode

/**
 * Unit tests for [NotificationSoundsPickerDialog] using Robolectric.
 */
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
class NotificationSoundsPickerDialogTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()
    private lateinit var scenario: ActivityScenario<HiltTestActivity>
    private val mockViewModel: NotificationSoundsPickerViewModel = mockk(relaxed = true)
    private val uiStateLiveData = MutableLiveData<NotificationsUiState>()
    private val navController = TestNavHostController(ApplicationProvider.getApplicationContext()).apply {
        setViewModelStore(ViewModelStore())
        setGraph(R.navigation.plant_care_nav_graph)
        setCurrentDestination(R.id.notificationSoundsPickerDialog)
    }

    @Before
    fun setUp() {
        // Mocking ViewModel initialization 'by viewModels()'
        mockkConstructor(ViewModelLazy::class)
        every { anyConstructed<ViewModelLazy<ViewModel>>().value } returns mockViewModel

        every { mockViewModel.uiState } returns uiStateLiveData

        // Launch fragment under test
        scenario = launchFragmentInHiltContainer<NotificationSoundsPickerDialog>(navController = navController)
    }

    @Test
    fun `display available notification sounds`() {
        // Given
        val sounds = listOf(
            NotificationUiState("Sound 1", "uri1", isSelected = false),
            NotificationUiState("Sound 2", "uri2", isSelected = true)
        )

        // When
        uiStateLiveData.value = NotificationsUiState(sounds = sounds, isLoading = false)
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        onView(withText("Sound 1")).check(matches(isDisplayed()))
        onView(withText("Sound 2")).check(matches(isDisplayed()))
    }

    @Test
    fun `allow user to select a sound and update ui state when sound selected`() {
        // Given
        val sounds = listOf(NotificationUiState("Sound 1", "uri1", isSelected = false))
        uiStateLiveData.value = NotificationsUiState(sounds = sounds, isLoading = false)

        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // When
        onView(withText("Sound 1")).perform(click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        verify { mockViewModel.selectSound("uri1") }
    }

    @Test
    fun `when user confirm selection close dialog and return selected sound to reminder editor`() {
        // Given
        val selectedSound = NotificationUiState("Sound 2", "uri2", isSelected = true)
        every { mockViewModel.getSelectedSound() } returns selectedSound

        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // When
        onView(withId(R.id.btn_ok)).perform(click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        val savedStateHandle = navController.previousBackStackEntry?.savedStateHandle
        assertThat(savedStateHandle?.get<NotificationUiState>(NotificationSoundsPickerDialog.KEY_SELECTED_SOUND)).isEqualTo(selectedSound)
        
        scenario.onActivity { activity ->
            val fragment = activity.supportFragmentManager.fragments.find { it is NotificationSoundsPickerDialog }
            assertThat(fragment).isNull()
        }
    }

    @Test
    fun `when user cancel selection close dialog`() {
        // Given

        // When
        onView(withId(R.id.btn_cancel)).perform(click())
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        scenario.onActivity { activity ->
            val fragment = activity.supportFragmentManager.fragments.find { it is NotificationSoundsPickerDialog }
            assertThat(fragment).isNull()
        }
    }

    @Test
    fun `when loading show progress bar`() {
        // Given


        // When
        uiStateLiveData.value = NotificationsUiState(sounds = emptyList(), isLoading = true)
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        // Then
        onView(withId(R.id.progress_loading)).check(matches(isDisplayed()))
        onView(withId(R.id.rv_sounds)).check(matches(withEffectiveVisibility(Visibility.GONE)))
    }
}
