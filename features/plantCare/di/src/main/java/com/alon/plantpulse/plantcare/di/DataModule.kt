package com.alon.plantpulse.plantcare.di

import com.alon.plantpulse.plantcare.application.interfaces.PlantLightDiagnosticRepository
import com.alon.plantpulse.plantcare.application.interfaces.ReminderRepository
import com.alon.plantpulse.plantcare.application.interfaces.NotificationSoundRepository
import com.alon.plantpulse.plantcare.data.impl.NotificationSoundRepositoryImpl
import com.alon.plantpulse.plantcare.data.impl.PlantLightDiagnosticRepositoryImpl
import com.alon.plantpulse.plantcare.data.impl.PlantCareStatsDataProviderImpl
import com.alon.plantpulse.plantcare.data.impl.ReminderRepositoryImpl
import com.alon.plantpulse.usergarden.api.PlantCareStatsDataProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Singleton
    @Binds
    abstract fun bindPlantCareRepository(impl: ReminderRepositoryImpl): ReminderRepository

    @Singleton
    @Binds
    abstract fun bindNotificationRepository(impl: NotificationSoundRepositoryImpl): NotificationSoundRepository

    @Singleton
    @Binds
    abstract fun bindPlantLightDiagnosticRepository(impl: PlantLightDiagnosticRepositoryImpl): PlantLightDiagnosticRepository

    @Singleton
    @Binds
    abstract fun bindPlantCareStatsDataProvider(impl: PlantCareStatsDataProviderImpl): PlantCareStatsDataProvider

}