package com.alon.plantpulse.di

import android.content.Context
import androidx.room.Room
import com.alon.plantpulse.db.AppDatabase
import com.alon.plantpulse.plantcare.data.local.dao.PlantLightDiagnosticDao
import com.alon.plantpulse.plantcare.data.local.dao.WateringScheduleDao
import com.alon.plantpulse.usergarden.data.local.PlantDao
import com.alon.plantpulse.usergarden.data.local.UserPlantDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppDataModule {

    @Singleton
    @Provides
    fun provideTestDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .build()
    }

    @Singleton
    @Provides
    fun providePlantDao(db: AppDatabase): PlantDao {
        return db.plantDao()
    }

    @Singleton
    @Provides
    fun provideUserPlantDao(db: AppDatabase): UserPlantDao {
        return db.userPlantDao()
    }

    @Singleton
    @Provides
    fun provideWateringScheduleDao(db: AppDatabase): WateringScheduleDao {
        return db.wateringScheduleDao()
    }

    @Singleton
    @Provides
    fun providePlantLightDiagnosticDao(db: AppDatabase): PlantLightDiagnosticDao {
        return db.plantLightDiagnosticDao()
    }
}