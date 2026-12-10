package com.alon.plantpulse.plantcare.application.interfaces

import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.alon.plantpulse.plantcare.application.model.PlantLightDiagnostic

/**
 * Interface for persisting light diagnostics.
 */
interface PlantLightDiagnosticRepository {
    /**
     * Saves plant's light diagnostic data.
     *
     * @param diagnostic The plant light diagnostic to save.
     * @return A [Result] indicating success or failure.
     */
    suspend fun save(diagnostic: PlantLightDiagnostic): Result<Unit, PlantCareError>
}
