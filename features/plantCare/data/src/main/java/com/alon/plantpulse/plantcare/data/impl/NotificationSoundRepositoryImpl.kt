package com.alon.plantpulse.plantcare.data.impl

import android.content.Context
import android.media.RingtoneManager
import com.alon.plantpulse.common.application.IoDispatcher
import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.interfaces.NotificationSoundRepository
import com.alon.plantpulse.plantcare.application.model.NotificationSound
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Implementation of [NotificationSoundRepository] that uses the Android [RingtoneManager]
 * to retrieve notification sounds from the device.
 *
 * @property context The application context.
 * @property ioDispatcher The dispatcher for performing I/O operations.
 */
class NotificationSoundRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : NotificationSoundRepository {

    override suspend fun getDefaultSound(): Result<NotificationSound, PlantCareError> = withContext(ioDispatcher) {
        try {
            val uri = RingtoneManager.getActualDefaultRingtoneUri(
                context,
                RingtoneManager.TYPE_NOTIFICATION
            )
                ?: return@withContext Result.Failure(PlantCareError.Internal(IllegalStateException("Default notification sound URI is null")))
            val ringtone = RingtoneManager.getRingtone(context, uri)
            val title = ringtone?.getTitle(context) ?: "Default"
            Result.Success(NotificationSound(uri.toString(), title))
        } catch (e: Exception) {
            Result.Failure(PlantCareError.Internal(e))
        }
    }

    override suspend fun getAllSounds(): Result<List<NotificationSound>, PlantCareError> = withContext(ioDispatcher) {
        try {
            val ringtoneManager = RingtoneManager(context)
            ringtoneManager.setType(RingtoneManager.TYPE_NOTIFICATION)
            val cursor = ringtoneManager.cursor
            val sounds = mutableListOf<NotificationSound>()
            
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    val title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX)
                    val uriString = ringtoneManager.getRingtoneUri(cursor.position).toString()
                    sounds.add(NotificationSound(uriString, title))
                } while (cursor.moveToNext())
            }
            
            Result.Success(sounds)
        } catch (e: Exception) {
            Result.Failure(PlantCareError.Internal(e))
        }
    }
}
