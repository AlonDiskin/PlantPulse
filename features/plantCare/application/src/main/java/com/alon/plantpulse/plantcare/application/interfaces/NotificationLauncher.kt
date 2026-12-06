package com.alon.plantpulse.plantcare.application.interfaces

import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.alon.plantpulse.plantcare.application.model.WateringNotification

interface NotificationLauncher {

    suspend fun launchNotification(data: WateringNotification): Result<Unit, PlantCareError>
}