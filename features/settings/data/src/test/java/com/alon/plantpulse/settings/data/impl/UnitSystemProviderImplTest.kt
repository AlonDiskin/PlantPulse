package com.alon.plantpulse.settings.data.impl

import android.content.Context
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.alon.plantpulse.settings.api.UnitSystem
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.LooperMode

/**
 * Unit tests for [UnitSystemProviderImpl] using Robolectric and real [SharedPreferences].
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
class UnitSystemProviderImplTest {

    private lateinit var preferences: SharedPreferences
    private lateinit var provider: UnitSystemProviderImpl

    @Before
    fun setUp() {
        preferences = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences("test_preferences", Context.MODE_PRIVATE)
        provider = UnitSystemProviderImpl(preferences)
    }

    @Test
    fun whenProvidingUnitSystem_WithNothingSaved_ShouldEmitMetric() = runTest {
        // Given no unit system has ever been saved

        // When the unit system is collected
        provider.provideUnitSystem().test {
            // Then metric is emitted as the default
            assertThat(awaitItem()).isEqualTo(UnitSystem.METRIC)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun whenProvidingUnitSystem_WithImperialSaved_ShouldEmitImperialFirst() = runTest {
        // Given imperial is the saved choice
        saveUnitSystem("imperial")

        // When the unit system is collected
        provider.provideUnitSystem().test {
            // Then imperial is the first value
            assertThat(awaitItem()).isEqualTo(UnitSystem.IMPERIAL)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun whenProvidingUnitSystem_WithMetricSaved_ShouldEmitMetricFirst() = runTest {
        // Given metric is the saved choice
        saveUnitSystem("metric")

        // When the unit system is collected
        provider.provideUnitSystem().test {
            // Then metric is the first value
            assertThat(awaitItem()).isEqualTo(UnitSystem.METRIC)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun whenUnitSystemChanges_WithActiveCollector_ShouldEmitEachNewValue() = runTest {
        // Given metric is saved and already received by a collector
        saveUnitSystem("metric")

        provider.provideUnitSystem().test {
            assertThat(awaitItem()).isEqualTo(UnitSystem.METRIC)

            // When the choice is switched to imperial and then back to metric
            saveUnitSystem("imperial")
            val afterFirstChange = awaitItem()
            saveUnitSystem("metric")
            val afterSecondChange = awaitItem()

            // Then each new value is emitted in turn
            assertThat(afterFirstChange).isEqualTo(UnitSystem.IMPERIAL)
            assertThat(afterSecondChange).isEqualTo(UnitSystem.METRIC)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun whenAnotherPreferenceChanges_WithActiveCollector_ShouldNotReadOrEmitAgain() = runTest {
        // Given a collector that received the current value, with reads of the preferences counted
        val countingPreferences = ReadCountingPreferences(preferences)
        provider = UnitSystemProviderImpl(countingPreferences)

        provider.provideUnitSystem().test {
            assertThat(awaitItem()).isEqualTo(UnitSystem.METRIC)
            val readsBeforeChange = countingPreferences.stringReads

            // When an unrelated preference is saved
            preferences.edit().putString("pref_app_theme", "dark").commit()
            shadowOf(Looper.getMainLooper()).idle()
            testScheduler.advanceUntilIdle()

            // Then the unit system is neither read again nor emitted
            assertThat(countingPreferences.stringReads).isEqualTo(readsBeforeChange)
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun whenProvidingUnitSystem_WithUnknownValueSaved_ShouldEmitMetric() = runTest {
        // Given an unrecognised value is saved
        saveUnitSystem("nautical")

        // When the unit system is collected
        provider.provideUnitSystem().test {
            // Then metric is emitted
            assertThat(awaitItem()).isEqualTo(UnitSystem.METRIC)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun whenPreferencesCleared_WithImperialSaved_ShouldEmitMetric() = runTest {
        // Given imperial is saved and already received by a collector
        saveUnitSystem("imperial")

        provider.provideUnitSystem().test {
            assertThat(awaitItem()).isEqualTo(UnitSystem.IMPERIAL)

            // When all preferences are cleared
            preferences.edit().clear().commit()
            shadowOf(Looper.getMainLooper()).idle()

            // Then the default, metric, is emitted
            assertThat(awaitItem()).isEqualTo(UnitSystem.METRIC)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun whenCollectionCancelled_WithRegisteredListener_ShouldUnregisterSameListener() = runTest {
        // Given preferences that record the registered and unregistered listeners
        val mockPreferences: SharedPreferences = mockk(relaxed = true)
        val registered = slot<OnSharedPreferenceChangeListener>()
        val unregistered = slot<OnSharedPreferenceChangeListener>()
        every { mockPreferences.getString(any(), any()) } returns "metric"
        every { mockPreferences.registerOnSharedPreferenceChangeListener(capture(registered)) } returns Unit
        every { mockPreferences.unregisterOnSharedPreferenceChangeListener(capture(unregistered)) } returns Unit
        provider = UnitSystemProviderImpl(mockPreferences)

        provider.provideUnitSystem().test {
            awaitItem()

            // When collection is cancelled
            cancelAndIgnoreRemainingEvents()
        }
        testScheduler.advanceUntilIdle()

        // Then the very listener that was registered is unregistered
        verify(exactly = 1) { mockPreferences.registerOnSharedPreferenceChangeListener(any()) }
        verify(exactly = 1) { mockPreferences.unregisterOnSharedPreferenceChangeListener(any()) }
        assertThat(unregistered.captured).isSameInstanceAs(registered.captured)
    }

    // Saves a raw unit system value the way the settings screen does.
    private fun saveUnitSystem(value: String) {
        preferences.edit().putString("pref_unit_system", value).commit()
        shadowOf(Looper.getMainLooper()).idle()
    }

    /** Real preferences that additionally count how often a string value is read. */
    private class ReadCountingPreferences(
        private val delegate: SharedPreferences,
    ) : SharedPreferences by delegate {

        /** Number of [getString] calls made through this instance. */
        var stringReads = 0
            private set

        /** Counts the read and returns the delegate's value. */
        override fun getString(key: String?, defValue: String?): String? {
            stringReads++
            return delegate.getString(key, defValue)
        }
    }
}
