package com.alon.plantpulse.settings.ui.theme

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Unit tests for [AppTheme]: mapping the saved theme choice to the app night mode. */
@RunWith(AndroidJUnit4::class)
class AppThemeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit()
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_UNSPECIFIED)
    }

    @Test
    fun `given no saved theme, when the saved theme is applied, then light mode is set`() {
        // Given no theme choice has ever been saved (cleared in setUp)

        // When the saved theme is applied
        AppTheme.applySaved(context)

        // Then the app night mode is forced to light
        assertThat(AppCompatDelegate.getDefaultNightMode())
            .isEqualTo(AppCompatDelegate.MODE_NIGHT_NO)
    }

    @Test
    fun `given dark saved, when the saved theme is applied, then dark mode is set`() {
        // Given the dark theme was saved
        PreferenceManager.getDefaultSharedPreferences(context).edit()
            .putString("pref_app_theme", "dark").commit()

        // When the saved theme is applied
        AppTheme.applySaved(context)

        // Then the app night mode is forced to dark
        assertThat(AppCompatDelegate.getDefaultNightMode())
            .isEqualTo(AppCompatDelegate.MODE_NIGHT_YES)
    }
}
