package com.alon.plantpulse.di

import android.content.Context
import android.hardware.SensorManager
import androidx.hilt.work.HiltWorkerFactory
import androidx.room.Room
import androidx.work.Configuration
import androidx.work.WorkManager
import androidx.work.impl.utils.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.alon.plantpulse.plantcare.data.local.dao.WateringScheduleDao
import com.alon.plantpulse.plantcare.di.PlantCareAppModule
import com.alon.plantpulse.usergarden.data.local.PlantDao
import com.alon.plantpulse.usergarden.data.local.UserPlantDao
import com.alon.plantpulse.util.TestDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import io.mockk.mockk
import javax.inject.Singleton

@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [PlantCareAppModule::class, AppDataModule::class]
)
object TestAppModule {
    @Provides
    @Singleton
    fun provideLightSensor(): SensorManager {
        return mockk(relaxed = true)
    }

    @Singleton
    @Provides
    fun provideTestDatabase(@ApplicationContext context: Context): TestDatabase {
        return Room.inMemoryDatabaseBuilder(context, TestDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @Singleton
    @Provides
    fun providePlantDao(db: TestDatabase): PlantDao {
        return db.plantDao()
    }

    @Singleton
    @Provides
    fun provideUserPlantDao(db: TestDatabase): UserPlantDao {
        return db.userPlantDao()
    }

    @Singleton
    @Provides
    fun provideWateringScheduleDao(db: TestDatabase): WateringScheduleDao {
        return db.wateringScheduleDao()
    }

    @Singleton
    @Provides
    fun providePlantLightDiagnosticDao(db: TestDatabase): com.alon.plantpulse.plantcare.data.local.dao.PlantLightDiagnosticDao {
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
}