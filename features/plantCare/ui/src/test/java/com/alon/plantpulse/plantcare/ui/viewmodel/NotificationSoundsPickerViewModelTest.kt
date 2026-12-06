package com.alon.plantpulse.plantcare.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.SavedStateHandle
import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.model.NotificationSound
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.alon.plantpulse.plantcare.application.usecase.GetNotificationSoundsUseCase
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationSoundsPickerViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()
    private val getNotificationSoundsUseCase: GetNotificationSoundsUseCase = mockk()
    
    private val sound1 = NotificationSound("uri_1", "Sound 1")
    private val sound2 = NotificationSound("uri_2", "Sound 2")
    private val allSounds = listOf(sound1, sound2)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `init should load sounds and mark initial selection from arguments`() = runTest {
        // Given
        val savedStateHandle = SavedStateHandle(mapOf("selected_uri" to "uri_2"))
        coEvery { getNotificationSoundsUseCase() } returns Result.Success(allSounds)

        // When
        val viewModel = NotificationSoundsPickerViewModel(getNotificationSoundsUseCase, savedStateHandle)

        // Then
        val state = viewModel.uiState.value
        assertThat(state?.isLoading).isFalse()
        assertThat(state?.sounds?.size).isEqualTo(2)
        assertThat(state?.sounds?.find { it.uri == "uri_2" }?.isSelected).isTrue()
        assertThat(state?.sounds?.find { it.uri == "uri_1" }?.isSelected).isFalse()
    }

    @Test
    fun `init should prioritize user selection from saved state over initial selection`() = runTest {
        // Given
        val savedStateHandle = SavedStateHandle(mapOf(
            "selected_uri" to "uri_1",
            "user_selected_uri" to "uri_2"
        ))
        coEvery { getNotificationSoundsUseCase() } returns Result.Success(allSounds)

        // When
        val viewModel = NotificationSoundsPickerViewModel(getNotificationSoundsUseCase, savedStateHandle)

        // Then
        val state = viewModel.uiState.value
        assertThat(state?.sounds?.find { it.uri == "uri_2" }?.isSelected).isTrue()
        assertThat(state?.sounds?.find { it.uri == "uri_1" }?.isSelected).isFalse()
    }

    @Test
    fun `selectSound should update selection and save to saved state handle`() = runTest {
        // Given
        val savedStateHandle = SavedStateHandle(mapOf("selected_uri" to "uri_1"))
        coEvery { getNotificationSoundsUseCase() } returns Result.Success(allSounds)
        val viewModel = NotificationSoundsPickerViewModel(getNotificationSoundsUseCase, savedStateHandle)

        // When
        viewModel.selectSound("uri_2")

        // Then
        val state = viewModel.uiState.value
        assertThat(state?.sounds?.find { it.uri == "uri_2" }?.isSelected).isTrue()
        assertThat(savedStateHandle.get<String>("user_selected_uri")).isEqualTo("uri_2")
    }

    @Test
    fun `getSelectedSound should return currently selected sound`() = runTest {
        // Given
        val savedStateHandle = SavedStateHandle(mapOf("selected_uri" to "uri_2"))
        coEvery { getNotificationSoundsUseCase() } returns Result.Success(allSounds)
        val viewModel = NotificationSoundsPickerViewModel(getNotificationSoundsUseCase, savedStateHandle)

        // When
        val selected = viewModel.getSelectedSound()

        // Then
        assertThat(selected?.uri).isEqualTo("uri_2")
        assertThat(selected?.title).isEqualTo("Sound 2")
    }

    @Test
    fun `load sounds failure should result in empty list`() = runTest {
        // Given
        val savedStateHandle = SavedStateHandle()
        coEvery { getNotificationSoundsUseCase() } returns Result.Failure(PlantCareError.Internal(Exception("Failed")))

        // When
        val viewModel = NotificationSoundsPickerViewModel(getNotificationSoundsUseCase, savedStateHandle)

        // Then
        val state = viewModel.uiState.value
        assertThat(state?.isLoading).isFalse()
        assertThat(state?.sounds).isEmpty()
    }
}
