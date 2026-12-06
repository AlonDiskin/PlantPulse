package com.alon.plantpulse.plantcare.ui.model

import com.alon.plantpulse.plantcare.application.model.PlantCareError

data class WateringReminderStatusUiState(val isLoading: Boolean = true, // is reminder data loading or is rescheduling by user
                                         val isRescheduling: Boolean = false, // is the user rescheduling the reminder (canceling/scheduling)
                                         val isScheduled: Boolean = false, // is currently scheduled or not
                                         val isRescheduled: Boolean = false, // was the reminder rescheduled(scheduled/canceled) by user
                                         val error: PlantCareError? = null) // reminder error state
