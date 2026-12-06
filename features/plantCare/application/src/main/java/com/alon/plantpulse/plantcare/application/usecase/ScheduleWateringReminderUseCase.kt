package com.alon.plantpulse.plantcare.application.usecase

import com.alon.plantpulse.common.application.DefaultDispatcher
import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.interfaces.ReminderRepository
import com.alon.plantpulse.plantcare.application.interfaces.ReminderSchedulerGateway
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.alon.plantpulse.plantcare.application.model.WateringSchedule
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Use case to coordinate saving a watering schedule and scheduling its corresponding reminder.
 *
 * This use case ensures that the schedule is first persisted in the repository before
 * attempting to schedule the actual reminder notification via the gateway.
 */
class ScheduleWateringReminderUseCase @Inject constructor(
    private val repository: ReminderRepository,
    private val schedulerGateway: ReminderSchedulerGateway,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher
) {

    /**
     * Executes the scheduling process.
     *
     * 1. Validates that the reminder message is not empty.
     * 2. Persists the schedule via [repository].
     * 3. Schedules the reminder via [schedulerGateway].
     *
     * @param schedule The [WateringSchedule] to be saved and scheduled.
     * @return A [Result] indicating success ([Unit]) or [PlantCareError] on failure.
     */
    suspend operator fun invoke(schedule: WateringSchedule): Result<Unit, PlantCareError> = withContext(defaultDispatcher) {
        if (schedule.alertSettings.message.isBlank()) {
            return@withContext Result.Failure(PlantCareError.EmptyReminderMessage)
        }

        val saveResult = repository.saveSchedule(schedule)
        if (saveResult is Result.Failure) {
            return@withContext saveResult
        }

        schedulerGateway.scheduleReminder(schedule)
    }
}
