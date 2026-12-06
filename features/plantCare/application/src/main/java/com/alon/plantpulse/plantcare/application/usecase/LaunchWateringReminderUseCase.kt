package com.alon.plantpulse.plantcare.application.usecase

import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.interfaces.NotificationLauncher
import com.alon.plantpulse.plantcare.application.interfaces.ReminderRepository
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.alon.plantpulse.plantcare.application.model.RecurrencePattern
import com.alon.plantpulse.plantcare.application.model.ScheduleResult
import com.alon.plantpulse.plantcare.application.model.WateringNotification
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class LaunchWateringReminderUseCase @Inject constructor(
    private val reminderRepository: ReminderRepository,
    private val notificationLauncher: NotificationLauncher
) {

    /**
     * Executes the process of firing a watering reminder.
     *
     * 1. Checks the persistence for the existing schedule.
     * 2. Removes the persisted schedule from the repository only if it's a one-time reminder (RecurrencePattern.None).
     * 3. Triggers the actual notification display via the launcher.
     *
     * @param data The notification details to be processed.
     * @return A [Result] indicating success ([Unit]) or [PlantCareError] on failure.
     */
    suspend operator fun invoke(data: WateringNotification): Result<Unit, PlantCareError> {
        val scheduleFlowResult = reminderRepository.getSchedule(data.plantId).first()

        if (scheduleFlowResult is Result.Success) {
            val scheduleResult = scheduleFlowResult.data
            if (scheduleResult is ScheduleResult.Found && scheduleResult.schedule.recurrence is RecurrencePattern.None) {
                val removeResult = reminderRepository.removeSchedule(data.plantId)
                if (removeResult is Result.Failure) {
                    return removeResult
                }
            }
        }

        return notificationLauncher.launchNotification(data)
    }
}
