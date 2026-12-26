package com.alon.plantpulse.settings.ui.controller

import android.os.Bundle
import androidx.preference.PreferenceFragmentCompat
import com.alon.plantpulse.settings.ui.R
import com.alon.plantpulse.settings.ui.theme.AppTheme

/**
 * Settings screen showing the app preferences: the app theme (Light/Dark) under the
 * "Appearance" category and the unit system (Metric/Imperial, Metric by default) under
 * the "Units" category.
 *
 * Changing the theme applies it immediately. The unit system choice is saved by its
 * [androidx.preference.ListPreference], and the rest of the app follows the saved value.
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
