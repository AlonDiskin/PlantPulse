package com.alon.plantpulse.plantcare.application.usecase

import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.interfaces.PlantLightDiagnosticRepository
import com.alon.plantpulse.plantcare.application.model.LightStatus
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.alon.plantpulse.plantcare.application.model.PlantLightDiagnostic
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

/**
 * Unit tests for [SaveLightDiagnosticUseCase] using JUnit 5 and MockK.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SaveLightDiagnosticUseCaseTest {

    private val repository: PlantLightDiagnosticRepository = mockk()
    private val useCase = SaveLightDiagnosticUseCase(repository)

    private val diagnostic = PlantLightDiagnostic(
        id = 1,
        lux = 500f,
        status = LightStatus.SUFFICIENT
    )

    @Test
    fun `invoke should call repository saveDiagnostic and return success when repository succeeds`() = runTest {
        // Given
        coEvery { repository.save(diagnostic) } returns Result.Success(Unit)

        // When
        val result = useCase(diagnostic)

        // Then
        assertThat(result).isEqualTo(Result.Success(Unit))
        coVerify(exactly = 1) { repository.save(diagnostic) }
    }

    @Test
    fun `invoke should return failure when repository fails`() = runTest {
        // Given
        val error = PlantCareError.Internal(Exception("Data persistence error"))
        coEvery { repository.save(diagnostic) } returns Result.Failure(error)

        // When
        val result = useCase(diagnostic)

        // Then
        assertThat(result).isEqualTo(Result.Failure(error))
        coVerify(exactly = 1) { repository.save(diagnostic) }
    }
}
