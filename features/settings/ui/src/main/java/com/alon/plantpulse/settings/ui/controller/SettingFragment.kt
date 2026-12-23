package com.alon.plantpulse.settings.ui.controller

import android.os.Bundle
import androidx.preference.PreferenceFragmentCompat
import com.alon.plantpulse.settings.ui.R
import com.alon.plantpulse.settings.ui.theme.AppTheme

/**
 * Settings screen showing the app preferences; currently the app theme
 * (Light/Dark) under the "Appearance" category. Changing the theme applies it immediately.
 */
class SettingFragment : PreferenceFragmentCompat() {

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.settings_preferences, rootKey)
        findPreference<androidx.preference.Preference>(AppTheme.PREF_KEY)
            ?.setOnPreferenceChangeListener { _, newValue ->
                AppTheme.apply(newValue as String)
                true
            }
    }
}
