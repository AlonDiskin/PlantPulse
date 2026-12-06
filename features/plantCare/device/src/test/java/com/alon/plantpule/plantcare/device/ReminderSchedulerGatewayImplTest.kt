package com.alon.plantpule.plantcare.device

import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkRequest
import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.model.AlertSettings
import com.alon.plantpulse.plantcare.application.model.NotificationSound
import com.alon.plantpulse.plantcare.application.model.RecurrencePattern
import com.alon.plantpulse.plantcare.application.model.WateringSchedule
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime

/**
 * Unit tests for [ReminderSchedulerGatewayImpl] using MockK to verify WorkManager interactions.
 * This approach allows verifying the specific configuration of enqueued [WorkRequest]s,
 * including their [Data] inputs, which are not directly accessible via [WorkInfo].
 */
@OptIn(ExperimentalCoroutinesApi::class)
//@RunWith(AndroidJUnit4::class)
class ReminderSchedulerGatewayImplTest {

    private val workManager: WorkManager = mockk(relaxed = true)
    private lateinit var gateway: ReminderSchedulerGatewayImpl

    @Before
    fun setUp() {
        gateway = ReminderSchedulerGatewayImpl(workManager)
    }

    @Test
    fun `scheduleReminder with RecurrencePattern None should enqueue unique one time work`() = runTest {
        // Given
        val schedule = WateringSchedule(
            plantId = 1,
            plantName = "Fern",
            triggerDateTime = LocalDateTime.now().plusHours(1),
            recurrence = RecurrencePattern.None,
            alertSettings = AlertSettings("Water me", NotificationSound("uri://sound","title"))
        )
        val slot = slot<OneTimeWorkRequest>()

        // When
        val result = gateway.scheduleReminder(schedule)

        // Then
        assertThat(result).isInstanceOf(Result.Success::class.java)
        
        verify { workManager.enqueueUniqueWork("watering_reminder_1", ExistingWorkPolicy.REPLACE, capture(slot)) }
        
        val request = slot.captured
        assertThat(request.tags).contains("plant_1")
        
        val inputData = request.workSpec.input
        assertThat(inputData.getInt(ReminderSchedulerGatewayImpl.KEY_PLANT_ID, -1)).isEqualTo(1)
        assertThat(inputData.getString(ReminderSchedulerGatewayImpl.KEY_PLANT_NAME)).isEqualTo("Fern")
        assertThat(inputData.getString(ReminderSchedulerGatewayImpl.KEY_MESSAGE)).isEqualTo("Water me")
        assertThat(inputData.getString(ReminderSchedulerGatewayImpl.KEY_SOUND_URI)).isEqualTo("uri://sound")
    }

    @Test
    fun `scheduleReminder with FixedInterval should enqueue unique periodic work`() = runTest {
        // Given
        val schedule = WateringSchedule(
            plantId = 2,
            plantName = "Cactus",
            triggerDateTime = LocalDateTime.now().plusDays(2),
            recurrence = RecurrencePattern.FixedInterval(RecurrencePattern.WeekOffset.EVERY_TWO_WEEKS),
            alertSettings = AlertSettings("Check soil", NotificationSound("uri://sound","title"))
        )
        val slot = slot<PeriodicWorkRequest>()

        // When
        val result = gateway.scheduleReminder(schedule)

        // Then
        assertThat(result).isInstanceOf(Result.Success::class.java)

        verify { workManager.enqueueUniquePeriodicWork("watering_reminder_2", ExistingPeriodicWorkPolicy.REPLACE, capture(slot)) }
        
        val request = slot.captured
        val inputData = request.workSpec.input
        assertThat(inputData.getString(ReminderSchedulerGatewayImpl.KEY_SOUND_URI)).isEqualTo("uri://sound")
    }

    @Test
    fun `cancelReminder should cancel the unique work`() = runTest {
        // Given
        val plantId = 3

        every { workManager.cancelUniqueWork(any()) } returns mockk()

        // When
        val result = gateway.cancelReminder(plantId)

        // Then
        assertThat(result).isInstanceOf(Result.Success::class.java)
        verify { workManager.cancelUniqueWork("watering_reminder_3") }
    }
}
