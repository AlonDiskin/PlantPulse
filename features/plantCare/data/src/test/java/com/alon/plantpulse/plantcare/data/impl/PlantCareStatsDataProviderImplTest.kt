package com.alon.plantpulse.plantcare.data.impl

import com.alon.plantpulse.plantcare.application.model.LightStatus
import com.alon.plantpulse.plantcare.data.local.dao.PlantLightDiagnosticDao
import com.alon.plantpulse.plantcare.data.local.dao.WateringScheduleDao
import com.alon.plantpulse.plantcare.data.local.entity.PlantLightDiagnosticEntity
import com.alon.plantpulse.plantcare.data.local.entity.WateringScheduleEntity
import com.alon.plantpulse.usergarden.api.PlantCareStatsData
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class PlantCareStatsDataProviderImplTest {

    private val plantLightDiagnosticDao: PlantLightDiagnosticDao = mockk()
    private val wateringScheduleDao: WateringScheduleDao = mockk()
    private lateinit var provider: PlantCareStatsDataProviderImpl

    @Before
    fun setUp() {
        provider = PlantCareStatsDataProviderImpl(
            plantLightDiagnosticDao = plantLightDiagnosticDao,
            wateringScheduleDao = wateringScheduleDao
        )
    }

    @Test
    fun providePlantCareStatsData_WhenDiagnosticAndScheduleExist_ReturnsStatsData() = runTest {
        val plantId = 1
        val diagnosticEntity = PlantLightDiagnosticEntity(
            plantId = plantId,
            lux = 1200f,
            status = LightStatus.SUFFICIENT
        )
        val scheduleEntity = mockk<WateringScheduleEntity>()

        every { plantLightDiagnosticDao.getDiagnosticForPlant(plantId) } returns flowOf(diagnosticEntity)
        every { wateringScheduleDao.getScheduleFlow(plantId) } returns flowOf(scheduleEntity)

        val result = provider.providePlantCareStatsData(plantId)

        val expected = PlantCareStatsData(
            lastLightDiagnosticStatus = "SUFFICIENT",
            hasWateringReminder = true
        )
        assertThat(result).isEqualTo(expected)
    }

    @Test
    fun providePlantCareStatsData_WhenDiagnosticAndScheduleDoNotExist_ReturnsEmptyStatsData() = runTest {
        val plantId = 2

        every { plantLightDiagnosticDao.getDiagnosticForPlant(plantId) } returns flowOf(null)
        every { wateringScheduleDao.getScheduleFlow(plantId) } returns flowOf(null)

        val result = provider.providePlantCareStatsData(plantId)

        val expected = PlantCareStatsData(
            lastLightDiagnosticStatus = null,
            hasWateringReminder = false
        )
        assertThat(result).isEqualTo(expected)
    }
}
