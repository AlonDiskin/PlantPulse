package com.alon.plantpule.plantcare.device

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.alon.plantpulse.common.application.Result.Failure
import com.alon.plantpulse.common.application.Result.Success
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.alon.plantpulse.plantcare.application.model.WateringNotification
import com.alon.plantpulse.plantcare.application.usecase.LaunchWateringReminderUseCase
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class WateringReminderWorkerTest {

    private lateinit var context: Context
    private val launchWateringReminderUseCase: LaunchWateringReminderUseCase = mockk()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `doWork should return success when use case returns success`() = runTest {
        // Given
        val plantId = 1
        val plantName = "Fern"
        val message = "Water me!"
        val soundUri = "uri://sound"
        
        val inputData = workDataOf(
            ReminderSchedulerGatewayImpl.KEY_PLANT_ID to plantId,
            ReminderSchedulerGatewayImpl.KEY_PLANT_NAME to plantName,
            ReminderSchedulerGatewayImpl.KEY_MESSAGE to message,
            ReminderSchedulerGatewayImpl.KEY_SOUND_URI to soundUri
        )
        
        val notification = WateringNotification(plantId, plantName, message, soundUri)
        coEvery { launchWateringReminderUseCase(notification) } returns Success(Unit)
        
        val worker = TestListenableWorkerBuilder<WateringReminderWorker>(context)
            .setWorkerFactory(TestWorkerFactory(launchWateringReminderUseCase))
            .setInputData(inputData)
            .build()

        // When
        val result = worker.doWork()

        // Then
        assertThat(result).isEqualTo(Result.success())
    }

    @Test
    fun `doWork should return failure when use case returns failure`() = runTest {
        // Given
        val plantId = 2
        val plantName = "Cactus"
        val message = "Check me"
        val soundUri = "uri://sound2"

        val inputData = workDataOf(
            ReminderSchedulerGatewayImpl.KEY_PLANT_ID to plantId,
            ReminderSchedulerGatewayImpl.KEY_PLANT_NAME to plantName,
            ReminderSchedulerGatewayImpl.KEY_MESSAGE to message,
            ReminderSchedulerGatewayImpl.KEY_SOUND_URI to soundUri
        )

        val notification = WateringNotification(plantId, plantName, message, soundUri)
        coEvery { launchWateringReminderUseCase(notification) } returns Failure(PlantCareError.Internal(Exception()))

        val worker = TestListenableWorkerBuilder<WateringReminderWorker>(context)
            .setWorkerFactory(TestWorkerFactory(launchWateringReminderUseCase))
            .setInputData(inputData)
            .build()

        // When
        val result = worker.doWork()

        // Then
        assertThat(result).isEqualTo(Result.failure())
    }

    private class TestWorkerFactory(
        private val launchWateringReminderUseCase: LaunchWateringReminderUseCase
    ) : androidx.work.WorkerFactory() {
        override fun createWorker(
            appContext: Context,
            workerClassName: String,
            workerParameters: WorkerParameters
        ): androidx.work.ListenableWorker? {
            return if (workerClassName == WateringReminderWorker::class.java.name) {
                WateringReminderWorker(appContext, workerParameters, launchWateringReminderUseCase)
            } else {
                null
            }
        }
    }
}
