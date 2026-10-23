package com.alon.plantpulse.plantcare.application.usecase

import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.interfaces.NotificationSoundRepository
import com.alon.plantpulse.plantcare.application.model.NotificationSound
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import javax.inject.Inject

/**
 * Use case to retrieve all notification sounds available on the device.
 * This can be used to let users select a custom sound for their plant care reminders.
 */
class GetNotificationSoundsUseCase @Inject constructor(
    private val repository: NotificationSoundRepository
) {

    /**
     * Executes the retrieval process by calling the repository for all available sounds.
     *
     * @return A [Result] containing a [List] of [NotificationSound] on success, or [PlantCareError] on failure.
     */
    suspend operator fun invoke(): Result<List<NotificationSound>, PlantCareError> {
        return repository.getAllSounds()
    }
}
