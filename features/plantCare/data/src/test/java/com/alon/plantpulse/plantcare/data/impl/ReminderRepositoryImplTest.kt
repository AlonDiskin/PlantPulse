package com.alon.plantpulse.plantcare.data.impl

import app.cash.turbine.test
import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.model.*
import com.alon.plantpulse.plantcare.data.local.dao.WateringScheduleDao
import com.alon.plantpulse.plantcare.data.local.entity.WateringScheduleEntity
import com.alon.plantpulse.plantcare.data.local.entity.toLocal
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime

/**
 * Unit tests for [ReminderRepositoryImpl] using Robolectric and Turbine for flow testing.
 */
class ReminderRepositoryImplTest {

    private val wateringScheduleDao: WateringScheduleDao = mockk()
    private lateinit var repository: ReminderRepositoryImpl

    @Before
    fun setUp() {
        repository = ReminderRepositoryImpl(wateringScheduleDao)
    }

    @Test
    fun `getSchedule should return Found result when schedule exists`() = runTest {
        // Given: A specific plant ID and a corresponding database entity
        val plantId = 1
        val entity = WateringScheduleEntity(
            plantId = plantId,
            plantName = "Snake Plant",
            triggerDateTime = LocalDateTime.now(),
            recurrence = RecurrencePattern.None,
            alertSettings = AlertSettings("Water me", NotificationSound("uri","title"))
        )
        every { wateringScheduleDao.getScheduleFlow(plantId) } returns flowOf(entity)

        // When/Then: Collecting the schedule stream should yield a Success result containing the found schedule
        repository.getSchedule(plantId).test {
            val item = awaitItem()
            assertThat(item).isInstanceOf(Result.Success::class.java)
            
            val scheduleResult = (item as Result.Success).data
            assertThat(scheduleResult).isInstanceOf(ScheduleResult.Found::class.java)
            assertThat((scheduleResult as ScheduleResult.Found).schedule.plantId).isEqualTo(plantId)
            
            awaitComplete()
        }
    }

    @Test
    fun `getSchedule should return NotFound result when schedule does not exist`() = runTest {
        // Given: A plant ID with no entry in the database
        val plantId = 1
        every { wateringScheduleDao.getScheduleFlow(plantId) } returns flowOf(null)

        // When/Then: Collecting the stream should yield a Success result with ScheduleResult.NotFound
        repository.getSchedule(plantId).test {
            val item = awaitItem()
            assertThat(item).isInstanceOf(Result.Success::class.java)
            
            val scheduleResult = (item as Result.Success).data
            assertThat(scheduleResult).isEqualTo(ScheduleResult.NotFound)
            
            awaitComplete()
        }
    }

    @Test
    fun `getSchedule should return internal error when database throws exception`() = runTest {
        // Given: A database error occurs during the flow execution
        val plantId = 1
        val exception = RuntimeException("DB Error")
        every { wateringScheduleDao.getScheduleFlow(plantId) } returns flow { throw exception }

        // When/Then: The exception should be caught and emitted as a Failure result with internal error
        repository.getSchedule(plantId).test {
            val item = awaitItem()
            assertThat(item).isInstanceOf(Result.Failure::class.java)
            
            val error = (item as Result.Failure).error
            assertThat(error).isInstanceOf(PlantCareError.Internal::class.java)
            assertThat((error as PlantCareError.Internal).error).isEqualTo(exception)
            
            awaitComplete()
        }
    }

    @Test
    fun `saveSchedule should return success when dao insert succeeds`() = runTest {
        // Given
        val schedule = WateringSchedule(
            plantId = 1,
            plantName = "Fern",
            triggerDateTime = LocalDateTime.now(),
            recurrence = RecurrencePattern.None,
            alertSettings = AlertSettings("Water me", NotificationSound("uri","title"))
        )
        coEvery { wateringScheduleDao.insertSchedule(any()) } returns Unit

        // When
        val result = repository.saveSchedule(schedule)

        // Then
        assertThat(result).isInstanceOf(Result.Success::class.java)
        coVerify(exactly = 1) { wateringScheduleDao.insertSchedule(schedule.toLocal()) }
    }

    @Test
    fun `saveSchedule should return failure when dao insert throws exception`() = runTest {
        // Given
        val schedule = WateringSchedule(
            plantId = 1,
            plantName = "Fern",
            triggerDateTime = LocalDateTime.now(),
            recurrence = RecurrencePattern.None,
            alertSettings = AlertSettings("Water me", NotificationSound("uri","title"))
        )
        val exception = RuntimeException("Insert failed")
        coEvery { wateringScheduleDao.insertSchedule(any()) } throws exception

        // When
        val result = repository.saveSchedule(schedule)

        // Then
        assertThat(result).isInstanceOf(Result.Failure::class.java)
        val error = (result as Result.Failure).error
        assertThat(error).isInstanceOf(PlantCareError.Internal::class.java)
        assertThat((error as PlantCareError.Internal).error).isEqualTo(exception)
    }

    @Test
    fun `removeSchedule should return success when dao delete succeeds`() = runTest {
        // Given
        val plantId = 1
        coEvery { wateringScheduleDao.deleteSchedule(plantId) } returns 1

        // When
        val result = repository.removeSchedule(plantId)

        // Then
        assertThat(result).isInstanceOf(Result.Success::class.java)
        coVerify(exactly = 1) { wateringScheduleDao.deleteSchedule(plantId) }
    }

    @Test
    fun `removeSchedule should return failure when dao delete throws exception`() = runTest {
        // Given
        val plantId = 1
        val exception = RuntimeException("Delete failed")
        coEvery { wateringScheduleDao.deleteSchedule(plantId) } throws exception

        // When
        val result = repository.removeSchedule(plantId)

        // Then
        assertThat(result).isInstanceOf(Result.Failure::class.java)
        val error = (result as Result.Failure).error
        assertThat(error).isInstanceOf(PlantCareError.Internal::class.java)
        assertThat((error as PlantCareError.Internal).error).isEqualTo(exception)
    }
}
