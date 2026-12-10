package com.alon.plantpulse.usergarden.application

import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.usergarden.api.PlantCareStatsData
import com.alon.plantpulse.usergarden.api.PlantCareStatsDataProvider
import com.alon.plantpulse.usergarden.application.interfaces.PlantRepository
import com.alon.plantpulse.usergarden.application.model.PlantCareStatsDto
import com.alon.plantpulse.usergarden.application.model.UserGardenError
import com.alon.plantpulse.usergarden.application.model.toUserPlantDetailDto
import com.alon.plantpulse.usergarden.application.usecase.GetUserPlantDataUseCase
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class GetUserPlantDataUseCaseTest {

    // Test subject
    private lateinit var useCase: GetUserPlantDataUseCase

    // Collaborators
    private val plantRepo: PlantRepository = mockk()
    private val plantCareStatsDataProvider: PlantCareStatsDataProvider = mockk()

    @BeforeEach
    fun setUp() {
        useCase = GetUserPlantDataUseCase(plantRepo, plantCareStatsDataProvider)
    }

    @Test
    fun returnSuccessResult_WhenExecuted_AndRepoLoadPlant_WithPlantCareStats() = runTest {
        // Given use case is created, and a user plant id
        val id = 1
        val plant = createPlantEntity(1, "Rose", "Rosa", "url1")
        val repoResult = Result.Success(plant)
        val statsData = PlantCareStatsData(lastLightDiagnosticStatus = "SUFFICIENT", hasWateringReminder = true)
        val expectedStatsDto = PlantCareStatsDto(lastLightDiagnosticStatus = "SUFFICIENT", hasWateringReminder = true)
        val expectedResult = Result.Success(plant.toUserPlantDetailDto(expectedStatsDto))

        coEvery { plantRepo.getUserPlant(id) } returns repoResult
        coEvery { plantCareStatsDataProvider.providePlantCareStatsData(id) } returns statsData

        // When use case is invoked with the user plant id
        val actual = useCase(id)

        // Then use case should return loaded plant result from plant repository with care stats
        coVerify(exactly = 1) { plantRepo.getUserPlant(id) }
        coVerify(exactly = 1) { plantCareStatsDataProvider.providePlantCareStatsData(id) }
        assertThat(actual).isEqualTo(expectedResult)
    }

    @Test
    fun returnFailureResult_WhenExecuted_AndRepoPlantLoadFail() = runTest {
        // Given use case is created, and a user plant id
        val id = 1
        val error = UserGardenError.Internal(mockk())
        val repoResult = Result.Failure(error)
        val expectedResult = repoResult

        coEvery { plantRepo.getUserPlant(id) } returns repoResult

        // When use case is invoked with the user plant id
        val actual = useCase(id)

        // Then use case should return loaded plant result from plant repository
        coVerify(exactly = 1) { plantRepo.getUserPlant(id) }
        assertThat(actual).isEqualTo(expectedResult)
    }
}
