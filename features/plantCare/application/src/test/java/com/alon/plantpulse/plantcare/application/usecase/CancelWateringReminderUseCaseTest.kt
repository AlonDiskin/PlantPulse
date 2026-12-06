package com.alon.plantpulse.plantcare.application.usecase

import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.interfaces.ReminderRepository
import com.alon.plantpulse.plantcare.application.interfaces.ReminderSchedulerGateway
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

/**
 * Unit tests for [CancelWateringReminderUseCase] using JUnit 5.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CancelWateringReminderUseCaseTest {

    private val repository: ReminderRepository = mockk()
    private val schedulerGateway: ReminderSchedulerGateway = mockk()
    private val testDispatcher = UnconfinedTestDispatcher()
    private val useCase = CancelWateringReminderUseCase(
        repository,
        schedulerGateway,
        testDispatcher
    )

    private val plantId = 1

    @Test
    fun `invoke should remove schedule and then cancel reminder when both succeed`() = runTest {
        // Given
        coEvery { repository.removeSchedule(plantId) } returns Result.Success(Unit)
        coEvery { schedulerGateway.cancelReminder(plantId) } returns Result.Success(Unit)

        // When
        val result = useCase(plantId)

        // Then
        assertThat(result).isInstanceOf(Result.Success::class.java)
        coVerify(exactly = 1) { repository.removeSchedule(plantId) }
        coVerify(exactly = 1) { schedulerGateway.cancelReminder(plantId) }
    }

    @Test
    fun `invoke should return failure and not cancel reminder when repository fails`() = runTest {
        // Given
        val error = PlantCareError.Internal(Exception("DB error"))
        coEvery { repository.removeSchedule(plantId) } returns Result.Failure(error)

        // When
        val result = useCase(plantId)

        // Then
        assertThat(result).isEqualTo(Result.Failure(error))
        coVerify(exactly = 1) { repository.removeSchedule(plantId) }
        coVerify(exactly = 0) { schedulerGateway.cancelReminder(any()) }
    }

    @Test
    fun `invoke should return gateway failure when cancellation fails after repository succeeds`() = runTest {
        // Given
        val error = PlantCareError.Internal(Exception("Cancellation error"))
        coEvery { repository.removeSchedule(plantId) } returns Result.Success(Unit)
        coEvery { schedulerGateway.cancelReminder(plantId) } returns Result.Failure(error)

        // When
        val result = useCase(plantId)

        // Then
        assertThat(result).isEqualTo(Result.Failure(error))
        coVerify(exactly = 1) { repository.removeSchedule(plantId) }
        coVerify(exactly = 1) { schedulerGateway.cancelReminder(plantId) }
    }
}
