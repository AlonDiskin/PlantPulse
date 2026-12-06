package com.alon.plantpulse.plantcare.application.interfaces

import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.alon.plantpulse.plantcare.application.model.WateringSchedule
import com.alon.plantpulse.common.application.Result

// In :application:interfaces
interface ReminderSchedulerGateway {
    /**
     * Schedules a deferred task to alert the user.
     * Logic maps this to WorkManager in the :device or :data layer.
     */
    suspend fun scheduleReminder(schedule: WateringSchedule): Result<Unit, PlantCareError>

    suspend fun cancelReminder(plantId: Int): Result<Unit, PlantCareError>
}