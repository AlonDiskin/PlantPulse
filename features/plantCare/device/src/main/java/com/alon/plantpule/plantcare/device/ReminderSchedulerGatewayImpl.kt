package com.alon.plantpule.plantcare.device

import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.interfaces.ReminderSchedulerGateway
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.alon.plantpulse.plantcare.application.model.RecurrencePattern
import com.alon.plantpulse.plantcare.application.model.WateringSchedule
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * Implementation of [ReminderSchedulerGateway] using Android WorkManager.
 * Schedules watering reminders as background tasks based on the provided schedule.
 */
class ReminderSchedulerGatewayImpl @Inject constructor(
    private val workManager: WorkManager
) : ReminderSchedulerGateway {

    override suspend fun scheduleReminder(schedule: WateringSchedule): Result<Unit, PlantCareError> {
        return try {
            val initialDelay = Duration.between(LocalDateTime.now(), schedule.triggerDateTime)
                .toMillis()
                .coerceAtLeast(0)
            val soundUri = schedule.alertSettings.sound.uriString
            val inputData = workDataOf(
                KEY_PLANT_ID to schedule.plantId,
                KEY_PLANT_NAME to schedule.plantName,
                KEY_MESSAGE to schedule.alertSettings.message,
                KEY_SOUND_URI to soundUri
            )
            val tag = "plant_${schedule.plantId}"
            val uniqueWorkName = "watering_reminder_${schedule.plantId}"

            when (val recurrence = schedule.recurrence) {
                is RecurrencePattern.None -> {
                    val workRequest = OneTimeWorkRequestBuilder<WateringReminderWorker>()
                        .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
                        .setInputData(inputData)
                        .addTag(tag)
                        .build()
                    workManager.enqueueUniqueWork(uniqueWorkName, ExistingWorkPolicy.REPLACE, workRequest)
                }
                is RecurrencePattern.FixedInterval -> {
                    val intervalDays = recurrence.weeksInterval.value * 7L
                    val workRequest = PeriodicWorkRequestBuilder<WateringReminderWorker>(intervalDays, TimeUnit.DAYS)
                        .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
                        .setInputData(inputData)
                        .addTag(tag)
                        .build()
                    workManager.enqueueUniquePeriodicWork(uniqueWorkName, ExistingPeriodicWorkPolicy.REPLACE, workRequest)
                }
                is RecurrencePattern.WeeklyRoutine -> {
                    // For simplicity, scheduling as a weekly recurring task starting from the trigger time.
                    val workRequest = PeriodicWorkRequestBuilder<WateringReminderWorker>(7, TimeUnit.DAYS)
                        .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
                        .setInputData(inputData)
                        .addTag(tag)
                        .build()
                    workManager.enqueueUniquePeriodicWork(uniqueWorkName, ExistingPeriodicWorkPolicy.REPLACE, workRequest)
                }
            }
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(PlantCareError.Internal(e))
        }
    }

    override suspend fun cancelReminder(plantId: Int): Result<Unit, PlantCareError> {
        return try {
            workManager.cancelUniqueWork("watering_reminder_$plantId")
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(PlantCareError.Internal(e))
        }
    }

    companion object {
        const val KEY_PLANT_ID = "plant_id"
        const val KEY_PLANT_NAME = "plant_name"
        const val KEY_MESSAGE = "message"
        const val KEY_SOUND_URI = "sound_uri"
    }
}
