package com.alon.plantpulse.plantcare.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.alon.plantpulse.plantcare.data.local.entity.PlantLightDiagnosticEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for plant light diagnostics.
 */
@Dao
interface PlantLightDiagnosticDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(diagnostic: PlantLightDiagnosticEntity)

    @Query("SELECT * FROM plant_light_diagnostics WHERE plantId = :plantId")
    fun getDiagnosticForPlant(plantId: Int): Flow<PlantLightDiagnosticEntity?>

    @Query("DELETE FROM plant_light_diagnostics WHERE plantId = :plantId")
    suspend fun deleteForPlant(plantId: Int)
}
