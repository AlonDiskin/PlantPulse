package com.alon.plantpule.plantcare.device

import android.content.Context
import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.interfaces.NotificationLauncher
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.alon.plantpulse.plantcare.application.model.WateringNotification
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import android.Manifest
import android.R
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import android.net.Uri
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

@Singleton
class NotificationLauncherImpl @Inject constructor(@param:ApplicationContext private val context: Context) : NotificationLauncher {

    override suspend fun launchNotification(data: WateringNotification): Result<Unit, PlantCareError> {
        try {
            showNotification(data)
        } catch (e: SecurityException) {
            return Result.Failure(PlantCareError.PermissionDenied(e))
        }
        return Result.Success(Unit)
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun showNotification(data: WateringNotification) {
        val channelId = "watering_reminders"
        val notificationId = if (data.plantId != -1) data.plantId else System.currentTimeMillis().toInt()
        val soundUri = Uri.parse(data.soundUri)
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Since minSdk is 26, NotificationChannel is always available.
        val channel = NotificationChannel(
            channelId,
            "Watering Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifications for plant watering schedules"
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .build()
            setSound(soundUri, audioAttributes)
        }

        notificationManager.createNotificationChannel(channel)

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_dialog_info)
            .setContentTitle("Watering Reminder: ${data.plantName}")
            .setContentText(data.message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        NotificationManagerCompat.from(context).notify(notificationId, builder.build())

        // val canPost = NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
}