package com.alon.plantpulse.journey

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.test.core.app.ApplicationProvider.getApplicationContext
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.openActionBarOverflowOrOptionsMenu
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.hasSibling
import androidx.test.espresso.matcher.ViewMatchers.isChecked
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.platform.app.InstrumentationRegistry.getInstrumentation
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import com.alon.plantpulse.settings.ui.theme.AppTheme
import com.alon.plantpulse.util.DeviceUtil
import com.google.common.truth.Truth.assertThat
import com.mauriciotogneri.greencoffee.GreenCoffeeSteps
import com.mauriciotogneri.greencoffee.annotations.And
import com.mauriciotogneri.greencoffee.annotations.Given
import com.mauriciotogneri.greencoffee.annotations.Then
import com.mauriciotogneri.greencoffee.annotations.When
import org.hamcrest.Matchers.allOf

/**
 * Steps of the `change_app_theme_journey.feature` journey: the user opens the settings screen
 * from the home overflow menu and switches the app theme from "Light" to "Dark".
 */
class ChangeThemePrefJourney : GreenCoffeeSteps() {

    /**
     * Removes any saved theme and applies the app's startup theme. The Hilt test application
     * replaces the production one, so its startup call is made here.
     */
    @Given("^user has not changed app theme before$")
    fun userHasNotChangedAppThemeBefore() {
        clearSavedTheme()
        getInstrumentation().runOnMainSync { AppTheme.applySaved(getApplicationContext()) }
    }

    /** Launches the app as from the device launcher. */
    @When("^user open app from device home$")
    fun userOpenAppFromDeviceHome() {
        DeviceUtil.launchApp()
    }

    /** Opens the settings screen through the home overflow menu. */
    @And("^open settings screen$")
    fun openSettingsScreen() {
        openActionBarOverflowOrOptionsMenu(getApplicationContext<Context>())
        onView(withText(SETTINGS_MENU_TITLE)).perform(click())
        waitForText(THEME_PREFERENCE_TITLE)
        onView(withText(THEME_PREFERENCE_TITLE)).check(matches(isDisplayed()))
    }

    /** Opens the theme selection dialog. */
    @When("^he open the app theme preference selection menu$")
    fun heOpenTheAppThemePreferenceSelectionMenu() {
        onView(withText(THEME_PREFERENCE_TITLE)).perform(click())
    }

    /** Verifies the selection dialog is shown with [theme] checked. */
    @Then("^app should show current selected theme as \"(\\w+)\"$")
    fun appShouldShowCurrentSelectedThemeAs(theme: String) {
        onView(withText(THEME_PREFERENCE_TITLE))
            .inRoot(isDialog())
            .check(matches(isDisplayed()))
        onView(withText(theme))
            .inRoot(isDialog())
            .check(matches(allOf(isDisplayed(), isChecked())))
    }

    /** Selects [theme] in the open dialog. */
    @When("^he select the \"(\\w+)\" theme$")
    fun heSelectTheTheme(theme: String) {
        onView(withText(theme))
            .inRoot(isDialog())
            .perform(click())
    }

    /** Verifies [theme] is applied to the app and shown as the preference value. */
    @Then("^app should change app theme to \"(\\w+)\"$")
    fun appShouldChangeAppThemeTo(theme: String) {
        val (nightMode, uiModeNight) = when (theme) {
            "Dark" -> AppCompatDelegate.MODE_NIGHT_YES to Configuration.UI_MODE_NIGHT_YES
            "Light" -> AppCompatDelegate.MODE_NIGHT_NO to Configuration.UI_MODE_NIGHT_NO
            else -> throw AssertionError("Unknown theme: $theme")
        }

        // The theme change recreates the activity
        getInstrumentation().waitForIdleSync()
        waitForText(theme)

        onView(
            allOf(
                withId(android.R.id.summary),
                hasSibling(withText(THEME_PREFERENCE_TITLE))
            )
        ).check(matches(allOf(isDisplayed(), withText(theme))))

        assertThat(AppCompatDelegate.getDefaultNightMode()).isEqualTo(nightMode)
        val uiMode = resumedActivity().resources.configuration.uiMode
        assertThat(uiMode and Configuration.UI_MODE_NIGHT_MASK).isEqualTo(uiModeNight)
    }

    // Waits until a view with the exact text is on screen; the following assertion reports failures.
    private fun waitForText(text: String) {
        DeviceUtil.getDevice().wait(Until.hasObject(By.text(text)), TIMEOUT_MS)
    }

    // Returns the activity currently in the resumed stage.
    private fun resumedActivity(): Activity {
        var activity: Activity? = null
        getInstrumentation().runOnMainSync {
            activity = ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED)
                .firstOrNull()
        }
        return activity ?: throw AssertionError("No resumed activity")
    }

    companion object {
        private const val SETTINGS_MENU_TITLE = "Settings"
        private const val THEME_PREFERENCE_TITLE = "App theme"
        private const val TIMEOUT_MS = 5000L

        /** Removes the saved theme choice from the app's default shared preferences. */
        fun clearSavedTheme() {
            val context = getApplicationContext<Context>()
            context.getSharedPreferences("${context.packageName}_preferences", Context.MODE_PRIVATE)
                .edit()
                .remove(AppTheme.PREF_KEY)
                .commit()
        }
    }
}
