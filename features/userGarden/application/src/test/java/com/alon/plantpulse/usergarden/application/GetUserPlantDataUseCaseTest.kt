package com.alon.plantpulse.usergarden.application

import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.settings.api.UnitSystem
import com.alon.plantpulse.settings.api.UnitSystemProvider
import com.alon.plantpulse.usergarden.api.PlantCareStatsData
import com.alon.plantpulse.usergarden.api.PlantCareStatsDataProvider
import com.alon.plantpulse.usergarden.application.interfaces.PlantRepository
import com.alon.plantpulse.usergarden.application.model.PlantCareStatsDto
import com.alon.plantpulse.usergarden.application.model.UnitSystemDto
import com.alon.plantpulse.usergarden.application.model.UserGardenError
import com.alon.plantpulse.usergarden.application.model.UserPlantDetailDto
import com.alon.plantpulse.usergarden.application.usecase.GetUserPlantDataUseCase
import com.alon.plantpulse.usergarden.domain.BloomingSeason
import com.alon.plantpulse.usergarden.domain.GerminationDays
import com.alon.plantpulse.usergarden.domain.GerminationSoilTemp
import com.alon.plantpulse.usergarden.domain.MatureHeight
import com.alon.plantpulse.usergarden.domain.MatureWidth
import com.alon.plantpulse.usergarden.domain.MaturityDays
import com.alon.plantpulse.usergarden.domain.PlantCategory
import com.alon.plantpulse.usergarden.domain.PlantSunCare
import com.alon.plantpulse.usergarden.domain.PlantWaterCare
import com.alon.plantpulse.usergarden.domain.RowSpacing
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GetUserPlantDataUseCaseTest {

    // Test subject
    private lateinit var useCase: GetUserPlantDataUseCase

    // Collaborators
    private val plantRepo: PlantRepository = mockk()
    private val plantCareStatsDataProvider: PlantCareStatsDataProvider = mockk()
    private val unitSystemProvider: UnitSystemProvider = mockk()
    private val unitSystem = MutableStateFlow(UnitSystem.METRIC)

    // Test data: a stored plant, always held in metric units
    private val id = 1
    private val storedPlant = createPlantEntity(1, "Rose", "Rosa", "url1").copy(
        subcategory = "Shrub",
        daysToGermination = GerminationDays(7, 14),
        daysToMaturity = MaturityDays(60, 90),
        germinationSoilTemp = GerminationSoilTemp(22, 27),
        matureHeight = MatureHeight(60, 90),
        matureWidth = MatureWidth(30, 45),
        rowSpacing = RowSpacing(20, 25),
        directions = "Plant in spring"
    )
    private val statsData = PlantCareStatsData(lastLightDiagnosticStatus = "SUFFICIENT", hasWateringReminder = true)
    private val statsDto = PlantCareStatsDto(lastLightDiagnosticStatus = "SUFFICIENT", hasWateringReminder = true)

    @BeforeEach
    fun setUp() {
        every { unitSystemProvider.provideUnitSystem() } returns unitSystem
        coEvery { plantRepo.getUserPlant(id) } returns Result.Success(storedPlant)
        coEvery { plantCareStatsDataProvider.providePlantCareStatsData(id) } returns statsData
        useCase = GetUserPlantDataUseCase(plantRepo, plantCareStatsDataProvider, unitSystemProvider)
    }

    // The expected detail of the stored plant, with the unit dependent values given by each test
    private fun expectedDetail(
        unitSystem: UnitSystemDto,
        germinationSoilTemp: GerminationSoilTemp?,
        matureHeight: MatureHeight?,
        matureWidth: MatureWidth?,
        rowSpacing: RowSpacing?,
        plantCareStats: PlantCareStatsDto? = statsDto
    ) = UserPlantDetailDto(
        id = 1,
        commonName = "Rose",
        scientificName = "Rosa",
        category = PlantCategory.HERB,
        imageUrl = "url1",
        subcategory = "Shrub",
        daysToGermination = GerminationDays(7, 14),
        daysToMaturity = MaturityDays(60, 90),
        germinationSoilTemp = germinationSoilTemp,
        matureHeight = matureHeight,
        matureWidth = matureWidth,
        bloomSeason = BloomingSeason.WARM,
        rowSpacing = rowSpacing,
        sunCare = PlantSunCare.FULL,
        waterCare = PlantWaterCare.MODERATE,
        directions = "Plant in spring",
        unitSystem = unitSystem,
        plantCareStats = plantCareStats
    )

    @Test
    fun `given metric is selected, when the plant detail is requested, then the stored values are returned as metric with care stats`() = runTest {
        // Given a stored plant with care stats, and the metric system selected

        // When the plant detail is observed
        val actual = mutableListOf<Result<UserPlantDetailDto, UserGardenError>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase(id).toList(actual) }

        // Then a single metric result holds the stored values and the care stats
        assertThat(actual).containsExactly(
            Result.Success(
                expectedDetail(
                    UnitSystemDto.METRIC,
                    GerminationSoilTemp(22, 27),
                    MatureHeight(60, 90),
                    MatureWidth(30, 45),
                    RowSpacing(20, 25)
                )
            )
        )
    }

    @Test
    fun `given imperial is selected, when the plant detail is requested, then temperature and lengths are converted to the nearest whole number`() = runTest {
        // Given a stored metric plant, and the imperial system selected
        unitSystem.value = UnitSystem.IMPERIAL

        // When the plant detail is observed
        val actual = mutableListOf<Result<UserPlantDetailDto, UserGardenError>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase(id).toList(actual) }

        // Then soil temperature is in Fahrenheit, lengths are in inches and other values are unchanged
        assertThat(actual).containsExactly(
            Result.Success(
                expectedDetail(
                    UnitSystemDto.IMPERIAL,
                    GerminationSoilTemp(72, 81),
                    MatureHeight(24, 35),
                    MatureWidth(12, 18),
                    RowSpacing(8, 10)
                )
            )
        )
    }

    @Test
    fun `given imperial is selected, when the soil temperature is zero or below zero Celsius, then it is converted to the nearest Fahrenheit degree`() = runTest {
        // Given a plant that germinates between -21 and 0 Celsius, and the imperial system selected
        unitSystem.value = UnitSystem.IMPERIAL
        coEvery { plantRepo.getUserPlant(id) } returns
                Result.Success(storedPlant.copy(germinationSoilTemp = GerminationSoilTemp(-21, 0)))

        // When the plant detail is observed
        val actual = mutableListOf<Result<UserPlantDetailDto, UserGardenError>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase(id).toList(actual) }

        // Then the soil temperature is -6 to 32 Fahrenheit
        assertThat(actual).containsExactly(
            Result.Success(
                expectedDetail(
                    UnitSystemDto.IMPERIAL,
                    GerminationSoilTemp(-6, 32),
                    MatureHeight(24, 35),
                    MatureWidth(12, 18),
                    RowSpacing(8, 10)
                )
            )
        )
    }

    @Test
    fun `given imperial is selected, when the plant has no temperature or length values, then they remain missing`() = runTest {
        // Given a plant without unit dependent values, and the imperial system selected
        unitSystem.value = UnitSystem.IMPERIAL
        coEvery { plantRepo.getUserPlant(id) } returns Result.Success(
            storedPlant.copy(germinationSoilTemp = null, matureHeight = null, matureWidth = null, rowSpacing = null)
        )

        // When the plant detail is observed
        val actual = mutableListOf<Result<UserPlantDetailDto, UserGardenError>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase(id).toList(actual) }

        // Then the imperial result has no temperature or length values
        assertThat(actual).containsExactly(
            Result.Success(expectedDetail(UnitSystemDto.IMPERIAL, null, null, null, null))
        )
    }

    @Test
    fun `given the plant detail is observed, when the unit system changes, then the detail is emitted in the new units without reloading`() = runTest {
        // Given the plant detail is observed while the metric system is selected
        val actual = mutableListOf<Result<UserPlantDetailDto, UserGardenError>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase(id).toList(actual) }

        // When the user selects the imperial system
        unitSystem.value = UnitSystem.IMPERIAL

        // Then a second, imperial result follows and the plant and stats were loaded only once
        assertThat(actual).containsExactly(
            Result.Success(
                expectedDetail(
                    UnitSystemDto.METRIC,
                    GerminationSoilTemp(22, 27),
                    MatureHeight(60, 90),
                    MatureWidth(30, 45),
                    RowSpacing(20, 25)
                )
            ),
            Result.Success(
                expectedDetail(
                    UnitSystemDto.IMPERIAL,
                    GerminationSoilTemp(72, 81),
                    MatureHeight(24, 35),
                    MatureWidth(12, 18),
                    RowSpacing(8, 10)
                )
            )
        ).inOrder()
        coVerify(exactly = 1) { plantRepo.getUserPlant(id) }
        coVerify(exactly = 1) { plantCareStatsDataProvider.providePlantCareStatsData(id) }
    }

    @Test
    fun `given the plant cannot be loaded, when the plant detail is requested, then only the failure is returned`() = runTest {
        // Given the repository fails to load the plant
        val error = UserGardenError.Internal(RuntimeException())
        coEvery { plantRepo.getUserPlant(id) } returns Result.Failure(error)

        // When the plant detail is collected until completion
        val actual = useCase(id).toList()

        // Then the single result is that failure and the unit system is never consulted
        assertThat(actual).containsExactly(Result.Failure(error))
        verify(exactly = 0) { unitSystemProvider.provideUnitSystem() }
    }

    @Test
    fun `given care stats cannot be provided, when the plant detail is requested, then the plant is returned without stats`() = runTest {
        // Given the care stats provider fails
        coEvery { plantCareStatsDataProvider.providePlantCareStatsData(id) } throws RuntimeException()

        // When the plant detail is observed
        val actual = mutableListOf<Result<UserPlantDetailDto, UserGardenError>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase(id).toList(actual) }

        // Then the plant detail is returned successfully with no care stats
        assertThat(actual).containsExactly(
            Result.Success(
                expectedDetail(
                    UnitSystemDto.METRIC,
                    GerminationSoilTemp(22, 27),
                    MatureHeight(60, 90),
                    MatureWidth(30, 45),
                    RowSpacing(20, 25),
                    plantCareStats = null
                )
            )
        )
    }
}
