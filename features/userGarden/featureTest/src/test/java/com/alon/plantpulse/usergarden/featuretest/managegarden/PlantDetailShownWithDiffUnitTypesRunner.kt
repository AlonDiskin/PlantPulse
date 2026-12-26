package com.alon.plantpulse.usergarden.featuretest.managegarden

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.alon.plantpulse.settings.api.UnitSystemProvider
import com.alon.plantpulse.usergarden.api.PlantCareStatsDataProvider
import com.alon.plantpulse.usergarden.featuretest.util.TestDatabase
import com.mauriciotogneri.greencoffee.GreenCoffeeConfig
import com.mauriciotogneri.greencoffee.GreenCoffeeTest
import com.mauriciotogneri.greencoffee.Scenario
import com.mauriciotogneri.greencoffee.ScenarioConfig
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import java.util.Locale
import javax.inject.Inject

/**
 * Runs the `@match-data-to-unit-system` scenario outline of `manage_garden_plants.feature`,
 * once per example, with [PlantDetailShownWithDiffUnitTypesSteps] on Robolectric.
 */
@HiltAndroidTest
@RunWith(ParameterizedRobolectricTestRunner::class)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(application = HiltTestApplication::class)
class PlantDetailShownWithDiffUnitTypesRunner(scenario: ScenarioConfig) : GreenCoffeeTest(scenario) {

    companion object {
        /** The scenarios to run, one for each example of the outline. */
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters
        fun data(): Collection<Array<Any>> {
            val res = ArrayList<Array<Any>>()
            val scenarioConfigs = GreenCoffeeConfig()
                .withFeatureFromAssets("feature/manage_garden_plants.feature")
                .withTags("@match-data-to-unit-system")
                .scenarios()

            for (scenarioConfig in scenarioConfigs) {
                res.add(arrayOf(scenarioConfig))
            }

            return res
        }
    }

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @get:Rule
    var hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var db: TestDatabase

    @Inject
    lateinit var unitSystemProvider: UnitSystemProvider

    @Inject
    lateinit var plantCareStatsDataProvider: PlantCareStatsDataProvider

    /** Runs one example of the scenario outline. */
    @Test
    fun test() {
        hiltRule.inject()
        start(
            PlantDetailShownWithDiffUnitTypesSteps(
                db.plantDao(),
                db.userPlantDao(),
                unitSystemProvider,
                plantCareStatsDataProvider
            )
        )
    }

    override fun afterScenarioEnds(scenario: Scenario?, locale: Locale?) {
        super.afterScenarioEnds(scenario, locale)
        db.close()
    }
}
