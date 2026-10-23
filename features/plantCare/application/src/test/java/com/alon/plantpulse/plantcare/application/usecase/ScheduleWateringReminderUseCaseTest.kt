package com.alon.plantpulse.plantcare.application.usecase

import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.interfaces.ReminderRepository
import com.alon.plantpulse.plantcare.application.interfaces.ReminderSchedulerGateway
import com.alon.plantpulse.plantcare.application.model.AlertSettings
import com.alon.plantpulse.plantcare.application.model.NotificationSound
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.alon.plantpulse.plantcare.application.model.RecurrencePattern
import com.alon.plantpulse.plantcare.application.model.WateringSchedule
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

/**
 * Unit tests for [ScheduleWateringReminderUseCase] using JUnit 5.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ScheduleWateringReminderUseCaseTest {

    private val repository: ReminderRepository = mockk()
    private val schedulerGateway: ReminderSchedulerGateway = mockk()
    private val testDispatcher = UnconfinedTestDispatcher()
    private val useCase = ScheduleWateringReminderUseCase(
        repository,
        schedulerGateway,
        testDispatcher
    )

    private val schedule = WateringSchedule(
        plantId = 1,
        plantName = "Fern",
        triggerDateTime = LocalDateTime.now().plusDays(1),
        recurrence = RecurrencePattern.None,
        alertSettings = AlertSettings(
            message = "Time to water your Fern!",
            sound = NotificationSound("uri","title")
        )
    )

    @Test
    fun `invoke should save schedule and then schedule reminder when both succeed`() = runTest {
        // Given
        coEvery { repository.saveSchedule(schedule) } returns Result.Success(Unit)
        coEvery { schedulerGateway.scheduleReminder(schedule) } returns Result.Success(Unit)

        // When
        val result = useCase(schedule)

        // Then
        assertThat(result).isInstanceOf(Result.Success::class.java)
        coVerify(exactly = 1) { repository.saveSchedule(schedule) }
        coVerify(exactly = 1) { schedulerGateway.scheduleReminder(schedule) }
    }

    @Test
    fun `invoke should return EmptyReminderMessage failure when message is blank`() = runTest {
        // Given
        val emptyMessageSchedule = schedule.copy(
            alertSettings = schedule.alertSettings.copy(message = "")
        )

        // When
        val result = useCase(emptyMessageSchedule)

        // Then
        assertThat(result).isEqualTo(Result.Failure(PlantCareError.EmptyReminderMessage))
        coVerify(exactly = 0) { repository.saveSchedule(any()) }
        coVerify(exactly = 0) { schedulerGateway.scheduleReminder(any()) }
    }

    @Test
    fun `invoke should return failure and not schedule reminder when repository fails`() = runTest {
        // Given
        val error = PlantCareError.Internal(Exception("DB error"))
        coEvery { repository.saveSchedule(schedule) } returns Result.Failure(error)

        // When
        val result = useCase(schedule)

        // Then
        assertThat(result).isEqualTo(Result.Failure(error))
        coVerify(exactly = 1) { repository.saveSchedule(schedule) }
        coVerify(exactly = 0) { schedulerGateway.scheduleReminder(any()) }
    }

    @Test
    fun `invoke should return gateway failure when scheduling fails after repository succeeds`() = runTest {
        // Given
        val error = PlantCareError.Internal(Exception("Scheduling error"))
        coEvery { repository.saveSchedule(schedule) } returns Result.Success(Unit)
        coEvery { schedulerGateway.scheduleReminder(schedule) } returns Result.Failure(error)

        // When
        val result = useCase(schedule)

        // Then
        assertThat(result).isEqualTo(Result.Failure(error))
        coVerify(exactly = 1) { repository.saveSchedule(schedule) }
        coVerify(exactly = 1) { schedulerGateway.scheduleReminder(schedule) }
    }
}
