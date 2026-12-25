package com.alon.plantpulse.settings.data.impl

import android.content.SharedPreferences
import com.alon.plantpulse.settings.api.UnitSystem
import com.alon.plantpulse.settings.api.UnitSystemProvider
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

// The key and value below duplicate `pref_unit_system` in strings.xml and `unit_system_values` in
// arrays.xml of :features:settings:ui. This module cannot depend on ui, so keep them in sync.
private const val KEY_UNIT_SYSTEM = "pref_unit_system"
private const val VALUE_IMPERIAL = "imperial"

/**
 * [UnitSystemProvider] backed by [SharedPreferences].
 *
 * Reads the choice saved by the settings screen and follows later changes through a
 * [SharedPreferences.OnSharedPreferenceChangeListener] that is registered only while
 * the returned flow is being collected.
 *
 * @param sharedPreferences the preferences file the settings screen writes to.
 */
@Singleton
class UnitSystemProviderImpl @Inject constructor(
    private val sharedPreferences: SharedPreferences,
) : UnitSystemProvider {

    /**
     * Observes the saved unit system.
     *
     * @return a flow that emits the current value, then each distinct change, and never
     * completes on its own. [UnitSystem.METRIC] stands for a missing or unknown value.
     */
    override fun provideUnitSystem(): Flow<UnitSystem> = callbackFlow {
        // Held locally until awaitClose, as SharedPreferences only keeps a weak reference to it.
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            // Android 11+ reports a null key when the preferences are cleared.
            if (key == null || key == KEY_UNIT_SYSTEM) trySend(Unit)
        }
        sharedPreferences.registerOnSharedPreferenceChangeListener(listener)
        trySend(Unit)
        awaitClose { sharedPreferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
        // The callback only signals; reading here means an older value never overwrites a newer one.
        .conflate()
        .map { readUnitSystem() }
        .distinctUntilChanged()

    // Reads the saved value, falling back to metric for anything but imperial.
    private fun readUnitSystem(): UnitSystem =
        if (sharedPreferences.getString(KEY_UNIT_SYSTEM, null) == VALUE_IMPERIAL) {
            UnitSystem.IMPERIAL
        } else {
            UnitSystem.METRIC
        }
}
