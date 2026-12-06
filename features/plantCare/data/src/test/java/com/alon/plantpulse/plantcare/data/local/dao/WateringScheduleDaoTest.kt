package com.alon.plantpulse.plantcare.data.local.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.alon.plantpulse.plantcare.application.model.AlertSettings
import com.alon.plantpulse.plantcare.application.model.NotificationSound
import com.alon.plantpulse.plantcare.application.model.RecurrencePattern
import com.alon.plantpulse.plantcare.data.local.PlantCareTestDatabase
import com.alon.plantpulse.plantcare.data.local.entity.WateringScheduleEntity
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
class WateringScheduleDaoTest {

    private lateinit var database: PlantCareTestDatabase
    private lateinit var dao: WateringScheduleDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, PlantCareTestDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.wateringScheduleDao()
    }

    @After
    fun closeDb() {
        database.close()
    }

    @Test
    fun `insert schedule and get schedule flow`() = runTest {
        // Given
        val plantId = 1
        val schedule = WateringScheduleEntity(
            plantId = plantId,
            plantName = "Snake Plant",
            triggerDateTime = LocalDateTime.of(2023, 10, 24, 9, 0),
            recurrence = RecurrencePattern.FixedInterval(RecurrencePattern.WeekOffset.EVERY_TWO_WEEKS),
            alertSettings = AlertSettings("Water me", NotificationSound("uri","title"))
        )

        // When
        dao.insertSchedule(schedule)

        // Then
        dao.getScheduleFlow(plantId).test {
            val emitted = awaitItem()
            assertThat(emitted).isEqualTo(schedule)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `insert schedule updates existing schedule`() = runTest {
        // Given
        val plantId = 1
        val initialSchedule = WateringScheduleEntity(
            plantId = plantId,
            plantName = "Snake Plant",
            triggerDateTime = LocalDateTime.of(2023, 10, 24, 9, 0),
            recurrence = RecurrencePattern.None,
            alertSettings = AlertSettings("Water me", NotificationSound("uri","title"))
        )
        dao.insertSchedule(initialSchedule)

        val updatedSchedule = initialSchedule.copy(plantName = "Updated Snake Plant")

        // When
        dao.insertSchedule(updatedSchedule)

        // Then
        dao.getScheduleFlow(plantId).test {
            val emitted = awaitItem()
            assertThat(emitted).isEqualTo(updatedSchedule)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `delete schedule removes schedule`() = runTest {
        // Given
        val plantId = 1
        val schedule = WateringScheduleEntity(
            plantId = plantId,
            plantName = "Snake Plant",
            triggerDateTime = LocalDateTime.now(),
            recurrence = RecurrencePattern.None,
            alertSettings = AlertSettings("Water me", NotificationSound("uri","title"))
        )
        dao.insertSchedule(schedule)

        // When
        val deletedRows = dao.deleteSchedule(plantId)

        // Then
        assertThat(deletedRows).isEqualTo(1)
        dao.getScheduleFlow(plantId).test {
            assertThat(awaitItem()).isNull()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `get schedule flow when none exists`() = runTest {
        // When/Then
        dao.getScheduleFlow(999).test {
            assertThat(awaitItem()).isNull()
            cancelAndIgnoreRemainingEvents()
        }
    }
}
