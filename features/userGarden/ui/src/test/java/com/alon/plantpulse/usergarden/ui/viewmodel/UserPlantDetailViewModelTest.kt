package com.alon.plantpulse.usergarden.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.Observer
import androidx.lifecycle.SavedStateHandle
import com.alon.plantpulse.usergarden.application.model.UnitSystemDto
import com.alon.plantpulse.usergarden.application.model.UserGardenError
import com.alon.plantpulse.usergarden.application.model.UserPlantDetailDto
import com.alon.plantpulse.usergarden.domain.GerminationSoilTemp
import com.alon.plantpulse.usergarden.domain.MatureHeight
import io.mockk.every
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import com.alon.plantpulse.usergarden.application.usecase.DeleteUserPlantUseCase
import com.alon.plantpulse.usergarden.application.usecase.GetUserPlantDataUseCase
import com.alon.plantpulse.usergarden.ui.model.UserPlantDeleteUiState
import com.alon.plantpulse.usergarden.ui.model.UserPlantDetailUiState
import com.alon.plantpulse.common.application.Result
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.mockk.coVerify
import org.robolectric.annotation.LooperMode

/**
 * Unit tests for [UserPlantDetailViewModel].
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
class UserPlantDetailViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = StandardTestDispatcher()
    
    // Collaborators
    private val mockGetUserPlantDataUseCase = mockk<GetUserPlantDataUseCase>()
    private val mockDeleteUserPlantUseCase = mockk<DeleteUserPlantUseCase>()
    private val detailObserver = mockk<Observer<UserPlantDetailUiState>>(relaxed = true)
    private val deleteObserver = mockk<Observer<UserPlantDeleteUiState>>(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadUserPlant_WhenCreated_AndUpdateUiState() = runTest {
        // Given a stub UserPlantDetailDto
        val plantId = 1
        val dto = UserPlantDetailDto(
            id = plantId,
            commonName = "Monstera",
            scientificName = "Monstera deliciosa",
            category = null,
            imageUrl = "url",
            subcategory = "Aroid",
            daysToGermination = null,
            daysToMaturity = null,
            germinationSoilTemp = null,
            matureHeight = null,
            matureWidth = null,
            bloomSeason = null,
            rowSpacing = null,
            sunCare = null,
            waterCare = null,
            directions = "Indirect light",
            unitSystem = UnitSystemDto.METRIC
        )
        every { mockGetUserPlantDataUseCase(plantId) } returns flowOf(Result.Success(dto))
        val savedStateHandle = SavedStateHandle(mapOf("plantId" to plantId))

        // When view model is created
        val viewModel = UserPlantDetailViewModel(mockGetUserPlantDataUseCase, mockDeleteUserPlantUseCase, savedStateHandle)
        viewModel.uiState.observeForever(detailObserver)
        
        testDispatcher.scheduler.advanceUntilIdle()

        // Then view model should invoke GetUserPlantDataUseCase to load the plant dto
        verify { mockGetUserPlantDataUseCase(plantId) }

        // And set mapped UserPlantDetailUiState to an observable live data in the view model
        val state = viewModel.uiState.value
        assertThat(state).isNotNull()
        assertThat(state?.commonName).isEqualTo("Monstera")
        assertThat(state?.scientificName).isEqualTo("Monstera deliciosa")
        
        verify { detailObserver.onChanged(any()) }
        
        viewModel.uiState.removeObserver(detailObserver)
    }

    @Test
    fun `given a shown plant, when the unit system changes, then the ui state is updated`() = runTest {
        // Given a view model that has shown the plant in metric units
        val plantId = 1
        val metric = UserPlantDetailDto(
            id = plantId,
            commonName = "Monstera",
            scientificName = "Monstera deliciosa",
            category = null,
            imageUrl = "url",
            subcategory = "Aroid",
            daysToGermination = null,
            daysToMaturity = null,
            germinationSoilTemp = GerminationSoilTemp(21, 27),
            matureHeight = MatureHeight(60, 90),
            matureWidth = null,
            bloomSeason = null,
            rowSpacing = null,
            sunCare = null,
            waterCare = null,
            directions = "Indirect light",
            unitSystem = UnitSystemDto.METRIC
        )
        val imperial = metric.copy(
            germinationSoilTemp = GerminationSoilTemp(70, 81),
            matureHeight = MatureHeight(24, 35),
            unitSystem = UnitSystemDto.IMPERIAL
        )
        val results = MutableSharedFlow<Result<UserPlantDetailDto, UserGardenError>>(replay = 1)
        results.emit(Result.Success(metric))
        every { mockGetUserPlantDataUseCase(plantId) } returns results
        val viewModel = UserPlantDetailViewModel(
            mockGetUserPlantDataUseCase,
            mockDeleteUserPlantUseCase,
            SavedStateHandle(mapOf("plantId" to plantId))
        )
        testDispatcher.scheduler.advanceUntilIdle()
        assertThat(viewModel.uiState.value?.soilTemp).isEqualTo("21-27°C")

        // When the use case emits the plant in imperial units
        results.emit(Result.Success(imperial))
        testDispatcher.scheduler.advanceUntilIdle()

        // Then the ui state shows the imperial values
        assertThat(viewModel.uiState.value?.soilTemp).isEqualTo("70-81°F")
        assertThat(viewModel.uiState.value?.matureHeight).isEqualTo("24-35 in")
    }

    @Test
    fun deletePlantFromUserGarden_WhenRequestedByView() = runTest {
        // Given a view model with a plant id
        val plantId = 1

        every { mockGetUserPlantDataUseCase(plantId) } returns flowOf(Result.Failure(mockk(relaxed = true)))
        coEvery { mockDeleteUserPlantUseCase(plantId) } returns Result.Success(Unit)
        
        val savedStateHandle = SavedStateHandle(mapOf("plantId" to plantId))
        val viewModel = UserPlantDetailViewModel(mockGetUserPlantDataUseCase, mockDeleteUserPlantUseCase, savedStateHandle)
        viewModel.deleteUiState.observeForever(deleteObserver)

        // When view model is invoked by view to delete the plant
        viewModel.deletePlant()
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then view model should invoke DeleteUserPlantUseCase to delete the plant
        coVerify { mockDeleteUserPlantUseCase(plantId) }
        
        // When plant is deleted successfully, view model should update UserPlantDeleteUiState
        verify { deleteObserver.onChanged(UserPlantDeleteUiState.Success) }
        
        viewModel.deleteUiState.removeObserver(deleteObserver)
    }
}
