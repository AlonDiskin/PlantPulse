package com.alon.plantpulse.di

import android.hardware.SensorManager
import com.alon.plantpulse.plantcare.di.PlantCareAppModule
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import io.mockk.mockk
import javax.inject.Singleton

@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [PlantCareAppModule::class]
)
object TestAppSensorModule {
    @Provides
    @Singleton
    fun provideLightSensor(): SensorManager {
        return mockk()
    }
}