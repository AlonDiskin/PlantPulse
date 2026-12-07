package com.alon.plantpulse.plantcare.data.local.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.alon.plantpulse.plantcare.application.model.LightStatus
import com.alon.plantpulse.plantcare.data.local.PlantCareTestDatabase
import com.alon.plantpulse.plantcare.data.local.entity.PlantLightDiagnosticEntity
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Unit tests for [PlantLightDiagnosticDao] using Robolectric.
 */
@RunWith(AndroidJUnit4::class)
class PlantLightDiagnosticDaoTest {

    private lateinit var database: PlantCareTestDatabase
    private lateinit var dao: PlantLightDiagnosticDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, PlantCareTestDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.plantLightDiagnosticDao()
    }

    @After
    fun closeDb() {
        database.close()
    }

    @Test
    fun `insert diagnostic and get diagnostic flow`() = runTest {
        // Given
        val plantId = 1
        val diagnostic = PlantLightDiagnosticEntity(
            plantId = plantId,
            lux = 1200f,
            status = LightStatus.SUFFICIENT
        )

        // When
        dao.insert(diagnostic)

        // Then
        dao.getDiagnosticForPlant(plantId).test {
            val emitted = awaitItem()
            assertThat(emitted).isEqualTo(diagnostic)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `insert replaces existing diagnostic for the same plant`() = runTest {
        // Given
        val plantId = 1
        val initialDiagnostic = PlantLightDiagnosticEntity(
            plantId = plantId,
            lux = 200f,
            status = LightStatus.LOW
        )
        dao.insert(initialDiagnostic)

        val updatedDiagnostic = initialDiagnostic.copy(lux = 1500f, status = LightStatus.SUFFICIENT)

        // When
        dao.insert(updatedDiagnostic)

        // Then
        dao.getDiagnosticForPlant(plantId).test {
            val emitted = awaitItem()
            assertThat(emitted).isEqualTo(updatedDiagnostic)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `delete for plant removes the diagnostic`() = runTest {
        // Given
        val plantId = 1
        val diagnostic = PlantLightDiagnosticEntity(
            plantId = plantId,
            lux = 1200f,
            status = LightStatus.SUFFICIENT
        )
        dao.insert(diagnostic)

        // When
        dao.deleteForPlant(plantId)

        // Then
        dao.getDiagnosticForPlant(plantId).test {
            assertThat(awaitItem()).isNull()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `get diagnostic flow returns null when none exists`() = runTest {
        // When/Then
        dao.getDiagnosticForPlant(999).test {
            assertThat(awaitItem()).isNull()
            cancelAndIgnoreRemainingEvents()
        }
    }
}
