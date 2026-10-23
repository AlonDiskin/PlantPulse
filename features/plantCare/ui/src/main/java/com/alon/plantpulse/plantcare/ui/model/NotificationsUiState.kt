package com.alon.plantpulse.plantcare.ui.model

import com.alon.plantpulse.plantcare.application.model.PlantCareError

/**
 * UI state for the Notification Sounds selection dialog.
 */
data class NotificationsUiState(
    val sounds: List<NotificationUiState> = emptyList(),
    val isLoading: Boolean = true,
    val error: PlantCareError? = null
)
