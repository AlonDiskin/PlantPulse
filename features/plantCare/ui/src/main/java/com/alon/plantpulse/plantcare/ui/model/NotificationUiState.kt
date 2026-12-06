package com.alon.plantpulse.plantcare.ui.model

import java.io.Serializable

data class NotificationUiState(val title: String,
                               val uri: String,
                               val isSelected: Boolean = false) : Serializable
