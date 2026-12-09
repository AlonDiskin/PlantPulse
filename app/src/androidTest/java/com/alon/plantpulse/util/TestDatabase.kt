package com.alon.plantpulse.util

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.alon.plantpulse.plantcare.data.local.converters.PlantCareConverters
import com.alon.plantpulse.plantcare.data.local.dao.PlantLightDiagnosticDao
import com.alon.plantpulse.plantcare.data.local.dao.WateringScheduleDao
import com.alon.plantpulse.plantcare.data.local.entity.PlantLightDiagnosticEntity
import com.alon.plantpulse.plantcare.data.local.entity.WateringScheduleEntity
import com.alon.plantpulse.usergarden.data.local.Plant
import com.alon.plantpulse.usergarden.data.local.PlantConverters
import com.alon.plantpulse.usergarden.data.local.PlantDao
import com.alon.plantpulse.usergarden.data.local.UserPlant
import com.alon.plantpulse.usergarden.data.local.UserPlantDao

@Database(
    entities = [
        Plant::class,
        UserPlant::class,
        WateringScheduleEntity::class,
        PlantLightDiagnosticEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(PlantConverters::class, PlantCareConverters::class)
abstract class TestDatabase : RoomDatabase() {
    abstract fun plantDao(): PlantDao

    abstract fun userPlantDao(): UserPlantDao

    abstract fun wateringScheduleDao(): WateringScheduleDao

    abstract fun plantLightDiagnosticDao(): PlantLightDiagnosticDao
}
