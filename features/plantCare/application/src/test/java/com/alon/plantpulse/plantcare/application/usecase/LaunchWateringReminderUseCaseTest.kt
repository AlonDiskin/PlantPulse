package com.alon.plantpulse.plantcare.application.usecase

import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.interfaces.NotificationLauncher
import com.alon.plantpulse.plantcare.application.interfaces.ReminderRepository
import com.alon.plantpulse.plantcare.application.model.*
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

/**
 * Unit tests for [LaunchWateringReminderUseCase] using JUnit 5.
 */
class LaunchWateringReminderUseCaseTest {

    private val reminderRepository: ReminderRepository = mockk()
    private val notificationLauncher: NotificationLauncher = mockk()
    private val useCase = LaunchWateringReminderUseCase(reminderRepository, notificationLauncher)

    private val notificationData = WateringNotification(
        plantId = 1,
        plantName = "Snake Plant",
        message = "Time to water!",
        soundUri = "uri_string"
    )

    private fun createSchedule(recurrence: RecurrencePattern) = WateringSchedule(
        plantId = 1,
        plantName = "Snake Plant",
        triggerDateTime = LocalDateTime.now(),
        recurrence = recurrence,
        alertSettings = AlertSettings("Time to water!", NotificationSound("uri_string", "Sound"))
    )

    @Test
    fun `invoke should remove schedule and launch notification when recurrence is None`() = runTest {
        // Given
        val schedule = createSchedule(RecurrencePattern.None)
        every { reminderRepository.getSchedule(notificationData.plantId) } returns flowOf(Result.Success(ScheduleResult.Found(schedule)))
        coEvery { reminderRepository.removeSchedule(notificationData.plantId) } returns Result.Success(Unit)
        coEvery { notificationLauncher.launchNotification(notificationData) } returns Result.Success(Unit)

        // When
        val result = useCase(notificationData)

        // Then
        assertThat(result).isInstanceOf(Result.Success::class.java)
        coVerify(exactly = 1) { reminderRepository.removeSchedule(notificationData.plantId) }
        coVerify(exactly = 1) { notificationLauncher.launchNotification(notificationData) }
    }

    @Test
    fun `invoke should NOT remove schedule but launch notification when recurrence is NOT None`() = runTest {
        // Given
        val schedule = createSchedule(RecurrencePattern.WeeklyRoutine(emptySet()))
        every { reminderRepository.getSchedule(notificationData.plantId) } returns flowOf(Result.Success(ScheduleResult.Found(schedule)))
        coEvery { notificationLauncher.launchNotification(notificationData) } returns Result.Success(Unit)

        // When
        val result = useCase(notificationData)

        // Then
        assertThat(result).isInstanceOf(Result.Success::class.java)
        coVerify(exactly = 0) { reminderRepository.removeSchedule(any()) }
        coVerify(exactly = 1) { notificationLauncher.launchNotification(notificationData) }
    }

    @Test
    fun `invoke should return failure when recurrence is None and removeSchedule fails`() = runTest {
        // Given
        val schedule = createSchedule(RecurrencePattern.None)
        val error = PlantCareError.Internal(Exception("Remove failure"))
        every { reminderRepository.getSchedule(notificationData.plantId) } returns flowOf(Result.Success(ScheduleResult.Found(schedule)))
        coEvery { reminderRepository.removeSchedule(notificationData.plantId) } returns Result.Failure(error)

        // When
        val result = useCase(notificationData)

        // Then
        assertThat(result).isEqualTo(Result.Failure(error))
        coVerify(exactly = 1) { reminderRepository.removeSchedule(notificationData.plantId) }
        coVerify(exactly = 0) { notificationLauncher.launchNotification(any()) }
    }

    @Test
    fun `invoke should NOT remove schedule and launch notification when schedule is NOT found`() = runTest {
        // Given
        every { reminderRepository.getSchedule(notificationData.plantId) } returns flowOf(Result.Success(ScheduleResult.NotFound))
        coEvery { notificationLauncher.launchNotification(notificationData) } returns Result.Success(Unit)

        // When
        val result = useCase(notificationData)

        // Then
        assertThat(result).isInstanceOf(Result.Success::class.java)
        coVerify(exactly = 0) { reminderRepository.removeSchedule(any()) }
        coVerify(exactly = 1) { notificationLauncher.launchNotification(notificationData) }
    }

    @Test
    fun `invoke should NOT remove schedule and launch notification when getSchedule fails`() = runTest {
        // Given
        every { reminderRepository.getSchedule(notificationData.plantId) } returns flowOf(Result.Failure(PlantCareError.Internal(Exception())))
        coEvery { notificationLauncher.launchNotification(notificationData) } returns Result.Success(Unit)

        // When
        val result = useCase(notificationData)

        // Then
        assertThat(result).isInstanceOf(Result.Success::class.java)
        coVerify(exactly = 0) { reminderRepository.removeSchedule(any()) }
        coVerify(exactly = 1) { notificationLauncher.launchNotification(notificationData) }
    }
}
