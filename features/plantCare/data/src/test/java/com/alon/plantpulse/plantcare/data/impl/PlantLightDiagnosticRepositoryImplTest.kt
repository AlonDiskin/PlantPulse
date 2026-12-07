package com.alon.plantpulse.plantcare.data.impl

import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.model.LightStatus
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.alon.plantpulse.plantcare.application.model.PlantLightDiagnostic
import com.alon.plantpulse.plantcare.data.local.dao.PlantLightDiagnosticDao
import com.alon.plantpulse.plantcare.data.local.entity.toLocal
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [PlantLightDiagnosticRepositoryImpl].
 */
class PlantLightDiagnosticRepositoryImplTest {

    private val plantLightDiagnosticDao: PlantLightDiagnosticDao = mockk()
    private lateinit var repository: PlantLightDiagnosticRepositoryImpl

    @Before
    fun setUp() {
        repository = PlantLightDiagnosticRepositoryImpl(plantLightDiagnosticDao)
    }

    @Test
    fun `save should return success when dao insert succeeds`() = runTest {
        // Given
        val diagnostic = PlantLightDiagnostic(
            id = 1,
            lux = 1000f,
            status = LightStatus.SUFFICIENT
        )
        coEvery { plantLightDiagnosticDao.insert(any()) } returns Unit

        // When
        val result = repository.save(diagnostic)

        // Then
        assertThat(result).isInstanceOf(Result.Success::class.java)
        coVerify(exactly = 1) { plantLightDiagnosticDao.insert(diagnostic.toLocal()) }
    }

    @Test
    fun `save should return failure when dao insert throws exception`() = runTest {
        // Given
        val diagnostic = PlantLightDiagnostic(
            id = 1,
            lux = 1000f,
            status = LightStatus.SUFFICIENT
        )
        val exception = RuntimeException("Insert failed")
        coEvery { plantLightDiagnosticDao.insert(any()) } throws exception

        // When
        val result = repository.save(diagnostic)

        // Then
        assertThat(result).isInstanceOf(Result.Failure::class.java)
        val error = (result as Result.Failure).error
        assertThat(error).isInstanceOf(PlantCareError.Internal::class.java)
        assertThat((error as PlantCareError.Internal).error).isEqualTo(exception)
    }
}
