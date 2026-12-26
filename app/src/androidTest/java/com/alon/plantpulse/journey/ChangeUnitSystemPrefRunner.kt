package com.alon.plantpulse.journey

import androidx.test.filters.LargeTest
import com.alon.plantpulse.util.TestDatabase
import com.mauriciotogneri.greencoffee.GreenCoffeeConfig
import com.mauriciotogneri.greencoffee.GreenCoffeeTest
import com.mauriciotogneri.greencoffee.ScenarioConfig
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import javax.inject.Inject

/**
 * Runs the scenarios of `change_app_units_journey.feature` with [ChangeUnitSystemPrefJourney],
 * restoring the default unit system after each one.
 */
@HiltAndroidTest
@RunWith(Parameterized::class)
@LargeTest
class ChangeUnitSystemPrefRunner(scenario: ScenarioConfig) : GreenCoffeeTest(scenario) {

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun scenarios(): Iterable<ScenarioConfig> {
            return GreenCoffeeConfig()
                .withFeatureFromAssets("assets/feature/change_app_units_journey.feature")
                .scenarios()
        }
    }

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    /** The in-memory database behind the app under test. */
    @Inject
    lateinit var db: TestDatabase

    /** Runs one scenario of the feature. */
    @Test
    fun test() {
        hiltRule.inject()
        start(ChangeUnitSystemPrefJourney(db))
    }

    /** Removes the saved unit system, so the default applies again. */
    @After
    fun resetUnitSystem() {
        ChangeUnitSystemPrefJourney.clearSavedUnitSystem()
    }
}
