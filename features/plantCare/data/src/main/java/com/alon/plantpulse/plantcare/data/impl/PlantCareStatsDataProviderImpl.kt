package com.alon.plantpulse.plantcare.data.impl

import com.alon.plantpulse.plantcare.data.local.dao.PlantLightDiagnosticDao
import com.alon.plantpulse.plantcare.data.local.dao.WateringScheduleDao
import com.alon.plantpulse.usergarden.api.PlantCareStatsData
import com.alon.plantpulse.usergarden.api.PlantCareStatsDataProvider
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject

class PlantCareStatsDataProviderImpl @Inject constructor(
    private val plantLightDiagnosticDao: PlantLightDiagnosticDao,
    private val wateringScheduleDao: WateringScheduleDao
) : PlantCareStatsDataProvider {

    override suspend fun providePlantCareStatsData(plantId: Int): PlantCareStatsData {
        val diagnostic = plantLightDiagnosticDao.getDiagnosticForPlant(plantId).firstOrNull()
        val schedule = wateringScheduleDao.getScheduleFlow(plantId).firstOrNull()

        return PlantCareStatsData(
            lastLightDiagnosticStatus = diagnostic?.status?.name,
            hasWateringReminder = schedule != null
        )
    }
}
