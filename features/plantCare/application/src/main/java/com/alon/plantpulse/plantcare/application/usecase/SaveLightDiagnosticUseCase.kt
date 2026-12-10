package com.alon.plantpulse.plantcare.application.usecase

import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.interfaces.PlantLightDiagnosticRepository
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.alon.plantpulse.plantcare.application.model.PlantLightDiagnostic
import javax.inject.Inject

/**
 * Use case to save a light diagnostic result.
 *
 * @property repository The repository where the diagnostic will be persisted.
 */
class SaveLightDiagnosticUseCase @Inject constructor(
    private val repository: PlantLightDiagnosticRepository
) {

    /**
     * Saves the provided [diagnostic].
     *
     * @param diagnostic The light diagnostic to save.
     * @return A [Result] indicating success ([Unit]) or [PlantCareError] on failure.
     */
    suspend operator fun invoke(diagnostic: PlantLightDiagnostic): Result<Unit, PlantCareError> {
        return repository.save(diagnostic)
    }
}
