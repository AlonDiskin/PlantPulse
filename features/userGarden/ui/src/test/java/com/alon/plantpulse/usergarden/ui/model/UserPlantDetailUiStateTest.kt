package com.alon.plantpulse.usergarden.ui.model

import com.alon.plantpulse.usergarden.application.model.PlantCareStatsDto
import com.alon.plantpulse.usergarden.application.model.UnitSystemDto
import com.alon.plantpulse.usergarden.application.model.UserGardenError
import com.alon.plantpulse.usergarden.application.model.UserPlantDetailDto
import com.alon.plantpulse.usergarden.domain.BloomingSeason
import com.alon.plantpulse.usergarden.domain.GerminationSoilTemp
import com.alon.plantpulse.usergarden.domain.MatureHeight
import com.alon.plantpulse.usergarden.domain.MaturityDays
import com.alon.plantpulse.usergarden.domain.PlantCategory
import com.alon.plantpulse.usergarden.domain.PlantSunCare
import com.alon.plantpulse.usergarden.domain.PlantWaterCare
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Unit tests for the mapping of plant detail results into [UserPlantDetailUiState].
 */
class UserPlantDetailUiStateTest {

    @Test
    fun `given a metric plant detail, when mapped to ui state, then quantities are labelled in Celsius and centimetres`() {
        // Given a plant detail expressed in metric units
        val dto = aPlantDetail(
            unitSystem = UnitSystemDto.METRIC,
            soilTemp = GerminationSoilTemp(21, 27),
            matureHeight = MatureHeight(60, 90)
        )

        // When it is mapped to ui state
        val state = dto.toUiState()

        // Then the values are unchanged and carry metric labels
        assertThat(state.soilTemp).isEqualTo("21-27°C")
        assertThat(state.matureHeight).isEqualTo("60-90 cm")
    }

    @Test
    fun `given an imperial plant detail, when mapped to ui state, then quantities are labelled in Fahrenheit and inches`() {
        // Given a plant detail already expressed in imperial units
        val dto = aPlantDetail(
            unitSystem = UnitSystemDto.IMPERIAL,
            soilTemp = GerminationSoilTemp(70, 81),
            matureHeight = MatureHeight(24, 35)
        )

        // When it is mapped to ui state
        val state = dto.toUiState()

        // Then the values are not converted again and carry imperial labels
        assertThat(state.soilTemp).isEqualTo("70-81°F")
        assertThat(state.matureHeight).isEqualTo("24-35 in")
    }

    @Test
    fun `given missing quantities, when mapped to ui state, then their texts are empty`() {
        // Given a plant detail without temperature, height or maturity days
        val dto = aPlantDetail(soilTemp = null, matureHeight = null, maturityDays = null)

        // When it is mapped to ui state
        val state = dto.toUiState()

        // Then no unit label is shown on its own
        assertThat(state.soilTemp).isEmpty()
        assertThat(state.matureHeight).isEmpty()
        assertThat(state.maturityTime).isEmpty()
    }

    @Test
    fun `given a complete plant detail, when mapped to ui state, then the other fields and care stats are carried over`() {
        // Given a plant detail with every field and care stats
        val dto = aPlantDetail(
            soilTemp = GerminationSoilTemp(21, 27),
            matureHeight = MatureHeight(60, 90),
            maturityDays = MaturityDays(70, 90),
            plantCareStats = PlantCareStatsDto("Optimal", true)
        )

        // When it is mapped to ui state
        val state = dto.toUiState()

        // Then the whole state matches the detail
        assertThat(state).isEqualTo(
            UserPlantDetailUiState(
                id = 7,
                commonName = "Basil",
                scientificName = "Ocimum basilicum",
                imageUrl = "url",
                category = "HERB",
                subcategory = "Leafy",
                waterCare = "MODERATE",
                sunCare = "FULL",
                soilTemp = "21-27°C",
                matureHeight = "60-90 cm",
                maturityTime = "70-90 days",
                bloomSeason = "WARM",
                directions = "Pinch often",
                lastLightDiagnosticStatus = "Optimal",
                hasWateringReminder = true
            )
        )
    }

    @Test
    fun `given no care stats, when mapped to ui state, then no diagnostic and no reminder are shown`() {
        // Given a plant detail without care stats
        val dto = aPlantDetail(plantCareStats = null)

        // When it is mapped to ui state
        val state = dto.toUiState()

        // Then the care indicators take their empty values
        assertThat(state.lastLightDiagnosticStatus).isNull()
        assertThat(state.hasWateringReminder).isFalse()
    }

    @Test
    fun `given a load error, when mapped to ui state, then an error state is produced`() {
        // Given an internal error
        val error = UserGardenError.Internal(RuntimeException("load failed"))

        // When it is mapped to ui state
        val state = error.toUserPlantDetailErrorUiState()

        // Then the state holds only the error
        assertThat(state).isEqualTo(UserPlantDetailUiState(error = error))
    }

    // Builds a plant detail, exposing only the values the tests vary
    private fun aPlantDetail(
        unitSystem: UnitSystemDto = UnitSystemDto.METRIC,
        soilTemp: GerminationSoilTemp? = null,
        matureHeight: MatureHeight? = null,
        maturityDays: MaturityDays? = null,
        plantCareStats: PlantCareStatsDto? = null
    ) = UserPlantDetailDto(
        id = 7,
        commonName = "Basil",
        scientificName = "Ocimum basilicum",
        category = PlantCategory.HERB,
        imageUrl = "url",
        subcategory = "Leafy",
        daysToGermination = null,
        daysToMaturity = maturityDays,
        germinationSoilTemp = soilTemp,
        matureHeight = matureHeight,
        matureWidth = null,
        bloomSeason = BloomingSeason.WARM,
        rowSpacing = null,
        sunCare = PlantSunCare.FULL,
        waterCare = PlantWaterCare.MODERATE,
        directions = "Pinch often",
        unitSystem = unitSystem,
        plantCareStats = plantCareStats
    )
}
