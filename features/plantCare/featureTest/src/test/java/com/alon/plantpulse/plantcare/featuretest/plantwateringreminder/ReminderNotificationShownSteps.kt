package com.alon.plantpulse.plantcare.featuretest.plantwateringreminder

import android.app.NotificationManager
import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import androidx.work.testing.WorkManagerTestInitHelper
import com.alon.plantpule.plantcare.device.ReminderSchedulerGatewayImpl
import com.alon.plantpule.plantcare.device.WateringReminderWorker
import com.google.common.truth.Truth.assertThat
import com.mauriciotogneri.greencoffee.GreenCoffeeSteps
import com.mauriciotogneri.greencoffee.annotations.Given
import com.mauriciotogneri.greencoffee.annotations.Then
import com.mauriciotogneri.greencoffee.annotations.When
import org.robolectric.Shadows
import java.util.concurrent.TimeUnit

class ReminderNotificationShownSteps(
    private val testsWorkManager: WorkManager
) : GreenCoffeeSteps() {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val plantId = 505
    private val plantName = "Spider Plant"
    private val message = "Thirsty spider!"
    private val soundUri = "content://media/internal/audio/media/1"

    @Given("^user has a scheduled reminder$")
    fun userHasAScheduledReminder() {
        val inputData = workDataOf(
            ReminderSchedulerGatewayImpl.KEY_PLANT_ID to plantId,
            ReminderSchedulerGatewayImpl.KEY_PLANT_NAME to plantName,
            ReminderSchedulerGatewayImpl.KEY_MESSAGE to message,
            ReminderSchedulerGatewayImpl.KEY_SOUND_URI to soundUri
        )

        val request = OneTimeWorkRequestBuilder<WateringReminderWorker>()
            .setInitialDelay(24, TimeUnit.HOURS)
            .setInputData(inputData)
            .build()

        testsWorkManager.enqueueUniqueWork(
            "watering_reminder_$plantId",
            ExistingWorkPolicy.REPLACE,
            request
        )
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @When("^reminder scheduled time arrive$")
    fun reminderScheduledTimeArrive() {
        val testDriver = WorkManagerTestInitHelper.getTestDriver(context)!!

        // 1. Get the ID using the injected manager
        val workInfos = testsWorkManager.getWorkInfosForUniqueWork("watering_reminder_$plantId").get()
        val workId = workInfos.first().id

        // 2. Trigger the work
        // Because of SynchronousExecutor, doWork() runs INSIDE these calls
        testDriver.setAllConstraintsMet(workId)
        testDriver.setInitialDelayMet(workId)

        // 3. Flush the Main Looper for the NotificationManager/Shadows
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Then("^device should show notification according to reminder settings$")
    fun deviceShouldShowNotificationAccordingToReminderSettings() {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNotificationManager = Shadows.shadowOf(notificationManager)
        
        val notification = shadowNotificationManager.allNotifications.find { 
            it.extras.getCharSequence("android.title")?.contains(plantName) == true 
        }

        assertThat(notification).isNotNull()
        assertThat(notification?.extras?.getCharSequence("android.text").toString()).isEqualTo(message)
    }
}
