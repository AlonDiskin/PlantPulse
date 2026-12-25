package com.alon.plantpulse.settings.di

import com.alon.plantpulse.settings.api.UnitSystemProvider
import com.alon.plantpulse.settings.data.impl.UnitSystemProviderImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Provides the settings data that the settings feature shares with the rest of the app. */
@Module
@InstallIn(SingletonComponent::class)
abstract class SettingsDataModule {

    // Unscoped, as UnitSystemProviderImpl is itself a @Singleton.
    @Binds
    abstract fun bindUnitSystemProvider(impl: UnitSystemProviderImpl): UnitSystemProvider
}
