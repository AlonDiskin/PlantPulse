package com.alon.plantpulse.plantcare.application.usecase

import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.interfaces.NotificationSoundRepository
import com.alon.plantpulse.plantcare.application.model.NotificationSound
import com.alon.plantpulse.plantcare.application.model.PlantCareError
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

/**
 * Unit tests for [GetNotificationSoundsUseCase] using JUnit 5.
 */
class GetNotificationSoundsUseCaseTest {

    private val repository: NotificationSoundRepository = mockk()
    private val useCase = GetNotificationSoundsUseCase(repository)

    private val sound1 = NotificationSound("uri_1", "Sound 1")
    private val sound2 = NotificationSound("uri_2", "Sound 2")
    private val allSounds = listOf(sound1, sound2)

    @Test
    fun `invoke should return List of NotificationSound when repository call succeeds`() = runTest {
        // Given
        coEvery { repository.getAllSounds() } returns Result.Success(allSounds)

        // When
        val result = useCase()

        // Then
        assertThat(result).isInstanceOf(Result.Success::class.java)
        val data = (result as Result.Success).data
        assertThat(data).isEqualTo(allSounds)
    }

    @Test
    fun `invoke should return failure when repository call fails`() = runTest {
        // Given
        val error = PlantCareError.Internal(Exception("All sounds failure"))
        coEvery { repository.getAllSounds() } returns Result.Failure(error)

        // When
        val result = useCase()

        // Then
        assertThat(result).isEqualTo(Result.Failure(error))
    }
}
