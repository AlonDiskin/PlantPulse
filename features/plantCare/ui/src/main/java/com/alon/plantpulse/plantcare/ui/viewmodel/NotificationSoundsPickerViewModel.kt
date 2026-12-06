package com.alon.plantpulse.plantcare.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alon.plantpulse.common.application.Result
import com.alon.plantpulse.plantcare.application.usecase.GetNotificationSoundsUseCase
import com.alon.plantpulse.plantcare.ui.model.NotificationUiState
import com.alon.plantpulse.plantcare.ui.model.NotificationsUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationSoundsPickerViewModel @Inject constructor(
    private val getNotificationSoundsUseCase: GetNotificationSoundsUseCase,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    companion object {
        const val KEY_INITIAL_URI = "selected_uri"
        private const val KEY_USER_SELECTED_URI = "user_selected_uri"
    }

    private val _uiState = MutableLiveData(NotificationsUiState(isLoading = true))
    val uiState: LiveData<NotificationsUiState> = _uiState

    init {
        loadSounds()
    }

    private fun loadSounds() {
        viewModelScope.launch {
            _uiState.value = _uiState.value?.copy(isLoading = true)
            when (val result = getNotificationSoundsUseCase()) {
                is Result.Success -> {
                    // Logic: Use user selection if exists, otherwise fallback to the initial URI from arguments
                    val effectiveSelectedUri = savedStateHandle.get<String>(KEY_USER_SELECTED_URI)
                        ?: savedStateHandle.get<String>(KEY_INITIAL_URI)

                    val sounds = result.data.map { sound ->
                        NotificationUiState(
                            title = sound.title,
                            uri = sound.uriString,
                            isSelected = sound.uriString == effectiveSelectedUri
                        )
                    }
                    _uiState.value = NotificationsUiState(sounds = sounds, isLoading = false)
                }
                is Result.Failure -> {
                    _uiState.value = NotificationsUiState(sounds = emptyList(), isLoading = false)
                }
            }
        }
    }

    fun selectSound(uri: String) {
        // Save the current selection in SavedStateHandle to survive process death
        savedStateHandle[KEY_USER_SELECTED_URI] = uri

        val currentSounds = _uiState.value?.sounds ?: return
        val updatedSounds = currentSounds.map {
            it.copy(isSelected = it.uri == uri)
        }
        _uiState.value = _uiState.value?.copy(sounds = updatedSounds)
    }

    fun getSelectedSound(): NotificationUiState? {
        return _uiState.value?.sounds?.find { it.isSelected }
    }
}
