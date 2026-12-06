package com.alon.plantpulse.plantcare.application.usecase

import com.alon.plantpulse.common.application.DefaultDispatcher
import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.interfaces.ReminderRepository
import com.alon.plantpulse.plantcare.application.interfaces.ReminderSchedulerGateway
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Use case to coordinate removing a watering schedule and cancelling its corresponding reminder.
 *
 * This use case ensures that the schedule is removed from the repository before
 * attempting to cancel the actual reminder via the gateway.
 */
class CancelWateringReminderUseCase @Inject constructor(
    private val repository: ReminderRepository,
    private val schedulerGateway: ReminderSchedulerGateway,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher
) {

    /**
     * Executes the cancellation process for a specific plant.
     *
     * @param plantId The unique identifier of the plant whose reminder should be cancelled.
     * @return A [Result] indicating success ([Unit]) or [PlantCareError] on failure.
     */
    suspend operator fun invoke(plantId: Int): Result<Unit, PlantCareError> = withContext(defaultDispatcher) {
        val removeResult = repository.removeSchedule(plantId)
        if (removeResult is Result.Failure) {
            return@withContext removeResult
        }

        schedulerGateway.cancelReminder(plantId)
    }
}
