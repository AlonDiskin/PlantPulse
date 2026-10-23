package com.alon.plantpulse.plantcare.application.usecase

import app.cash.turbine.test
import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.api.PlantCareData
import com.alon.plantpulse.plantcare.api.PlantCareDataProvider
import com.alon.plantpulse.plantcare.api.PlantLight
import com.alon.plantpulse.plantcare.api.PlantWatering
import com.alon.plantpulse.plantcare.application.interfaces.NotificationSoundRepository
import com.alon.plantpulse.plantcare.application.interfaces.ReminderRepository
import com.alon.plantpulse.plantcare.application.model.*
import com.alon.plantpulse.plantcare.application.util.PlantCareDataMapper
import com.alon.plantpulse.plantcare.domain.PlantWateringFrequency
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

/**
 * Unit tests for [GetWateringReminderStatusUseCase] using JUnit 5.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GetWateringReminderStatusUseCaseTest {

    private val reminderRepository: ReminderRepository = mockk()
    private val notificationSoundRepository: NotificationSoundRepository = mockk()
    private val api: PlantCareDataProvider = mockk()
    private val testDispatcher = UnconfinedTestDispatcher()
    private val mapper = PlantCareDataMapper()
    private lateinit var useCase: GetWateringReminderStatusUseCase

    private val plantId = 1
    private val plantName = "Snake Plant"
    private val plantCareData = PlantCareData(
        id = plantId,
        commonName = plantName,
        light = PlantLight.SHADE,
        watering = PlantWatering.LOW
    )

    @BeforeEach
    fun setUp() {
        useCase = GetWateringReminderStatusUseCase(
            reminderRepository,
            notificationSoundRepository,
            api,
            testDispatcher,
            mapper
        )
    }

    @Test
    fun `invoke should return Scheduled status when repository finds a schedule`() = runTest {
        // Given
        val schedule = WateringSchedule(
            plantId = plantId,
            plantName = plantName,
            triggerDateTime = LocalDateTime.now(),
            recurrence = RecurrencePattern.None,
            alertSettings = AlertSettings("Water me", NotificationSound("uri", "title"))
        )
        coEvery { api.providePlantCareData(plantId) } returns plantCareData
        every { reminderRepository.getSchedule(plantId) } returns flowOf(Result.Success(ScheduleResult.Found(schedule)))

        // When/Then
        useCase(plantId).test {
            val result = awaitItem()
            assertThat(result).isInstanceOf(Result.Success::class.java)
            val status = (result as Result.Success).data
            assertThat(status).isInstanceOf(WateringReminderStatus.Scheduled::class.java)
            val scheduledStatus = status as WateringReminderStatus.Scheduled
            assertThat(scheduledStatus.schedule).isEqualTo(schedule)
            assertThat(scheduledStatus.recommendedFrequency).isEqualTo(PlantWateringFrequency.LOW)
            awaitComplete()
        }
    }

    @Test
    fun `invoke should return NotScheduled status with default sound when repository has no schedule`() = runTest {
        // Given
        val defaultSound = NotificationSound("uri", "title")
        coEvery { api.providePlantCareData(plantId) } returns plantCareData
        every { reminderRepository.getSchedule(plantId) } returns flowOf(Result.Success(ScheduleResult.NotFound))
        coEvery { notificationSoundRepository.getDefaultSound() } returns Result.Success(defaultSound)

        // When/Then
        useCase(plantId).test {
            val result = awaitItem()
            assertThat(result).isInstanceOf(Result.Success::class.java)
            val status = (result as Result.Success).data
            assertThat(status).isInstanceOf(WateringReminderStatus.NotScheduled::class.java)
            val notScheduledStatus = status as WateringReminderStatus.NotScheduled
            assertThat(notScheduledStatus.plantId).isEqualTo(plantId)
            assertThat(notScheduledStatus.plantName).isEqualTo(plantName)
            assertThat(notScheduledStatus.defaultSound).isEqualTo(defaultSound)
            awaitComplete()
        }
    }

    @Test
    fun `invoke should return Failure when PlantCareDataProvider fails`() = runTest {
        // Given
        val exception = RuntimeException("API error")
        coEvery { api.providePlantCareData(plantId) } throws exception

        // When/Then
        useCase(plantId).test {
            val result = awaitItem()
            assertThat(result).isInstanceOf(Result.Failure::class.java)
            val error = (result as Result.Failure).error
            assertThat(error).isInstanceOf(PlantCareError.Internal::class.java)
            assertThat((error as PlantCareError.Internal).error).isEqualTo(exception)
            awaitComplete()
        }
    }

    @Test
    fun `invoke should return Failure when NotificationSoundRepository fails for NotScheduled plant`() = runTest {
        // Given
        val soundError = PlantCareError.Internal(Exception("Sound provider error"))
        coEvery { api.providePlantCareData(plantId) } returns plantCareData
        every { reminderRepository.getSchedule(plantId) } returns flowOf(Result.Success(ScheduleResult.NotFound))
        coEvery { notificationSoundRepository.getDefaultSound() } returns Result.Failure(soundError)

        // When/Then
        useCase(plantId).test {
            val result = awaitItem()
            assertThat(result).isInstanceOf(Result.Failure::class.java)
            assertThat((result as Result.Failure).error).isEqualTo(soundError)
            awaitComplete()
        }
    }

    @Test
    fun `invoke should propagate Failure from ReminderRepository`() = runTest {
        // Given
        val repoError = PlantCareError.Internal(Exception("Repo error"))
        coEvery { api.providePlantCareData(plantId) } returns plantCareData
        every { reminderRepository.getSchedule(plantId) } returns flowOf(Result.Failure(repoError))

        // When/Then
        useCase(plantId).test {
            val result = awaitItem()
            assertThat(result).isInstanceOf(Result.Failure::class.java)
            assertThat((result as Result.Failure).error).isEqualTo(repoError)
            awaitComplete()
        }
    }
}
