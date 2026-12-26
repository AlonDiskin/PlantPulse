package com.alon.plantpulse.usergarden.application.usecase

import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.settings.api.UnitSystem
import com.alon.plantpulse.settings.api.UnitSystemProvider
import com.alon.plantpulse.usergarden.api.PlantCareStatsDataProvider
import com.alon.plantpulse.usergarden.application.interfaces.PlantRepository
import com.alon.plantpulse.usergarden.application.model.PlantCareStatsDto
import com.alon.plantpulse.usergarden.application.model.UnitSystemDto
import com.alon.plantpulse.usergarden.application.model.UserGardenError
import com.alon.plantpulse.usergarden.application.model.UserPlantDetailDto
import com.alon.plantpulse.usergarden.application.model.toUserPlantDetailDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Provides the detail of a plant in the user's garden, expressed in the unit system
 * the user has chosen, together with the plant's care stats.
 */
class GetUserPlantDataUseCase @Inject constructor(
    private val plantRepo: PlantRepository,
    private val plantCareStatsDataProvider: PlantCareStatsDataProvider,
    private val unitSystemProvider: UnitSystemProvider
) {

    /**
     * Observes the detail of the user plant identified by [id].
     *
     * The plant and its care stats are loaded once per collection. A new result is then
     * emitted whenever the chosen unit system changes, and the flow stays active until
     * collection is cancelled. Care stats that cannot be provided are left out of the
     * detail without failing the result.
     *
     * @return a flow of [Result.Success] with the plant detail in the current unit system,
     * or a single [Result.Failure] followed by completion when the plant cannot be loaded.
     */
    operator fun invoke(id: Int): Flow<Result<UserPlantDetailDto, UserGardenError>> = flow {
        when (val res = plantRepo.getUserPlant(id)) {
            is Result.Success -> {
                val statsDto = loadCareStats(id)
                emitAll(
                    unitSystemProvider.provideUnitSystem().map { unitSystem ->
                        Result.Success(res.data.toUserPlantDetailDto(unitSystem.toDto(), statsDto))
                    }
                )
            }
            is Result.Failure -> emit(Result.Failure(res.error))
        }
    }

    // Care stats are supplementary, so a plant is still shown when they are unavailable
    private suspend fun loadCareStats(id: Int): PlantCareStatsDto? = try {
        val statsData = plantCareStatsDataProvider.providePlantCareStatsData(id)
        PlantCareStatsDto(
            lastLightDiagnosticStatus = statsData.lastLightDiagnosticStatus,
            hasWateringReminder = statsData.hasWateringReminder
        )
    } catch (e: Exception) {
        null
    }

    // Translates the settings feature's unit system into this feature's own
    private fun UnitSystem.toDto(): UnitSystemDto = when (this) {
        UnitSystem.METRIC -> UnitSystemDto.METRIC
        UnitSystem.IMPERIAL -> UnitSystemDto.IMPERIAL
    }
}
