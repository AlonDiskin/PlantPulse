package com.alon.plantpulse.settings.ui.theme

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.preference.PreferenceManager

/**
 * Maps the saved app theme choice ("light" or "dark") to the
 * [AppCompatDelegate] night mode. Light is the default.
 */
object AppTheme {

    /** Preference key under which the theme choice is stored. */
    const val PREF_KEY = "pref_app_theme"

    /** Value stored for the light theme (the default). */
    const val LIGHT = "light"

    /** Value stored for the dark theme. */
    const val DARK = "dark"

    /** Applies the night mode matching [value]; unknown values fall back to light. */
    fun apply(value: String) {
        AppCompatDelegate.setDefaultNightMode(
            if (value == DARK) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    /** Reads the saved theme from default shared preferences (light if none) and applies it. */
    fun applySaved(context: Context) {
        val saved = PreferenceManager.getDefaultSharedPreferences(context)
            .getString(PREF_KEY, LIGHT) ?: LIGHT
        apply(saved)
    }
}
