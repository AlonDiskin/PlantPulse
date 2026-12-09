package com.alon.plantpulse.usergarden.application.usecase

import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.usergarden.api.PlantCareStatsDataProvider
import com.alon.plantpulse.usergarden.application.interfaces.PlantRepository
import com.alon.plantpulse.usergarden.application.model.PlantCareStatsDto
import com.alon.plantpulse.usergarden.application.model.UserGardenError
import com.alon.plantpulse.usergarden.application.model.UserPlantDetailDto
import com.alon.plantpulse.usergarden.application.model.toUserPlantDetailDto
import javax.inject.Inject

class GetUserPlantDataUseCase @Inject constructor(
    private val plantRepo: PlantRepository,
    private val plantCareStatsDataProvider: PlantCareStatsDataProvider
) {

    suspend operator fun invoke(id: Int): Result<UserPlantDetailDto, UserGardenError> {
        return when (val res = plantRepo.getUserPlant(id)) {
            is Result.Success -> {
                val statsDto = try {
                    val statsData = plantCareStatsDataProvider.providePlantCareStatsData(id)
                    PlantCareStatsDto(
                        lastLightDiagnosticStatus = statsData.lastLightDiagnosticStatus,
                        hasWateringReminder = statsData.hasWateringReminder
                    )
                } catch (e: Exception) {
                    null
                }
                Result.Success(res.data.toUserPlantDetailDto(statsDto))
            }
            is Result.Failure -> Result.Failure(res.error)
        }
    }
}
