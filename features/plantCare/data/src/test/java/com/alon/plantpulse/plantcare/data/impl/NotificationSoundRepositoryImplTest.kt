package com.alon.plantpulse.plantcare.data.impl

import android.content.Context
import android.database.MatrixCursor
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.google.common.truth.Truth.assertThat
import io.mockk.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Unit tests for [NotificationSoundRepositoryImpl] using Robolectric and MockK.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class NotificationSoundRepositoryImplTest {

    private val context: Context = mockk()
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: NotificationSoundRepositoryImpl

    @Before
    fun setUp() {
        // Force initialization of RingtoneManager before mocking to avoid 
        // the static initializer being recorded in 'every' blocks.
        Class.forName("android.media.RingtoneManager")
        
        mockkStatic(RingtoneManager::class)
        repository = NotificationSoundRepositoryImpl(context, testDispatcher)
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `query for default sound should return Success when a default sound exists`() = runTest {
        // Given
        val uri = Uri.parse("content://settings/system/notification_sound")
        val mockRingtone = mockk<Ringtone>()
        val soundTitle = "Pulse Notification"
        
        // Mocking the static methods specifically
        every { RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_NOTIFICATION) } returns uri
        every { RingtoneManager.getRingtone(context, uri) } returns mockRingtone
        every { mockRingtone.getTitle(context) } returns soundTitle

        // When
        val result = repository.getDefaultSound()

        // Then
        assertThat(result).isInstanceOf(Result.Success::class.java)
        val data = (result as Result.Success).data
        assertThat(data.uriString).isEqualTo(uri.toString())
        assertThat(data.title).isEqualTo(soundTitle)
    }

    @Test
    fun `query for default sound should return Failure when actual default URI is null`() = runTest {
        // Given
        every { RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_NOTIFICATION) } returns null

        // When
        val result = repository.getDefaultSound()

        // Then
        assertThat(result).isInstanceOf(Result.Failure::class.java)
        val error = (result as Result.Failure).error
        assertThat(error).isInstanceOf(PlantCareError.Internal::class.java)
    }

    @Test
    fun `query for all sounds should return Success with list of sounds when sounds exist`() = runTest {
        // Given
        mockkConstructor(RingtoneManager::class)
        val columnNames = arrayOf("_id", "title", "uri")
        val cursor = MatrixCursor(columnNames)
        cursor.addRow(arrayOf(1, "Chime", "content://media/internal/audio/media/1"))
        cursor.addRow(arrayOf(2, "Bells", "content://media/internal/audio/media/2"))

        every { anyConstructed<RingtoneManager>().setType(RingtoneManager.TYPE_NOTIFICATION) } just Runs
        every { anyConstructed<RingtoneManager>().cursor } returns cursor
        every { anyConstructed<RingtoneManager>().getRingtoneUri(0) } returns Uri.parse("content://media/internal/audio/media/1")
        every { anyConstructed<RingtoneManager>().getRingtoneUri(1) } returns Uri.parse("content://media/internal/audio/media/2")

        // When
        val result = repository.getAllSounds()

        // Then
        assertThat(result).isInstanceOf(Result.Success::class.java)
        val data = (result as Result.Success).data
        assertThat(data).hasSize(2)
        assertThat(data[0].title).isEqualTo("Chime")
        assertThat(data[1].title).isEqualTo("Bells")
        assertThat(data[0].uriString).isEqualTo("content://media/internal/audio/media/1")
    }

    @Test
    fun `query for all sounds should return Failure when RingtoneManager throws exception`() = runTest {
        // Given
        mockkConstructor(RingtoneManager::class)
        val exception = RuntimeException("Cursor failure")
        every { anyConstructed<RingtoneManager>().setType(RingtoneManager.TYPE_NOTIFICATION) } throws exception

        // When
        val result = repository.getAllSounds()

        // Then
        assertThat(result).isInstanceOf(Result.Failure::class.java)
        val error = (result as Result.Failure).error
        assertThat(error).isInstanceOf(PlantCareError.Internal::class.java)
        assertThat((error as PlantCareError.Internal).error).isEqualTo(exception)
    }
}
