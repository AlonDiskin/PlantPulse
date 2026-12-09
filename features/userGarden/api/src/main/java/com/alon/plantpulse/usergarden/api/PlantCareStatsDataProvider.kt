package com.alon.plantpulse.usergarden.api

interface PlantCareStatsDataProvider {
    suspend fun providePlantCareStatsData(plantId: Int): PlantCareStatsData
}
