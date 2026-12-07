package com.alon.plantpulse.plantcare.featuretest.di

import android.content.Context
import android.hardware.SensorManager
import androidx.hilt.work.HiltWorkerFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.alon.plantpulse.common.application.DefaultDispatcher
import com.alon.plantpulse.common.application.IoDispatcher
import com.alon.plantpulse.common.application.MainDispatcher
import com.alon.plantpulse.plantcare.api.PlantCareDataProvider
import com.alon.plantpulse.plantcare.data.local.dao.PlantLightDiagnosticDao
import com.alon.plantpulse.plantcare.data.local.dao.WateringScheduleDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TestFeatureProvider {
    @Provides
    @Singleton
    fun providePlantCareDataProvider(): PlantCareDataProvider {
        return mockk()
    }

    @Provides
    @Singleton
    fun provideLightSensor(): SensorManager {
        return mockk()
    }

    @DefaultDispatcher
    @Provides
    @Singleton
    fun provideDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Main

    @IoDispatcher
    @Provides
    @Singleton
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.Main

    @MainDispatcher
    @Provides
    @Singleton
    fun provideMainDispatcher(): CoroutineDispatcher = Dispatchers.Main

    @Provides
    @Singleton
    fun provideApplicationScope(): CoroutineScope = TestScope(UnconfinedTestDispatcher())

    @Singleton
    @Provides
    fun provideTestDatabase(@ApplicationContext context: Context): PlantCareTestDatabase {
        return Room.inMemoryDatabaseBuilder(context, PlantCareTestDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @Singleton
    @Provides
    fun provideWateringScheduleDao(db: PlantCareTestDatabase): WateringScheduleDao {
        return db.wateringScheduleDao()
    }

    @Singleton
    @Provides
    fun providePlantLightDiagnosticDao(db: PlantCareTestDatabase): PlantLightDiagnosticDao {
        return db.plantLightDiagnosticDao()
    }

    @Provides
    @Singleton
    fun provideWorkManager(@ApplicationContext context: Context, workerFactory: HiltWorkerFactory): WorkManager {
        val config = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setExecutor(SynchronousExecutor())
            .setMinimumLoggingLevel(android.util.Log.DEBUG)
            .build()

        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
        return WorkManager.getInstance(context)
    }

    @Singleton
    @Provides
    fun provideApplicationContext(): Context {
        return ApplicationProvider.getApplicationContext()
    }
}