package com.alon.plantpulse.plantcare.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.alon.plantpulse.plantcare.application.model.LightStatus
import com.alon.plantpulse.plantcare.application.model.PlantLightDiagnostic

/**
 * Room entity representing a saved light diagnostic result.
 */
@Entity(tableName = "plant_light_diagnostics")
data class PlantLightDiagnosticEntity(
    @PrimaryKey val plantId: Int,
    val lux: Float,
    val status: LightStatus
)

/**
 * Maps the database entity to the application-level model.
 */
fun PlantLightDiagnosticEntity.toDomain(): PlantLightDiagnostic {
    return PlantLightDiagnostic(
        id = plantId,
        lux = lux,
        status = status
    )
}

/**
 * Maps the application-level model to the database entity.
 */
fun PlantLightDiagnostic.toLocal(): PlantLightDiagnosticEntity {
    return PlantLightDiagnosticEntity(
        plantId = id,
        lux = lux,
        status = status
    )
}
