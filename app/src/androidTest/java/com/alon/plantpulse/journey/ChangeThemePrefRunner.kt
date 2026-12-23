package com.alon.plantpulse.journey

import androidx.appcompat.app.AppCompatDelegate
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry.getInstrumentation
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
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

/**
 * Runs the scenarios of `change_app_theme_journey.feature` with [ChangeThemePrefJourney],
 * restoring the default light theme after each one.
 */
@HiltAndroidTest
@RunWith(Parameterized::class)
@LargeTest
class ChangeThemePrefRunner(scenario: ScenarioConfig) :  GreenCoffeeTest(scenario) {

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun scenarios(): Iterable<ScenarioConfig> {
            return GreenCoffeeConfig()
                .withFeatureFromAssets("assets/feature/change_app_theme_journey.feature")
                .scenarios()
        }
    }

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    /** Runs one scenario of the feature. */
    @Test
    fun test() {
        hiltRule.inject()
        start(ChangeThemePrefJourney())
    }

    /** Removes the saved theme and returns the app to the light theme. */
    @After
    fun resetTheme() {
        // Finish active activities FIRST so night mode change does not trigger an Activity relaunch on a destroyed Hilt component
        getInstrumentation().runOnMainSync {
            val monitor = ActivityLifecycleMonitorRegistry.getInstance()
            val stages = listOf(Stage.RESUMED, Stage.STARTED, Stage.PAUSED, Stage.STOPPED)
            stages.flatMap { monitor.getActivitiesInStage(it) }.forEach { activity ->
                activity.finish()
            }
        }

        ChangeThemePrefJourney.clearSavedTheme()
        getInstrumentation().runOnMainSync {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }
    }
}
