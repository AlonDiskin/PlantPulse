package com.alon.plantpulse.plantcare.data.impl

import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.interfaces.PlantLightDiagnosticRepository
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.alon.plantpulse.plantcare.application.model.PlantLightDiagnostic
import com.alon.plantpulse.plantcare.data.local.dao.PlantLightDiagnosticDao
import com.alon.plantpulse.plantcare.data.local.entity.toLocal
import javax.inject.Inject

/**
 * Implementation of [PlantLightDiagnosticRepository] using a local database.
 *
 * @property plantLightDiagnosticDao The DAO for accessing plant light diagnostic data.
 */
class PlantLightDiagnosticRepositoryImpl @Inject constructor(
    private val plantLightDiagnosticDao: PlantLightDiagnosticDao
) : PlantLightDiagnosticRepository {

    override suspend fun save(diagnostic: PlantLightDiagnostic): Result<Unit, PlantCareError> {
        return try {
            plantLightDiagnosticDao.insert(diagnostic.toLocal())
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(PlantCareError.Internal(e))
        }
    }
}
