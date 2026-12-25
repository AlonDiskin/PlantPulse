package com.alon.plantpulse.usergarden.application.model

import com.alon.plantpulse.usergarden.domain.BloomingSeason
import com.alon.plantpulse.usergarden.domain.GerminationDays
import com.alon.plantpulse.usergarden.domain.GerminationSoilTemp
import com.alon.plantpulse.usergarden.domain.MatureHeight
import com.alon.plantpulse.usergarden.domain.MatureWidth
import com.alon.plantpulse.usergarden.domain.MaturityDays
import com.alon.plantpulse.usergarden.domain.PlantCategory
import com.alon.plantpulse.usergarden.domain.PlantEntity
import com.alon.plantpulse.usergarden.domain.PlantSunCare
import com.alon.plantpulse.usergarden.domain.PlantWaterCare
import com.alon.plantpulse.usergarden.domain.RowSpacing
import kotlin.math.roundToInt

/**
 * The detail of a plant in the user's garden, as presented to the user.
 *
 * [germinationSoilTemp], [matureHeight], [matureWidth] and [rowSpacing] are expressed
 * in the units of [unitSystem].
 */
data class UserPlantDetailDto(val id: Int,
                              val commonName: String,
                              val scientificName: String,
                              val category: PlantCategory?,
                              val imageUrl: String,
                              val subcategory: String,
                              val daysToGermination: GerminationDays?,
                              val daysToMaturity: MaturityDays?,
                              val germinationSoilTemp: GerminationSoilTemp?,
                              val matureHeight: MatureHeight?,
                              val matureWidth: MatureWidth?,
                              val bloomSeason: BloomingSeason?,
                              val rowSpacing: RowSpacing?,
                              val sunCare: PlantSunCare?,
                              val waterCare: PlantWaterCare?,
                              val directions: String,
                              val unitSystem: UnitSystemDto,
                              val plantCareStats: PlantCareStatsDto? = null)

/**
 * Presents this plant, whose quantities are held in metric units, in [unitSystem].
 *
 * Converted temperatures and lengths are rounded to the nearest whole number,
 * and missing values stay missing.
 *
 * @param unitSystem the units the detail's quantities are to be expressed in.
 * @param plantCareStats the plant's care stats, or null when unavailable.
 * @return the plant detail expressed in [unitSystem].
 */
fun PlantEntity.toUserPlantDetailDto(
    unitSystem: UnitSystemDto,
    plantCareStats: PlantCareStatsDto? = null
) = UserPlantDetailDto(
    id = id,
    commonName = commonName,
    scientificName = scientificName,
    category = category,
    imageUrl = imageUrl,
    subcategory = subcategory,
    daysToGermination = daysToGermination,
    daysToMaturity = daysToMaturity,
    germinationSoilTemp = germinationSoilTemp?.expressedIn(unitSystem),
    matureHeight = matureHeight?.expressedIn(unitSystem),
    matureWidth = matureWidth?.expressedIn(unitSystem),
    bloomSeason = bloomSeason,
    rowSpacing = rowSpacing?.expressedIn(unitSystem),
    sunCare = sunCare,
    waterCare = waterCare,
    directions = directions,
    unitSystem = unitSystem,
    plantCareStats = plantCareStats
)

// Expresses a Celsius range in the temperature unit of the given system
private fun GerminationSoilTemp.expressedIn(unitSystem: UnitSystemDto) = when (unitSystem) {
    UnitSystemDto.METRIC -> this
    UnitSystemDto.IMPERIAL -> GerminationSoilTemp(min.celsiusToFahrenheit(), max.celsiusToFahrenheit())
}

// Expresses a centimetre height range in the length unit of the given system
private fun MatureHeight.expressedIn(unitSystem: UnitSystemDto) = when (unitSystem) {
    UnitSystemDto.METRIC -> this
    UnitSystemDto.IMPERIAL -> MatureHeight(min.centimetresToInches(), max.centimetresToInches())
}

// Expresses a centimetre width range in the length unit of the given system
private fun MatureWidth.expressedIn(unitSystem: UnitSystemDto) = when (unitSystem) {
    UnitSystemDto.METRIC -> this
    UnitSystemDto.IMPERIAL -> MatureWidth(min.centimetresToInches(), max.centimetresToInches())
}

// Expresses a centimetre spacing range in the length unit of the given system
private fun RowSpacing.expressedIn(unitSystem: UnitSystemDto) = when (unitSystem) {
    UnitSystemDto.METRIC -> this
    UnitSystemDto.IMPERIAL -> RowSpacing(min.centimetresToInches(), max.centimetresToInches())
}

// Degrees Fahrenheit, to the nearest whole degree
private fun Int.celsiusToFahrenheit(): Int = (this * 9.0 / 5.0 + 32).roundToInt()

// Inches, to the nearest whole inch
private fun Int.centimetresToInches(): Int = (this / 2.54).roundToInt()
