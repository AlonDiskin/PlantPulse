package com.alon.plantpule.plantcare.device

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.alon.plantpulse.common.application.Result.Failure
import com.alon.plantpulse.common.application.Result.Success
import com.alon.plantpulse.plantcare.application.model.WateringNotification
import com.alon.plantpulse.plantcare.application.usecase.LaunchWateringReminderUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class WateringReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val launchWateringReminderUseCase: LaunchWateringReminderUseCase
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        // 1) extract the data that sent to worker
        val plantId = inputData.getInt(ReminderSchedulerGatewayImpl.KEY_PLANT_ID, -1)
        val plantName = inputData.getString(ReminderSchedulerGatewayImpl.KEY_PLANT_NAME) ?: "Plant"
        val message = inputData.getString(ReminderSchedulerGatewayImpl.KEY_MESSAGE) ?: "Time to water your plant!"
        val soundUriString = inputData.getString(ReminderSchedulerGatewayImpl.KEY_SOUND_URI) ?: ""
        val data = WateringNotification(plantId, plantName, message, soundUriString)

        // launch notification via use case
        return when (launchWateringReminderUseCase(data)) {
            is Success -> Result.success()
            is Failure -> Result.failure()
        }
    }
}
