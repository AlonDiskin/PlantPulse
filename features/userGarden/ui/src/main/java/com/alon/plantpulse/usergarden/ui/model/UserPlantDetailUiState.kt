package com.alon.plantpulse.usergarden.ui.model

import com.alon.plantpulse.usergarden.application.model.UnitSystemDto
import com.alon.plantpulse.usergarden.application.model.UserGardenError
import com.alon.plantpulse.usergarden.application.model.UserPlantDetailDto

/**
 * UI State representation for the detailed view of a user's plant.
 *
 * This class holds the formatted data ready to be displayed in the plant detail screen.
 */
data class UserPlantDetailUiState(
    val id: Int = 0,
    val commonName: String = "",
    val scientificName: String = "",
    val imageUrl: String = "",
    val category: String = "",
    val subcategory: String = "",
    val waterCare: String = "",
    val sunCare: String = "",
    val soilTemp: String = "",
    val matureHeight: String = "",
    val maturityTime: String = "",
    val bloomSeason: String = "",
    val directions: String = "",
    val lastLightDiagnosticStatus: String? = null,
    val hasWateringReminder: Boolean = false,
    val error: UserGardenError? = null
)

/**
 * Formats this plant detail for display, labelling its quantities with the units of
 * [UserPlantDetailDto.unitSystem].
 *
 * The quantities are already expressed in that system, so no conversion is done here.
 *
 * @return the screen state for this plant; missing values become empty text.
 */
fun UserPlantDetailDto.toUiState(): UserPlantDetailUiState {
    val temperatureUnit = when (unitSystem) {
        UnitSystemDto.METRIC -> "°C"
        UnitSystemDto.IMPERIAL -> "°F"
    }
    val lengthUnit = when (unitSystem) {
        UnitSystemDto.METRIC -> "cm"
        UnitSystemDto.IMPERIAL -> "in"
    }

    return UserPlantDetailUiState(
        id = id,
        commonName = commonName,
        scientificName = scientificName,
        imageUrl = imageUrl,
        category = category?.name ?: "",
        subcategory = subcategory,
        waterCare = waterCare?.name ?: "",
        sunCare = sunCare?.name ?: "",
        soilTemp = germinationSoilTemp?.let { "${it.min}-${it.max}$temperatureUnit" } ?: "",
        matureHeight = matureHeight?.let { "${it.min}-${it.max} $lengthUnit" } ?: "",
        maturityTime = daysToMaturity?.let { "${it.min}-${it.max} days" } ?: "",
        bloomSeason = bloomSeason?.name ?: "",
        directions = directions,
        lastLightDiagnosticStatus = plantCareStats?.lastLightDiagnosticStatus,
        hasWateringReminder = plantCareStats?.hasWateringReminder ?: false
    )
}

/**
 * Creates the screen state shown when the plant detail cannot be loaded.
 *
 * @return a state carrying only this error.
 */
fun UserGardenError.toUserPlantDetailErrorUiState(): UserPlantDetailUiState {
    return UserPlantDetailUiState(error = this)
}