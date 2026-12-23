package com.alon.plantpulse.settings.ui.controller

import android.content.Context
import android.os.Looper
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.testing.launchFragmentInContainer
import androidx.preference.ListPreference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.isChecked
import androidx.test.espresso.matcher.ViewMatchers.isNotChecked
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.LooperMode

/** Robolectric tests for [SettingFragment]: the app theme preference. */
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
class SettingFragmentTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit()
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_UNSPECIFIED)
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun launch() = launchFragmentInContainer<SettingFragment>(
        themeResId = com.google.android.material.R.style.Theme_Material3_DayNight_NoActionBar
    )

    private fun themePreference(scenario: androidx.fragment.app.testing.FragmentScenario<SettingFragment>): ListPreference {
        var pref: ListPreference? = null
        scenario.onFragment { pref = it.findPreference("pref_app_theme") }
        return pref!!
    }

    @Test
    fun `given the settings screen, when it is shown, then the Appearance category holds the App theme preference`() {
        // Given the settings fragment is launched
        val scenario = launch()
        idle()

        // When the screen is displayed (inspect its preferences)
        var category: PreferenceCategory? = null
        scenario.onFragment { category = it.preferenceScreen.getPreference(0) as PreferenceCategory }

        // Then the category is "Appearance" and holds "App theme"
        assertThat(category!!.title.toString()).isEqualTo("Appearance")
        assertThat(category!!.getPreference(0).title.toString()).isEqualTo("App theme")
    }

    @Test
    fun `given no saved choice, when the screen is shown, then the App theme summary is Light`() {
        // Given nothing was ever saved (cleared in setUp)

        // When the screen is shown
        val scenario = launch()
        idle()

        // Then the summary shows "Light"
        assertThat(themePreference(scenario).summary.toString()).isEqualTo("Light")
    }

    @Test
    fun `given the settings screen, when App theme is clicked, then a dialog offers Light and Dark with Light checked`() {
        // Given the settings screen is shown
        launch()
        idle()

        // When the "App theme" preference is clicked
        onView(withText("App theme")).perform(click())
        idle()

        // Then a dialog titled "App theme" lists Light and Dark with Light checked
        onView(withText("App theme")).inRoot(isDialog()).check(matches(isDisplayed()))
        onView(withText("Light")).inRoot(isDialog()).check(matches(isChecked()))
        onView(withText("Dark")).inRoot(isDialog()).check(matches(isNotChecked()))
    }

    @Test
    fun `given the dialog is open, when Dark is selected, then dark is saved, summary is Dark and night mode is on`() {
        // Given the theme dialog is open
        val scenario = launch()
        idle()
        onView(withText("App theme")).perform(click())
        idle()

        // When "Dark" is selected
        onView(withText("Dark")).inRoot(isDialog()).perform(click())
        idle()

        // Then "dark" is persisted, the summary reads Dark and night mode is forced on
        val saved = PreferenceManager.getDefaultSharedPreferences(context).getString("pref_app_theme", null)
        assertThat(saved).isEqualTo("dark")
        assertThat(themePreference(scenario).summary.toString()).isEqualTo("Dark")
        assertThat(AppCompatDelegate.getDefaultNightMode()).isEqualTo(AppCompatDelegate.MODE_NIGHT_YES)
    }

    @Test
    fun `given dark was chosen, when Light is selected, then light is saved and night mode is off`() {
        // Given the dark theme is already chosen
        PreferenceManager.getDefaultSharedPreferences(context).edit()
            .putString("pref_app_theme", "dark").commit()
        launch()
        idle()
        onView(withText("App theme")).perform(click())
        idle()

        // When "Light" is selected
        onView(withText("Light")).inRoot(isDialog()).perform(click())
        idle()

        // Then "light" is persisted and night mode is forced off
        val saved = PreferenceManager.getDefaultSharedPreferences(context).getString("pref_app_theme", null)
        assertThat(saved).isEqualTo("light")
        assertThat(AppCompatDelegate.getDefaultNightMode()).isEqualTo(AppCompatDelegate.MODE_NIGHT_NO)
    }
}
