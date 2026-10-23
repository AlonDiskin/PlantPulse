package com.alon.plantpulse.plantcare.application.interfaces

import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.model.NotificationSound
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import kotlinx.coroutines.flow.Flow

/**
 * Interface for retrieving notification sounds available on the device.
 * Implementation resides in the :data module as it requires Android SDK APIs.
 */
interface NotificationSoundRepository {

    /**
     * Retrieves the system default notification sound.
     */
    suspend fun getDefaultSound(): Result<NotificationSound, PlantCareError>

    /**
     * Retrieves all available notification sounds on the device.
     */
    suspend fun getAllSounds(): Result<List<NotificationSound>, PlantCareError>
}
